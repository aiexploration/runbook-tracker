package com.runbooktracker.step.service;

import static com.runbooktracker.step.StepFixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.runbook.RunbookService;
import com.runbooktracker.step.StepFixtures;
import com.runbooktracker.step.domain.RunbookStepDetail;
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
  private final RunbookStepDetailRepository details = mock(RunbookStepDetailRepository.class);
  private final StepEventRepository events = mock(StepEventRepository.class);
  private final RunbookService runbooks = mock(RunbookService.class);
  private final StepQueryService service =
      new StepQueryService(steps, details, events, runbooks, StepFixtures.mapper());

  @Test
  void returnsWholeRunbookAsDtosWhenNoWindowGiven() {
    Step step = StepFixtures.step(10L, "S-001", 0, 60);
    when(steps.findByRunbookIdOrderByPlannedStartAscCodeAsc(1L)).thenReturn(List.of(step));

    List<StepDto> result = service.stepsInWindow(1L, null, null);

    assertThat(result)
        .singleElement()
        .satisfies(
            dto -> {
              assertThat(dto.code()).isEqualTo("S-001");
              assertThat(dto.teamName()).isEqualTo("DB");
            });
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
    doThrow(new NotFoundException("Runbook", 99L)).when(runbooks).requireExists(99L);

    assertThatThrownBy(() -> service.stepsInWindow(99L, null, null))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void stepDetailIncludesRunbookTextWhenImported() {
    Step step = StepFixtures.step(10L, "S-047", 0, 30);
    RunbookStepDetail detail = new RunbookStepDetail(1L, "S-047", 47);
    detail.setDescription("Promote the replica");
    detail.setRollback("Fail back to the old primary");
    when(steps.findWithDetailsById(10L)).thenReturn(Optional.of(step));
    when(details.findByRunbookIdAndStepCode(1L, "S-047")).thenReturn(Optional.of(detail));

    StepDetailDto dto = service.stepDetail(10L);

    assertThat(dto.step().code()).isEqualTo("S-047");
    assertThat(dto.description()).isEqualTo("Promote the replica");
    assertThat(dto.rollback()).isEqualTo("Fail back to the old primary");
  }

  @Test
  void stepDetailWithoutRunbookTextHasNullText() {
    when(steps.findWithDetailsById(10L))
        .thenReturn(Optional.of(StepFixtures.step(10L, "S-047", 0, 30)));
    when(details.findByRunbookIdAndStepCode(1L, "S-047")).thenReturn(Optional.empty());

    assertThat(service.stepDetail(10L).description()).isNull();
  }

  @Test
  void unknownStepIsNotFound() {
    when(steps.findWithDetailsById(5L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.stepDetail(5L)).isInstanceOf(NotFoundException.class);
  }

  @Test
  void eventsOfUnknownStepAreNotFoundWithoutLoadingTheStep() {
    when(steps.existsById(5L)).thenReturn(false);

    assertThatThrownBy(() -> service.events(5L)).isInstanceOf(NotFoundException.class);
    verify(steps, never()).findWithDetailsById(any());
  }
}
