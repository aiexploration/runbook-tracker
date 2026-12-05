package com.runbooktracker.step.domain;

/**
 * The status a person has set on a step. Time-based states such as overdue are not stored; they are
 * derived by {@link DisplayStatusResolver}.
 */
public enum StepStatus {
  NOT_STARTED,
  STARTED,
  COMPLETED,
  SKIPPED,
  POSTPONED,
  FAILED
}
