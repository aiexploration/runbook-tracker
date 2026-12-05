package com.runbooktracker.common;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Maps every exception to the standard {@link ApiError} body so clients never see stack traces.
 *
 * <p>Spring MVC's own exceptions (bad JSON, unknown path, wrong method, missing parameter...) keep
 * Spring's status code; {@link #handleExceptionInternal} gives each a stable {@code code}. Only
 * genuinely unexpected errors become 500 {@code INTERNAL_ERROR}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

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

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<ApiError> dataConflict(DataIntegrityViolationException e) {
    log.warn("Data integrity violation: {}", e.getMostSpecificCause().getMessage());
    return build(
        HttpStatus.CONFLICT, "DATA_CONFLICT", "The change conflicts with existing data", List.of());
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ApiError> unexpected(Exception e) {
    log.error("Unhandled error", e);
    return build(
        HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong", List.of());
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException e,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<String> details =
        e.getBindingResult().getFieldErrors().stream()
            .map(f -> f.getField() + ": " + f.getDefaultMessage())
            .toList();
    return asObject(build(status, "VALIDATION_FAILED", "Request is not valid", details));
  }

  @Override
  protected ResponseEntity<Object> handleHandlerMethodValidationException(
      HandlerMethodValidationException e,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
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
    return asObject(build(status, "VALIDATION_FAILED", "Request is not valid", details));
  }

  @Override
  protected ResponseEntity<Object> handleTypeMismatch(
      TypeMismatchException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    String name = e.getPropertyName() == null ? "parameter" : "'" + e.getPropertyName() + "'";
    return asObject(
        build(status, "BAD_PARAMETER", "Value of " + name + " is not valid", List.of()));
  }

  /** Every other Spring MVC exception: keep Spring's status, give it a stable code. */
  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception e, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    return asObject(build(status, codeFor(e, status), messageFor(e), List.of()));
  }

  private static String codeFor(Exception e, HttpStatusCode status) {
    if (e instanceof HttpMessageNotReadableException) {
      return "MALFORMED_BODY";
    }
    if (e instanceof MissingServletRequestParameterException
        || e instanceof MissingServletRequestPartException
        || e instanceof ServletRequestBindingException) {
      return "BAD_PARAMETER";
    }
    if (e instanceof NoResourceFoundException) {
      return "NOT_FOUND";
    }
    if (e instanceof HttpRequestMethodNotSupportedException) {
      return "METHOD_NOT_ALLOWED";
    }
    if (e instanceof HttpMediaTypeNotSupportedException) {
      return "UNSUPPORTED_MEDIA_TYPE";
    }
    if (e instanceof MaxUploadSizeExceededException) {
      return "FILE_TOO_LARGE";
    }
    return "HTTP_" + status.value();
  }

  private static String messageFor(Exception e) {
    if (e instanceof HttpMessageNotReadableException) {
      return "Request body is not valid JSON for this endpoint";
    }
    if (e instanceof MissingServletRequestParameterException m) {
      return "Parameter '" + m.getParameterName() + "' is required";
    }
    if (e instanceof MissingServletRequestPartException m) {
      return "Part '" + m.getRequestPartName() + "' is required";
    }
    if (e instanceof NoResourceFoundException) {
      return "No such endpoint";
    }
    if (e instanceof MaxUploadSizeExceededException) {
      return "File is larger than allowed";
    }
    return e instanceof ServletRequestBindingException ? e.getMessage() : "Request not accepted";
  }

  private ResponseEntity<ApiError> build(
      HttpStatusCode status, String code, String message, List<String> details) {
    return ResponseEntity.status(status)
        .body(new ApiError(code, message, details, Instant.now(clock)));
  }

  @SuppressWarnings("unchecked")
  private static ResponseEntity<Object> asObject(ResponseEntity<ApiError> response) {
    return (ResponseEntity<Object>) (ResponseEntity<?>) response;
  }
}
