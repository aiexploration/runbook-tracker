package com.runbooktracker.step.domain;

import static com.runbooktracker.step.StepFixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;

import com.runbooktracker.step.StepFixtures;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DisplayStatusResolverTest {

  private static final Instant BEFORE_END = T0.plusSeconds(10 * 60);
  private static final Instant AFTER_END = T0.plusSeconds(40 * 60);

  private final DisplayStatusResolver resolver =
      new DisplayStatusResolver(Clock.fixed(T0, ZoneOffset.UTC));
  private final Step step = StepFixtures.step(1L, "S-047", 0, 30);

  @Test
  void notStartedBeforeEndIsUpcoming() {
    assertThat(resolver.resolve(step, BEFORE_END)).isEqualTo(DisplayStatus.UPCOMING);
  }

  @Test
  void notStartedAfterEndIsOverdue() {
    assertThat(resolver.resolve(step, AFTER_END)).isEqualTo(DisplayStatus.OVERDUE);
  }

  @Test
  void startedAfterEndIsOverdue() {
    step.apply(StepAction.START, null, T0);

    assertThat(resolver.resolve(step, BEFORE_END)).isEqualTo(DisplayStatus.STARTED);
    assertThat(resolver.resolve(step, AFTER_END)).isEqualTo(DisplayStatus.OVERDUE);
  }

  @Test
  void completedLateIsDistinguished() {
    step.apply(StepAction.START, null, T0);
    step.apply(StepAction.COMPLETE, null, AFTER_END);

    assertThat(resolver.resolve(step, AFTER_END)).isEqualTo(DisplayStatus.COMPLETED_LATE);
  }

  @Test
  void settledStatesIgnoreTheClock() {
    step.apply(StepAction.START, null, T0);
    step.apply(StepAction.POSTPONE, "waiting", T0);

    assertThat(resolver.resolve(step, AFTER_END)).isEqualTo(DisplayStatus.POSTPONED);
  }

  @Test
  void openDependencyBlocks() {
    Step dependency = StepFixtures.step(2L, "S-045", 0, 10);
    step.addDependency(dependency);

    assertThat(resolver.resolve(step, BEFORE_END)).isEqualTo(DisplayStatus.BLOCKED);
  }

  @Test
  void skippedDependencyDoesNotBlock() {
    Step dependency = StepFixtures.step(2L, "S-045", 0, 10);
    dependency.apply(StepAction.SKIP, null, T0);
    step.addDependency(dependency);

    assertThat(resolver.resolve(step, BEFORE_END)).isEqualTo(DisplayStatus.UPCOMING);
  }
}
