package com.runbooktracker.step.domain;

import com.runbooktracker.common.ConflictException;

/** Thrown when an action is not allowed from a step's current status. Mapped to HTTP 409. */
public class IllegalStepTransitionException extends ConflictException {

  public IllegalStepTransitionException(StepStatus current, StepAction action) {
    super(
        "ACTION_NOT_ALLOWED",
        "Cannot " + action.name().toLowerCase() + " a step that is " + current.name());
  }
}
