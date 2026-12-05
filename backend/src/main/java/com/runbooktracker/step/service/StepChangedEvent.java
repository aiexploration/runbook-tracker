package com.runbooktracker.step.service;

/**
 * Published by {@link StepActionService} when a step changes.
 *
 * <p>It is published <em>inside</em> the transaction, before the optimistic-lock check at commit.
 * Listeners must therefore use {@code @TransactionalEventListener(phase = AFTER_COMMIT)} so they
 * never act on a change that is later rolled back. Listeners subscribe to this event instead of
 * being called by the service, so adding one needs no change to the service.
 */
public record StepChangedEvent(Long runbookId, Long stepId) {}
