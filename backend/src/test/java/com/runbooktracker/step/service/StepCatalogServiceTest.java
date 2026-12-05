package com.runbooktracker.step.service;

import static com.runbooktracker.step.StepFixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.step.StepFixtures;
import com.runbooktracker.step.domain.IllegalStepTransitionException;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.domain.StepEvent;
import com.runbooktracker.step.domain.StepStatus;
import com.runbooktracker.step.persistence.RunbookStepDetailRepository;
import com.runbooktracker.step.persistence.StepEventRepository;
import com.runbooktracker.step.persistence.StepRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class StepCatalogServiceTest {

  private final StepRepository steps = mock(StepRepository.class);
  private final StepEventRepository events = mock(StepEventRepository.class);
  private final StepCatalogService service =
      new StepCatalogService(steps, mock(RunbookStepDetailRepository.class), events);

  private Step step;

  @BeforeEach
  void setUp() {
    step = StepFixtures.step(10L, "S-047", 0, 30);
    when(steps.findById(10L)).thenReturn(Optional.of(step));
  }

  @Test
  void recordsStartAndCompleteAtTheGivenTimesWithAudit() {
    Instant started = T0.plusSeconds(60);
    Instant completed = T0.plusSeconds(40 * 60);

    service.recordHistory(10L, StepAction.START, null, started, "demo");
    service.recordHistory(10L, StepAction.COMPLETE, null, completed, "demo");

    assertThat(step.getStatus()).isEqualTo(StepStatus.COMPLETED);
    assertThat(step.getActualStart()).isEqualTo(started);
    assertThat(step.getActualEnd()).isEqualTo(completed);
    assertThat(step.isCompletedLate()).isTrue();
    ArgumentCaptor<StepEvent> saved = ArgumentCaptor.forClass(StepEvent.class);
    verify(events, times(2)).save(saved.capture());
    List<StepEvent> audit = saved.getAllValues();
    assertThat(audit)
        .extracting(StepEvent::getToStatus)
        .containsExactly(StepStatus.STARTED, StepStatus.COMPLETED);
    assertThat(audit).extracting(StepEvent::getOccurredAt).containsExactly(started, completed);
    assertThat(audit).extracting(StepEvent::getActor).containsOnly("demo");
  }

  @Test
  void disallowedActionWritesNoEvent() {
    assertThatThrownBy(() -> service.recordHistory(10L, StepAction.COMPLETE, null, T0, "demo"))
        .isInstanceOf(IllegalStepTransitionException.class);
    verify(events, never()).save(any());
  }

  @Test
  void unknownStepIsNotFound() {
    when(steps.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.recordHistory(99L, StepAction.START, null, T0, "demo"))
        .isInstanceOf(NotFoundException.class);
  }
}
