package com.runbooktracker.common;

/**
 * Thrown when a request conflicts with the current state of a resource, for example an action
 * that the step's status does not allow. Mapped to HTTP 409.
 */
public class ConflictException extends RuntimeException {

  private final String code;

  public ConflictException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String getCode() {
    return code;
  }
}
