package com.runbooktracker.step.service;

import com.runbooktracker.step.domain.DisplayStatus;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.domain.StepStatus;
import java.time.Instant;
import java.util.List;

/**
 * API view of a step as shown on the timeline and checklist.
 *
 * <p>{@code displayStatus} is derived at read time (overdue, completed late, blocked, ...) and
 * {@code allowedActions} lists the buttons the UI should offer for the stored {@code status}.
 */
public record StepDto(
    Long id,
    String code,
    String title,
    Long teamId,
    String teamName,
    String phase,
    String owner,
    String backupOwner,
    Instant plannedStart,
    Instant plannedEnd,
    Instant actualStart,
    Instant actualEnd,
    StepStatus status,
    DisplayStatus displayStatus,
    List<StepAction> allowedActions,
    String statusComment,
    List<String> dependsOn,
    boolean evidenceRequired,
    long version) {}
