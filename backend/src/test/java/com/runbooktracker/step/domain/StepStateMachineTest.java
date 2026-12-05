package com.runbooktracker.step.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StepStateMachineTest {

  @ParameterizedTest(name = "{0} + {1} -> {2}")
  @CsvSource({
    "NOT_STARTED, START,    STARTED",
    "NOT_STARTED, SKIP,     SKIPPED",
    "POSTPONED,   START,    STARTED",
    "POSTPONED,   SKIP,     SKIPPED",
    "FAILED,      START,    STARTED",
    "FAILED,      SKIP,     SKIPPED",
    "STARTED,     COMPLETE, COMPLETED",
    "STARTED,     POSTPONE, POSTPONED",
    "STARTED,     FAIL,     FAILED",
    "COMPLETED,   REOPEN,   NOT_STARTED",
    "SKIPPED,     REOPEN,   NOT_STARTED"
  })
  void allowedTransitions(StepStatus from, StepAction action, StepStatus to) {
    assertThat(StepStateMachine.next(from, action)).isEqualTo(to);
  }

  @Test
  void everyOtherCombinationIsRejected() {
    int rejected = 0;
    for (StepStatus status : StepStatus.values()) {
      Set<StepAction> allowed = StepStateMachine.allowedActions(status);
      for (StepAction action : EnumSet.complementOf(EnumSet.copyOf(allowed))) {
        assertThatThrownBy(() -> StepStateMachine.next(status, action))
            .isInstanceOf(IllegalStepTransitionException.class)
            .hasMessageContaining(status.name());
        rejected++;
      }
    }
    assertThat(rejected).isEqualTo(6 * 6 - 11);
  }

  @Test
  void startedStepOffersCompletePostponeFail() {
    assertThat(StepStateMachine.allowedActions(StepStatus.STARTED))
        .containsExactlyInAnyOrder(StepAction.COMPLETE, StepAction.POSTPONE, StepAction.FAIL);
  }
}
