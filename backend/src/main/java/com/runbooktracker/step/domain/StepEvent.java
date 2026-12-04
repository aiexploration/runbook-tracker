package com.runbooktracker.step.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/** Append-only audit record. Never updated or deleted by the application. */
@Entity
@Table(name = "step_event")
public class StepEvent {

  /** What happened. */
  public enum Type {
    STATUS_CHANGED,
    COMMENT_UPDATED,
    EVIDENCE_ADDED,
    IMPORTED
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "step_id", nullable = false)
  private Long stepId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Type type;

  @Enumerated(EnumType.STRING)
  @Column(name = "from_status")
  private StepStatus fromStatus;

  @Enumerated(EnumType.STRING)
  @Column(name = "to_status")
  private StepStatus toStatus;

  @Column(nullable = false)
  private String actor;

  private String comment;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  protected StepEvent() {}

  private StepEvent(
      Long stepId,
      Type type,
      StepStatus fromStatus,
      StepStatus toStatus,
      String actor,
      String comment,
      Instant occurredAt) {
    this.stepId = Objects.requireNonNull(stepId);
    this.type = type;
    this.fromStatus = fromStatus;
    this.toStatus = toStatus;
    this.actor = Objects.requireNonNull(actor);
    this.comment = comment;
    this.occurredAt = Objects.requireNonNull(occurredAt);
  }

  public static StepEvent statusChanged(
      Long stepId, StepStatus from, StepStatus to, String actor, String comment, Instant at) {
    return new StepEvent(stepId, Type.STATUS_CHANGED, from, to, actor, comment, at);
  }

  public static StepEvent of(Long stepId, Type type, String actor, String comment, Instant at) {
    return new StepEvent(stepId, type, null, null, actor, comment, at);
  }

  public Long getId() {
    return id;
  }

  public Long getStepId() {
    return stepId;
  }

  public Type getType() {
    return type;
  }

  public StepStatus getFromStatus() {
    return fromStatus;
  }

  public StepStatus getToStatus() {
    return toStatus;
  }

  public String getActor() {
    return actor;
  }

  public String getComment() {
    return comment;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }
}
