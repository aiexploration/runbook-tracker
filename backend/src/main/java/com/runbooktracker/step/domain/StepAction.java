package com.runbooktracker.step.domain;

/** What a person can do to a step from the timeline, the detail panel or the checklist. */
public enum StepAction {
  START,
  SKIP,
  COMPLETE,
  POSTPONE,
  FAIL,
  REOPEN
}
