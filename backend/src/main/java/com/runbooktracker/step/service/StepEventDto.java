package com.runbooktracker.step.service;

import com.runbooktracker.step.domain.StepEvent;
import com.runbooktracker.step.domain.StepStatus;
import java.time.Instant;

/** API view of one audit record. */
public record StepEventDto(
    Long id,
    StepEvent.Type type,
    StepStatus fromStatus,
    StepStatus toStatus,
    String actor,
    String comment,
    Instant occurredAt) {

  public static StepEventDto from(StepEvent event) {
    return new StepEventDto(
        event.getId(),
        event.getType(),
        event.getFromStatus(),
        event.getToStatus(),
        event.getActor(),
        event.getComment(),
        event.getOccurredAt());
  }
}
