package com.runbooktracker.common;

import java.util.List;

/** Thrown when a request is well-formed but its content is not acceptable. Mapped to HTTP 400. */
public class InvalidRequestException extends RuntimeException {

  private final List<String> details;

  public InvalidRequestException(String message) {
    this(message, List.of());
  }

  public InvalidRequestException(String message, List<String> details) {
    super(message);
    this.details = List.copyOf(details);
  }

  public List<String> getDetails() {
    return details;
  }
}
