package com.runbooktracker.step.domain;

import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Derives a step's {@link DisplayStatus} from its stored status, its dependencies and the clock.
 *
 * <p>Order of precedence: settled states (completed, skipped, failed, postponed) win; then overdue;
 * then started; then blocked; otherwise upcoming.
 */
@Component
public class DisplayStatusResolver {

  private final Clock clock;

  public DisplayStatusResolver(Clock clock) {
    this.clock = clock;
  }

  /** Resolves the display status now. Dependencies must already be loaded. */
  public DisplayStatus resolve(Step step) {
    return resolve(step, Instant.now(clock));
  }

  DisplayStatus resolve(Step step, Instant now) {
    return switch (step.getStatus()) {
      case COMPLETED ->
          step.isCompletedLate() ? DisplayStatus.COMPLETED_LATE : DisplayStatus.COMPLETED;
      case SKIPPED -> DisplayStatus.SKIPPED;
      case FAILED -> DisplayStatus.FAILED;
      case POSTPONED -> DisplayStatus.POSTPONED;
      case STARTED -> isPastEnd(step, now) ? DisplayStatus.OVERDUE : DisplayStatus.STARTED;
      case NOT_STARTED -> notStarted(step, now);
    };
  }

  private static DisplayStatus notStarted(Step step, Instant now) {
    if (isPastEnd(step, now)) {
      return DisplayStatus.OVERDUE;
    }
    return hasOpenDependency(step) ? DisplayStatus.BLOCKED : DisplayStatus.UPCOMING;
  }

  private static boolean isPastEnd(Step step, Instant now) {
    return now.isAfter(step.getPlannedEnd());
  }

  private static boolean hasOpenDependency(Step step) {
    return step.getDependsOn().stream()
        .anyMatch(
            d -> d.getStatus() != StepStatus.COMPLETED && d.getStatus() != StepStatus.SKIPPED);
  }
}
