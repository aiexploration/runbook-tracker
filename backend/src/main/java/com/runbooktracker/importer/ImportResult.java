package com.runbooktracker.importer;

import java.util.List;

/**
 * Outcome of an import or a dry run.
 *
 * @param runbookId the new runbook, or null for a dry run or a rejected file
 * @param valid false if any error was found; nothing is saved in that case
 */
public record ImportResult(
    Long runbookId,
    boolean valid,
    int stepCount,
    int teamCount,
    int phaseCount,
    List<String> errors,
    List<String> warnings) {}
