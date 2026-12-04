package com.runbooktracker.step.service;

import com.runbooktracker.common.ConflictException;
import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.domain.StepEvent;
import com.runbooktracker.step.domain.StepStatus;
import com.runbooktracker.step.persistence.StepEventRepository;
import com.runbooktracker.step.persistence.StepRepository;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Write use cases for steps: apply an action, update a comment. Every change is audited. */
@Service
public class StepActionService {

  private static final Logger log = LoggerFactory.getLogger(StepActionService.class);

  private final StepRepository steps;
  private final StepEventRepository events;
  private final ApplicationEventPublisher publisher;
  private final Clock clock;

  public StepActionService(
      StepRepository steps,
      StepEventRepository events,
      ApplicationEventPublisher publisher,
      Clock clock) {
    this.steps = steps;
    this.events = events;
    this.publisher = publisher;
    this.clock = clock;
  }

  /**
   * Applies {@code action} to a step on behalf of {@code actor}.
   *
   * @param expectedVersion the version the caller last saw, or null to skip the check
   * @throws NotFoundException if the step does not exist
   * @throws ConflictException if the action is not allowed or the caller's copy is stale
   */
  @Transactional
  public Step apply(
      Long stepId, StepAction action, String comment, Long expectedVersion, String actor) {
    Step step = load(stepId);
    checkVersion(step, expectedVersion);
    Instant now = Instant.now(clock);
    StepStatus before = step.apply(action, blankToNull(comment), now);
    events.save(
        StepEvent.statusChanged(
            step.getId(), before, step.getStatus(), actor, step.getStatusComment(), now));
    publisher.publishEvent(new StepChangedEvent(step.getRunbook().getId(), step.getId()));
    log.info("Step {} {} -> {} by {}", step.getCode(), before, step.getStatus(), actor);
    return step;
  }

  private Step load(Long stepId) {
    return steps
        .findWithDetailsById(stepId)
        .orElseThrow(() -> new NotFoundException("Step", stepId));
  }

  private static void checkVersion(Step step, Long expectedVersion) {
    if (expectedVersion != null && expectedVersion != step.getVersion()) {
      throw new ConflictException(
          "STALE_UPDATE", "Step " + step.getCode() + " was changed by someone else. Reload it.");
    }
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
