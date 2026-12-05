package com.runbooktracker.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class GlobalExceptionHandlerTest {

  private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
  private final GlobalExceptionHandler handler =
      new GlobalExceptionHandler(Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void notFoundMapsTo404WithStableCode() {
    ResponseEntity<ApiError> response = handler.notFound(new NotFoundException("Step", 7));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody().code()).isEqualTo("NOT_FOUND");
    assertThat(response.getBody().message()).isEqualTo("Step 7 not found");
    assertThat(response.getBody().timestamp()).isEqualTo(NOW);
  }

  @Test
  void invalidRequestKeepsDetails() {
    ResponseEntity<ApiError> response =
        handler.invalid(new InvalidRequestException("Bad file", List.of("row 3: no owner")));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().details()).containsExactly("row 3: no owner");
  }

  @Test
  void conflictUsesCallerCode() {
    ResponseEntity<ApiError> response =
        handler.conflict(new ConflictException("ACTION_NOT_ALLOWED", "Cannot complete"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody().code()).isEqualTo("ACTION_NOT_ALLOWED");
  }

  @Test
  void unexpectedErrorsHideInternals() {
    ResponseEntity<ApiError> response = handler.unexpected(new IllegalStateException("db down"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    assertThat(response.getBody().message()).doesNotContain("db down");
  }
}
