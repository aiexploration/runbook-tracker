package com.runbooktracker.demo;

import com.runbooktracker.common.SupportedZone;
import com.runbooktracker.importer.ImportResult;
import com.runbooktracker.importer.ImportService;
import com.runbooktracker.runbook.RunbookRepository;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.persistence.StepRepository;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Local demo only ({@code demo} profile): on an empty database, imports a sample runbook placed
 * around the current time and sets realistic statuses, so the timeline is live immediately.
 *
 * <p>The template uses {@code {{T+90}}} placeholders meaning "90 minutes after the demo base time"
 * (now, rounded down to the half hour).
 */
@Component
@Profile("demo")
public class DemoDataLoader {

  private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);
  private static final Pattern OFFSET = Pattern.compile("\\{\\{T([+-]\\d+)}}");
  private static final String TEMPLATE = "demo/runbook-demo-template.csv";
  private static final long HALF_HOUR = 1800;

  private static final Set<String> COMPLETED_LATE = Set.of("S-036", "S-045");
  private static final Map<String, String> POSTPONED =
      Map.of("S-039", "Scheduler lock held by the month-end job");
  private static final Set<String> SKIPPED = Set.of("S-033");

  private final ImportService imports;
  private final RunbookRepository runbooks;
  private final StepRepository steps;
  private final Clock clock;

  public DemoDataLoader(
      ImportService imports, RunbookRepository runbooks, StepRepository steps, Clock clock) {
    this.imports = imports;
    this.runbooks = runbooks;
    this.steps = steps;
    this.clock = clock;
  }

  @EventListener(ApplicationReadyEvent.class)
  @Transactional
  public void load() throws IOException {
    if (runbooks.count() > 0) {
      return;
    }
    Instant now = Instant.now(clock);
    Instant base = Instant.ofEpochSecond(now.getEpochSecond() / HALF_HOUR * HALF_HOUR);
    ImportResult result;
    try (InputStream in = render(base)) {
      result =
          imports.importFile(
              "demo.csv", in, "DC cutover (demo)", SupportedZone.UTC.zoneId(), false);
    }
    if (!result.valid()) {
      log.warn("Demo data was not loaded: {}", result.errors());
      return;
    }
    steps
        .findByRunbookIdOrderByPlannedStartAscCodeAsc(result.runbookId())
        .forEach(step -> setDemoStatus(step, now));
    log.info("Loaded demo runbook {} with {} steps", result.runbookId(), result.stepCount());
  }

  private InputStream render(Instant base) throws IOException {
    String template =
        new String(
            new ClassPathResource(TEMPLATE).getInputStream().readAllBytes(),
            StandardCharsets.UTF_8);
    Matcher m = OFFSET.matcher(template);
    StringBuilder out = new StringBuilder();
    while (m.find()) {
      Instant at = base.plus(Duration.ofMinutes(Long.parseLong(m.group(1))));
      m.appendReplacement(out, at.toString());
    }
    m.appendTail(out);
    return new ByteArrayInputStream(out.toString().getBytes(StandardCharsets.UTF_8));
  }

  private static void setDemoStatus(Step step, Instant now) {
    String code = step.getCode();
    Instant start = step.getPlannedStart();
    Instant end = step.getPlannedEnd();
    if (SKIPPED.contains(code)) {
      step.apply(StepAction.SKIP, "Service desk already informed by the change board", start);
    } else if (POSTPONED.containsKey(code)) {
      step.apply(StepAction.START, null, start);
      step.apply(StepAction.POSTPONE, POSTPONED.get(code), start.plusSeconds(600));
    } else if (!end.isAfter(now) && !"S-047".equals(code)) {
      step.apply(StepAction.START, null, start);
      Instant done = COMPLETED_LATE.contains(code) ? end.plusSeconds(1200) : end.minusSeconds(300);
      step.apply(StepAction.COMPLETE, null, done);
    } else if (!start.isAfter(now)) {
      step.apply(StepAction.START, null, start);
    }
  }
}
