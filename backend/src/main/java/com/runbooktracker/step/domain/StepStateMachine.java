package com.runbooktracker.step.domain;

import static com.runbooktracker.step.domain.StepAction.COMPLETE;
import static com.runbooktracker.step.domain.StepAction.FAIL;
import static com.runbooktracker.step.domain.StepAction.POSTPONE;
import static com.runbooktracker.step.domain.StepAction.REOPEN;
import static com.runbooktracker.step.domain.StepAction.SKIP;
import static com.runbooktracker.step.domain.StepAction.START;
import static com.runbooktracker.step.domain.StepStatus.COMPLETED;
import static com.runbooktracker.step.domain.StepStatus.FAILED;
import static com.runbooktracker.step.domain.StepStatus.NOT_STARTED;
import static com.runbooktracker.step.domain.StepStatus.POSTPONED;
import static com.runbooktracker.step.domain.StepStatus.SKIPPED;
import static com.runbooktracker.step.domain.StepStatus.STARTED;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * The single table of allowed status changes.
 *
 * <pre>
 *   NOT_STARTED, POSTPONED : START → STARTED,  SKIP → SKIPPED
 *   STARTED                : COMPLETE → COMPLETED, POSTPONE → POSTPONED, FAIL → FAILED
 *   FAILED                 : START (retry) → STARTED, SKIP → SKIPPED
 *   COMPLETED, SKIPPED     : REOPEN → NOT_STARTED
 * </pre>
 *
 * <p>The frontend mirrors this table to decide which buttons to show; the backend is the authority
 * and rejects anything else with {@link IllegalStepTransitionException}.
 */
public final class StepStateMachine {

  private static final Map<StepStatus, Map<StepAction, StepStatus>> TRANSITIONS =
      new EnumMap<>(StepStatus.class);

  static {
    TRANSITIONS.put(NOT_STARTED, Map.of(START, STARTED, SKIP, SKIPPED));
    TRANSITIONS.put(POSTPONED, Map.of(START, STARTED, SKIP, SKIPPED));
    TRANSITIONS.put(FAILED, Map.of(START, STARTED, SKIP, SKIPPED));
    TRANSITIONS.put(STARTED, Map.of(COMPLETE, COMPLETED, POSTPONE, POSTPONED, FAIL, FAILED));
    TRANSITIONS.put(COMPLETED, Map.of(REOPEN, NOT_STARTED));
    TRANSITIONS.put(SKIPPED, Map.of(REOPEN, NOT_STARTED));
  }

  private StepStateMachine() {}

  /**
   * Returns the status after applying {@code action} to {@code current}.
   *
   * @throws IllegalStepTransitionException if the action is not allowed from {@code current}
   */
  public static StepStatus next(StepStatus current, StepAction action) {
    StepStatus next = TRANSITIONS.get(current).get(action);
    if (next == null) {
      throw new IllegalStepTransitionException(current, action);
    }
    return next;
  }

  /** The actions a person may take from {@code current}. */
  public static Set<StepAction> allowedActions(StepStatus current) {
    return TRANSITIONS.get(current).keySet();
  }
}
