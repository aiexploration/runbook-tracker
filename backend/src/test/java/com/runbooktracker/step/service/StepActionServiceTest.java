package com.runbooktracker.step.service;

import static com.runbooktracker.step.StepFixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.runbooktracker.common.ConflictException;
import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.step.StepFixtures;
import com.runbooktracker.step.domain.IllegalStepTransitionException;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.domain.StepEvent;
import com.runbooktracker.step.domain.StepStatus;
import com.runbooktracker.step.persistence.StepEventRepository;
import com.runbooktracker.step.persistence.StepRepository;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;

class StepActionServiceTest {

  private final StepRepository steps = mock(StepRepository.class);
  private final StepEventRepository events = mock(StepEventRepository.class);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final Clock clock = Clock.fixed(T0.plusSeconds(600), ZoneOffset.UTC);
  private final StepActionService service =
      new StepActionService(steps, events, publisher, StepFixtures.mapper(), clock);

  private Step step;

  @BeforeEach
  void setUp() {
    step = StepFixtures.step(10L, "S-047", 0, 30);
    when(steps.findWithDetailsById(10L)).thenReturn(Optional.of(step));
  }

  @Test
  void startAuditsPublishesAndReturnsDto() {
    StepDto result = service.apply(10L, StepAction.START, null, 0L, "r.patel");

    assertThat(result.status()).isEqualTo(StepStatus.STARTED);
    ArgumentCaptor<StepEvent> event = ArgumentCaptor.forClass(StepEvent.class);
    verify(events).save(event.capture());
    assertThat(event.getValue().getFromStatus()).isEqualTo(StepStatus.NOT_STARTED);
    assertThat(event.getValue().getToStatus()).isEqualTo(StepStatus.STARTED);
    assertThat(event.getValue().getActor()).isEqualTo("r.patel");
    assertThat(event.getValue().getOccurredAt()).isEqualTo(T0.plusSeconds(600));
    verify(publisher).publishEvent(new StepChangedEvent(1L, 10L));
  }

  @Test
  void flushesBeforeMappingSoTheDtoCarriesTheNewVersion() {
    service.apply(10L, StepAction.START, null, 0L, "r.patel");

    InOrder order = inOrder(events, steps, publisher);
    order.verify(events).save(any());
    order.verify(steps).flush();
    order.verify(publisher).publishEvent(any(StepChangedEvent.class));
  }

  @Test
  void blankCommentIsStoredAsNull() {
    service.apply(10L, StepAction.START, "   ", 0L, "r.patel");

    assertThat(step.getStatusComment()).isNull();
  }

  @Test
  void disallowedActionIsRejectedWithoutAudit() {
    assertThatThrownBy(() -> service.apply(10L, StepAction.COMPLETE, null, 0L, "r.patel"))
        .isInstanceOf(IllegalStepTransitionException.class);
    verify(events, never()).save(any());
    verify(publisher, never()).publishEvent(any());
  }

  @Test
  void staleVersionIsRejected() {
    assertThatThrownBy(() -> service.apply(10L, StepAction.START, null, 5L, "r.patel"))
        .isInstanceOf(ConflictException.class)
        .extracting("code")
        .isEqualTo("STALE_UPDATE");
    verify(events, never()).save(any());
  }

  @Test
  void unknownStepIsNotFound() {
    when(steps.findWithDetailsById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.apply(99L, StepAction.START, null, 0L, "r.patel"))
        .isInstanceOf(NotFoundException.class);
  }
}
