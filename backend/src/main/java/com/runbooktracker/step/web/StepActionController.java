package com.runbooktracker.step.web;

import com.runbooktracker.step.service.StepActionService;
import com.runbooktracker.step.service.StepDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for changing a step's status.
 *
 * <p>The caller is identified by the required {@code X-User} header until single sign-on is added;
 * the value is recorded in the audit trail. A missing header is a 400, so nothing is ever audited
 * as an unknown user.
 */
@RestController
public class StepActionController {

  static final String USER_HEADER = "X-User";

  private final StepActionService actions;

  public StepActionController(StepActionService actions) {
    this.actions = actions;
  }

  @PostMapping("/api/v1/steps/{stepId}/actions")
  public StepDto apply(
      @PathVariable Long stepId,
      @Valid @RequestBody StepActionRequest request,
      @RequestHeader(USER_HEADER) @NotBlank @Size(max = 120) String user) {
    return actions.apply(
        stepId, request.action(), request.comment(), request.version(), user.strip());
  }
}
