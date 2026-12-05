package com.runbooktracker.common;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/** Maps exceptions to the standard {@link ApiError} body so clients never see stack traces. */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private final Clock clock;

  public GlobalExceptionHandler(Clock clock) {
    this.clock = clock;
  }

  @ExceptionHandler(NotFoundException.class)
  ResponseEntity<ApiError> notFound(NotFoundException e) {
    return build(HttpStatus.NOT_FOUND, "NOT_FOUND", e.getMessage(), List.of());
  }

  @ExceptionHandler(InvalidRequestException.class)
  ResponseEntity<ApiError> invalid(InvalidRequestException e) {
    return build(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", e.getMessage(), e.getDetails());
  }

  @ExceptionHandler(ConflictException.class)
  ResponseEntity<ApiError> conflict(ConflictException e) {
    return build(HttpStatus.CONFLICT, e.getCode(), e.getMessage(), List.of());
  }

  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  ResponseEntity<ApiError> staleUpdate(ObjectOptimisticLockingFailureException e) {
    return build(
        HttpStatus.CONFLICT,
        "STALE_UPDATE",
        "Someone else changed this item. Reload and try again.",
        List.of());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ApiError> beanValidation(MethodArgumentNotValidException e) {
    List<String> details =
        e.getBindingResult().getFieldErrors().stream()
            .map(f -> f.getField() + ": " + f.getDefaultMessage())
            .toList();
    return build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request is not valid", details);
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  ResponseEntity<ApiError> parameterValidation(HandlerMethodValidationException e) {
    List<String> details =
        e.getAllValidationResults().stream()
            .flatMap(
                r ->
                    r.getResolvableErrors().stream()
                        .map(
                            err ->
                                r.getMethodParameter().getParameterName()
                                    + ": "
                                    + err.getDefaultMessage()))
            .toList();
    return build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request is not valid", details);
  }

  @ExceptionHandler({
    MissingServletRequestParameterException.class,
    MissingServletRequestPartException.class,
    MethodArgumentTypeMismatchException.class
  })
  ResponseEntity<ApiError> badParameter(Exception e) {
    return build(HttpStatus.BAD_REQUEST, "BAD_PARAMETER", e.getMessage(), List.of());
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  ResponseEntity<ApiError> tooLarge(MaxUploadSizeExceededException e) {
    return build(
        HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE", "File is larger than allowed", List.of());
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ApiError> unexpected(Exception e) {
    log.error("Unhandled error", e);
    return build(
        HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong", List.of());
  }

  private ResponseEntity<ApiError> build(
      HttpStatus status, String code, String message, List<String> details) {
    return ResponseEntity.status(status)
        .body(new ApiError(code, message, details, Instant.now(clock)));
  }
}
