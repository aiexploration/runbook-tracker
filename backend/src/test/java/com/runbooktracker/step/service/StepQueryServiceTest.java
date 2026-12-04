package com.runbooktracker.step.service;

import static com.runbooktracker.step.StepFixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.runbook.RunbookService;
import com.runbooktracker.step.StepFixtures;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.persistence.RunbookStepDetailRepository;
import com.runbooktracker.step.persistence.StepEventRepository;
import com.runbooktracker.step.persistence.StepRepository;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StepQueryServiceTest {

  private final StepRepository steps = mock(StepRepository.class);
  private final RunbookService runbooks = mock(RunbookService.class);
  private final StepQueryService service =
      new StepQueryService(
          steps,
          mock(RunbookStepDetailRepository.class),
          mock(StepEventRepository.class),
          runbooks);

  @Test
  void returnsWholeRunbookWhenNoWindowGiven() {
    Step step = StepFixtures.step(10L, "S-001", 0, 60);
    when(steps.findByRunbookIdOrderByPlannedStartAscCodeAsc(1L)).thenReturn(List.of(step));

    assertThat(service.stepsInWindow(1L, null, null)).containsExactly(step);
  }

  @Test
  void queriesWindowWhenBothBoundsGiven() {
    service.stepsInWindow(1L, T0, T0.plus(Duration.ofHours(8)));

    verify(steps).findInWindow(1L, T0, T0.plus(Duration.ofHours(8)));
  }

  @Test
  void rejectsHalfOpenWindow() {
    assertThatThrownBy(() -> service.stepsInWindow(1L, T0, null))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void rejectsWindowThatEndsBeforeItStarts() {
    assertThatThrownBy(() -> service.stepsInWindow(1L, T0, T0))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void rejectsWindowLongerThanSevenDays() {
    assertThatThrownBy(() -> service.stepsInWindow(1L, T0, T0.plus(Duration.ofDays(8))))
        .isInstanceOf(InvalidRequestException.class);
    verify(steps, never()).findInWindow(any(), any(), any());
  }

  @Test
  void unknownRunbookIsNotFound() {
    when(runbooks.require(99L)).thenThrow(new NotFoundException("Runbook", 99L));

    assertThatThrownBy(() -> service.stepsInWindow(99L, null, null))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void unknownStepIsNotFound() {
    when(steps.findWithDetailsById(5L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.step(5L)).isInstanceOf(NotFoundException.class);
  }
}
