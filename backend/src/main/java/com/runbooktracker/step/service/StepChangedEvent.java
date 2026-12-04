package com.runbooktracker.step.service;

/**
 * Published after a step changes, once the transaction commits. Listeners (live updates, future
 * notifications) subscribe to this instead of being called by the service, so new listeners need no
 * change here.
 */
public record StepChangedEvent(Long runbookId, Long stepId) {}
