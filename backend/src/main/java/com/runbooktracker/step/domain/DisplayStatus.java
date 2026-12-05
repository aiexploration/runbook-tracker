package com.runbooktracker.step.domain;

/**
 * What the timeline shows for a step: the stored {@link StepStatus} combined with the clock and
 * dependencies. Never stored, always derived by {@link DisplayStatusResolver}.
 */
public enum DisplayStatus {
  /** Not started, nothing blocking it, planned end not yet passed. */
  UPCOMING,
  /** Not started and waiting on a dependency that is not completed or skipped. */
  BLOCKED,
  STARTED,
  /** Not started or started, and the planned end has passed. */
  OVERDUE,
  POSTPONED,
  FAILED,
  COMPLETED,
  /** Completed after the planned end. */
  COMPLETED_LATE,
  SKIPPED
}
