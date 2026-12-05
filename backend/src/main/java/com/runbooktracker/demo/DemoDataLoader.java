package com.runbooktracker.demo;

import com.runbooktracker.common.SupportedZone;
import com.runbooktracker.importer.ImportResult;
import com.runbooktracker.importer.ImportService;
import com.runbooktracker.runbook.RunbookService;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.service.StepCatalogService;
import com.runbooktracker.step.service.StepDto;
import com.runbooktracker.step.service.StepQueryService;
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

  private static final String ACTOR = "demo";

  private final ImportService imports;
  private final RunbookService runbooks;
  private final StepQueryService queries;
  private final StepCatalogService catalog;
  private final Clock clock;

  public DemoDataLoader(
      ImportService imports,
      RunbookService runbooks,
      StepQueryService queries,
      StepCatalogService catalog,
      Clock clock) {
    this.imports = imports;
    this.runbooks = runbooks;
    this.queries = queries;
    this.catalog = catalog;
    this.clock = clock;
  }

  @EventListener(ApplicationReadyEvent.class)
  @Transactional
  public void load() throws IOException {
    if (runbooks.hasAny()) {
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

  private void setDemoStatus(StepDto step, Instant now) {
    String code = step.code();
    Long id = step.id();
    Instant start = step.plannedStart();
    Instant end = step.plannedEnd();
    if (SKIPPED.contains(code)) {
      catalog.recordHistory(
          id, StepAction.SKIP, "Already informed by the change board", start, ACTOR);
    } else if (POSTPONED.containsKey(code)) {
      catalog.recordHistory(id, StepAction.START, null, start, ACTOR);
      catalog.recordHistory(
          id, StepAction.POSTPONE, POSTPONED.get(code), start.plusSeconds(600), ACTOR);
    } else if (!end.isAfter(now) && !"S-047".equals(code)) {
      catalog.recordHistory(id, StepAction.START, null, start, ACTOR);
      Instant done = COMPLETED_LATE.contains(code) ? end.plusSeconds(1200) : end.minusSeconds(300);
      catalog.recordHistory(id, StepAction.COMPLETE, null, done, ACTOR);
    } else if (!start.isAfter(now)) {
      catalog.recordHistory(id, StepAction.START, null, start, ACTOR);
    }
  }
}
