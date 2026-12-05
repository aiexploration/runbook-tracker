package com.runbooktracker.step.service;

import com.runbooktracker.runbook.Phase;
import com.runbooktracker.team.Team;
import java.time.Instant;
import java.util.List;

/**
 * A step to be created, with its runbook text. Produced by the importer; dependencies refer to
 * other steps in the same batch by code.
 */
public record NewStep(
    int stepNo,
    String code,
    String title,
    Team team,
    Phase phase,
    String owner,
    String backupOwner,
    Instant plannedStart,
    Instant plannedEnd,
    boolean mandatory,
    boolean evidenceRequired,
    List<String> dependsOn,
    String description,
    String instructions,
    String rollback) {

  public NewStep {
    dependsOn = dependsOn == null ? List.of() : List.copyOf(dependsOn);
  }
}
