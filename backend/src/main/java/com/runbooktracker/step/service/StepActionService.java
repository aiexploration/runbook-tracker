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

/** Write use cases for steps. Every accepted action is audited and announced. */
@Service
public class StepActionService {

  private static final Logger log = LoggerFactory.getLogger(StepActionService.class);

  private final StepRepository steps;
  private final StepEventRepository events;
  private final ApplicationEventPublisher publisher;
  private final StepDtoMapper mapper;
  private final Clock clock;

  public StepActionService(
      StepRepository steps,
      StepEventRepository events,
      ApplicationEventPublisher publisher,
      StepDtoMapper mapper,
      Clock clock) {
    this.steps = steps;
    this.events = events;
    this.publisher = publisher;
    this.mapper = mapper;
    this.clock = clock;
  }

  /**
   * Applies {@code action} to a step on behalf of {@code actor}.
   *
   * <p>Publishes a {@link StepChangedEvent} inside the transaction; see that class for how
   * listeners must subscribe.
   *
   * @param expectedVersion the version the caller last saw
   * @return the updated step, including its new version for the caller's next action
   * @throws NotFoundException if the step does not exist
   * @throws ConflictException if the action is not allowed or the caller's copy is stale
   */
  @Transactional
  public StepDto apply(
      Long stepId, StepAction action, String comment, long expectedVersion, String actor) {
    Step step = load(stepId);
    checkVersion(step, expectedVersion);
    Instant now = Instant.now(clock);
    StepStatus before = step.apply(action, blankToNull(comment), now);
    events.save(
        StepEvent.statusChanged(
            step.getId(), before, step.getStatus(), actor, step.getStatusComment(), now));
    steps.flush();
    publisher.publishEvent(new StepChangedEvent(step.getRunbook().getId(), step.getId()));
    log.info("Step {} {} -> {}", step.getCode(), before, step.getStatus());
    return mapper.toDto(step);
  }

  private Step load(Long stepId) {
    return steps
        .findWithDetailsById(stepId)
        .orElseThrow(() -> new NotFoundException("Step", stepId));
  }

  private static void checkVersion(Step step, long expectedVersion) {
    if (expectedVersion != step.getVersion()) {
      throw new ConflictException(
          "STALE_UPDATE", "Step " + step.getCode() + " was changed by someone else. Reload it.");
    }
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
