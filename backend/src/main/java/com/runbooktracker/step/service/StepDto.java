package com.runbooktracker.step.service;

import com.runbooktracker.step.domain.StepStatus;
import java.time.Instant;
import java.util.List;

/** API view of a step as shown on the timeline and checklist. */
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
    String statusComment,
    List<String> dependsOn,
    long version) {}
