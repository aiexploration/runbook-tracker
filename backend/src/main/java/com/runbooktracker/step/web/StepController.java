package com.runbooktracker.step.web;

import com.runbooktracker.step.service.StepDetailDto;
import com.runbooktracker.step.service.StepDto;
import com.runbooktracker.step.service.StepEventDto;
import com.runbooktracker.step.service.StepQueryService;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** HTTP API for reading steps. Maps HTTP only; use cases live in {@link StepQueryService}. */
@RestController
public class StepController {

  private final StepQueryService queries;

  public StepController(StepQueryService queries) {
    this.queries = queries;
  }

  /** Steps overlapping the window, e.g. {@code ?from=2026-12-04T08:00:00Z&to=...T16:00:00Z}. */
  @GetMapping("/api/v1/runbooks/{runbookId}/steps")
  public List<StepDto> stepsInWindow(
      @PathVariable Long runbookId,
      @RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to) {
    return queries.stepsInWindow(runbookId, from, to);
  }

  @GetMapping("/api/v1/steps/{stepId}")
  public StepDetailDto step(@PathVariable Long stepId) {
    return queries.stepDetail(stepId);
  }

  @GetMapping("/api/v1/steps/{stepId}/events")
  public List<StepEventDto> events(@PathVariable Long stepId) {
    return queries.events(stepId);
  }
}
