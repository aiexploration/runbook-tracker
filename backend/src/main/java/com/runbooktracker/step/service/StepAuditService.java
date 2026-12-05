package com.runbooktracker.step.service;

import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepEvent;
import com.runbooktracker.step.persistence.StepEventRepository;
import com.runbooktracker.step.persistence.StepRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lets other features (evidence today) record activity on a step in its audit trail and announce it
 * to live viewers, without reaching into the step feature's repositories.
 */
@Service
public class StepAuditService {

  private final StepRepository steps;
  private final StepEventRepository events;
  private final ApplicationEventPublisher publisher;
  private final Clock clock;

  public StepAuditService(
      StepRepository steps,
      StepEventRepository events,
      ApplicationEventPublisher publisher,
      Clock clock) {
    this.steps = steps;
    this.events = events;
    this.publisher = publisher;
    this.clock = clock;
  }

  /** Throws {@link NotFoundException} unless the step exists. */
  @Transactional(readOnly = true)
  public void requireExists(Long stepId) {
    if (!steps.existsById(stepId)) {
      throw new NotFoundException("Step", stepId);
    }
  }

  /** Records that evidence was added and tells live viewers the step changed. */
  @Transactional
  public void evidenceAdded(Long stepId, String actor, String fileName) {
    Step step = steps.findById(stepId).orElseThrow(() -> new NotFoundException("Step", stepId));
    events.save(
        StepEvent.of(
            stepId, StepEvent.Type.EVIDENCE_ADDED, actor, "Added " + fileName, Instant.now(clock)));
    publisher.publishEvent(new StepChangedEvent(step.getRunbook().getId(), stepId));
  }
}
