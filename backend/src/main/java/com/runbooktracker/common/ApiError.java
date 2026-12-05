package com.runbooktracker.common;

import java.time.Instant;
import java.util.List;

/**
 * Standard error body returned by every endpoint.
 *
 * @param code stable, machine-readable error code clients can switch on
 * @param message human-readable summary
 * @param details field-level problems, empty when not applicable
 * @param timestamp when the error was produced
 */
public record ApiError(String code, String message, List<String> details, Instant timestamp) {

  public ApiError {
    details = details == null ? List.of() : List.copyOf(details);
  }
}
