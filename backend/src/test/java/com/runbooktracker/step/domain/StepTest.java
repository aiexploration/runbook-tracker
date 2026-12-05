package com.runbooktracker.step.domain;

import static com.runbooktracker.step.StepFixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.runbooktracker.step.StepFixtures;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class StepTest {

  private final Step step = StepFixtures.step(1L, "S-047", 0, 30);

  @Test
  void startRecordsActualStart() {
    Instant at = T0.plusSeconds(120);

    StepStatus before = step.apply(StepAction.START, null, at);

    assertThat(before).isEqualTo(StepStatus.NOT_STARTED);
    assertThat(step.getStatus()).isEqualTo(StepStatus.STARTED);
    assertThat(step.getActualStart()).isEqualTo(at);
  }

  @Test
  void completingAfterPlannedEndMarksLate() {
    step.apply(StepAction.START, null, T0);
    step.apply(StepAction.COMPLETE, null, T0.plusSeconds(45 * 60));

    assertThat(step.isCompletedLate()).isTrue();
  }

  @Test
  void completingOnTimeIsNotLate() {
    step.apply(StepAction.START, null, T0);
    step.apply(StepAction.COMPLETE, null, T0.plusSeconds(20 * 60));

    assertThat(step.isCompletedLate()).isFalse();
  }

  @Test
  void postponeKeepsComment() {
    step.apply(StepAction.START, null, T0);
    step.apply(StepAction.POSTPONE, "Lock held by month-end job", T0.plusSeconds(60));

    assertThat(step.getStatus()).isEqualTo(StepStatus.POSTPONED);
    assertThat(step.getStatusComment()).isEqualTo("Lock held by month-end job");
  }

  @Test
  void reopenClearsActualTimes() {
    step.apply(StepAction.START, null, T0);
    step.apply(StepAction.COMPLETE, null, T0.plusSeconds(60));
    step.apply(StepAction.REOPEN, null, T0.plusSeconds(120));

    assertThat(step.getStatus()).isEqualTo(StepStatus.NOT_STARTED);
    assertThat(step.getActualStart()).isNull();
    assertThat(step.getActualEnd()).isNull();
  }

  @Test
  void cannotCompleteWithoutStarting() {
    assertThatThrownBy(() -> step.apply(StepAction.COMPLETE, null, T0))
        .isInstanceOf(IllegalStepTransitionException.class);
    assertThat(step.getStatus()).isEqualTo(StepStatus.NOT_STARTED);
  }

  @Test
  void completingReplacesThePostponeComment() {
    step.apply(StepAction.START, null, T0);
    step.apply(StepAction.POSTPONE, "waiting for lock", T0.plusSeconds(60));
    step.apply(StepAction.START, null, T0.plusSeconds(120));
    step.apply(StepAction.COMPLETE, null, T0.plusSeconds(180));

    assertThat(step.getStatusComment()).isNull();
  }

  @Test
  void retryAfterFailureRecordsNewActualStart() {
    step.apply(StepAction.START, null, T0);
    step.apply(StepAction.FAIL, "script error", T0.plusSeconds(60));
    step.apply(StepAction.START, null, T0.plusSeconds(600));

    assertThat(step.getActualStart()).isEqualTo(T0.plusSeconds(600));
    assertThat(step.getStatus()).isEqualTo(StepStatus.STARTED);
  }

  @Test
  void cannotDependOnItself() {
    assertThatThrownBy(() -> step.addDependency(step)).isInstanceOf(IllegalArgumentException.class);
  }
}
