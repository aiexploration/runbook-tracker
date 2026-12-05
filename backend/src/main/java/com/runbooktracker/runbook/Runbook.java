package com.runbooktracker.runbook;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/** A runbook: a named set of steps executed within a time window (typically 1–3 days). */
@Entity
@Table(name = "runbook")
public class Runbook {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String name;

  private String description;

  @Column(name = "window_start", nullable = false)
  private Instant windowStart;

  @Column(name = "window_end", nullable = false)
  private Instant windowEnd;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected Runbook() {}

  public Runbook(String name, Instant windowStart, Instant windowEnd, Instant createdAt) {
    this.name = Objects.requireNonNull(name);
    this.createdAt = Objects.requireNonNull(createdAt);
    resizeWindow(windowStart, windowEnd);
  }

  /** Sets the execution window. The end must be after the start. */
  public void resizeWindow(Instant start, Instant end) {
    if (!end.isAfter(start)) {
      throw new IllegalArgumentException("Runbook window must end after it starts");
    }
    this.windowStart = start;
    this.windowEnd = end;
  }

  public Long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public Instant getWindowStart() {
    return windowStart;
  }

  public Instant getWindowEnd() {
    return windowEnd;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
