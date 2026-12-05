package com.runbooktracker.runbook;

import java.time.Instant;

/** API view of a runbook. */
public record RunbookDto(
    Long id, String name, String description, Instant windowStart, Instant windowEnd) {

  static RunbookDto from(Runbook runbook) {
    return new RunbookDto(
        runbook.getId(),
        runbook.getName(),
        runbook.getDescription(),
        runbook.getWindowStart(),
        runbook.getWindowEnd());
  }
}
