package com.runbooktracker.step.web;

import com.runbooktracker.step.domain.StepAction;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/v1/steps/{id}/actions}.
 *
 * @param action what to do
 * @param comment optional reason, used for postpone and fail
 * @param version the step version the caller last saw; omit to skip the stale-update check
 */
public record StepActionRequest(
    @NotNull StepAction action, @Size(max = 1000) String comment, Long version) {}
