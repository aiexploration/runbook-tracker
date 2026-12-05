package com.runbooktracker.step.service;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.runbook.RunbookService;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.persistence.RunbookStepDetailRepository;
import com.runbooktracker.step.persistence.StepEventRepository;
import com.runbooktracker.step.persistence.StepRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read use cases for steps: timeline window, single step with runbook text, audit trail. Returns
 * DTOs mapped inside the transaction; entities never leave this service.
 */
@Service
@Transactional(readOnly = true)
public class StepQueryService {

  /** Longest window the timeline may ask for; a runbook spans about three days. */
  static final Duration MAX_WINDOW = Duration.ofDays(7);

  private final StepRepository steps;
  private final RunbookStepDetailRepository details;
  private final StepEventRepository events;
  private final RunbookService runbooks;
  private final StepDtoMapper mapper;

  public StepQueryService(
      StepRepository steps,
      RunbookStepDetailRepository details,
      StepEventRepository events,
      RunbookService runbooks,
      StepDtoMapper mapper) {
    this.steps = steps;
    this.details = details;
    this.events = events;
    this.runbooks = runbooks;
    this.mapper = mapper;
  }

  /**
   * Steps overlapping [from, to). With no window, returns every step in the runbook.
   *
   * @throws NotFoundException if the runbook does not exist
   * @throws InvalidRequestException if only one bound is given, to is not after from, or the window
   *     is longer than {@link #MAX_WINDOW}
   */
  public List<StepDto> stepsInWindow(Long runbookId, Instant from, Instant to) {
    runbooks.requireExists(runbookId);
    return find(runbookId, from, to).stream().map(mapper::toDto).toList();
  }

  /** A step with the runbook's own text for it. */
  public StepDetailDto stepDetail(Long stepId) {
    Step step = load(stepId);
    return mapper.toDetailDto(
        step,
        details.findByRunbookIdAndStepCode(step.getRunbook().getId(), step.getCode()).orElse(null));
  }

  /** The step's audit trail, newest first. */
  public List<StepEventDto> events(Long stepId) {
    if (!steps.existsById(stepId)) {
      throw new NotFoundException("Step", stepId);
    }
    return events.findByStepIdOrderByOccurredAtDescIdDesc(stepId).stream()
        .map(StepEventDto::from)
        .toList();
  }

  private List<Step> find(Long runbookId, Instant from, Instant to) {
    if (from == null && to == null) {
      return steps.findByRunbookIdOrderByPlannedStartAscCodeAsc(runbookId);
    }
    if (from == null || to == null) {
      throw new InvalidRequestException("Give both from and to, or neither");
    }
    if (!to.isAfter(from)) {
      throw new InvalidRequestException("to must be after from");
    }
    if (Duration.between(from, to).compareTo(MAX_WINDOW) > 0) {
      throw new InvalidRequestException("Window may be at most " + MAX_WINDOW.toDays() + " days");
    }
    return steps.findInWindow(runbookId, from, to);
  }

  private Step load(Long stepId) {
    return steps
        .findWithDetailsById(stepId)
        .orElseThrow(() -> new NotFoundException("Step", stepId));
  }
}
