package com.runbooktracker.importer;

import java.time.Instant;
import java.util.List;

/**
 * One row of a runbook file after header mapping and type conversion. Fields that could not be
 * converted are null; the validation rules report them.
 *
 * @param rowNumber the row number as a person sees it in the file (header is row 1)
 */
public record ImportRow(
    int rowNumber,
    String code,
    String title,
    String team,
    String owner,
    String backupOwner,
    String phase,
    Instant plannedStart,
    Instant plannedEnd,
    String rawPlannedStart,
    String rawPlannedEnd,
    List<String> dependsOn,
    String details,
    String instructions,
    String rollback,
    boolean mandatory,
    boolean evidenceRequired) {

  public ImportRow {
    dependsOn = dependsOn == null ? List.of() : List.copyOf(dependsOn);
  }
}
