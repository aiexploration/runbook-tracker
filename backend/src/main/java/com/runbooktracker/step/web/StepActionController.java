package com.runbooktracker.step.web;

import com.runbooktracker.step.service.StepActionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for changing a step's status.
 *
 * <p>The caller is identified by the {@code X-User} header until single sign-on is added; the value
 * is recorded in the audit trail.
 */
@RestController
public class StepActionController {

  static final String USER_HEADER = "X-User";

  private final StepActionService actions;
  private final StepDtoMapper mapper;

  public StepActionController(StepActionService actions, StepDtoMapper mapper) {
    this.actions = actions;
    this.mapper = mapper;
  }

  @PostMapping("/api/v1/steps/{stepId}/actions")
  public StepDto apply(
      @PathVariable Long stepId,
      @Valid @RequestBody StepActionRequest request,
      @RequestHeader(value = USER_HEADER, defaultValue = "anonymous") String user) {
    return mapper.toDto(
        actions.apply(stepId, request.action(), request.comment(), request.version(), user));
  }
}
