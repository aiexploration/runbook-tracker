package com.runbooktracker.step.domain;

import com.runbooktracker.runbook.Phase;
import com.runbooktracker.runbook.Runbook;
import com.runbooktracker.team.Team;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/** One runbook step: what is planned, who owns it, and what has actually happened. */
@Entity
@Table(name = "step")
public class Step {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "runbook_id")
  private Runbook runbook;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "phase_id")
  private Phase phase;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "team_id")
  private Team team;

  @Column(nullable = false)
  private String code;

  @Column(nullable = false)
  private String title;

  @Column(nullable = false)
  private String owner;

  @Column(name = "backup_owner")
  private String backupOwner;

  @Column(name = "planned_start", nullable = false)
  private Instant plannedStart;

  @Column(name = "planned_end", nullable = false)
  private Instant plannedEnd;

  @Column(name = "actual_start")
  private Instant actualStart;

  @Column(name = "actual_end")
  private Instant actualEnd;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private StepStatus status = StepStatus.NOT_STARTED;

  @Column(name = "status_comment")
  private String statusComment;

  @Column(nullable = false)
  private boolean mandatory = true;

  @Column(name = "evidence_required", nullable = false)
  private boolean evidenceRequired;

  @ManyToMany(fetch = FetchType.LAZY)
  @JoinTable(
      name = "step_dependency",
      joinColumns = @JoinColumn(name = "step_id"),
      inverseJoinColumns = @JoinColumn(name = "depends_on_step_id"))
  private Set<Step> dependsOn = new HashSet<>();

  @Version private long version;

  protected Step() {}

  /** Creates a not-started step. Planned end must be after planned start. */
  public Step(
      Runbook runbook,
      Phase phase,
      Team team,
      String code,
      String title,
      String owner,
      Instant plannedStart,
      Instant plannedEnd) {
    this.runbook = Objects.requireNonNull(runbook);
    this.phase = phase;
    this.team = Objects.requireNonNull(team);
    this.code = Objects.requireNonNull(code);
    this.title = Objects.requireNonNull(title);
    this.owner = Objects.requireNonNull(owner);
    if (!plannedEnd.isAfter(plannedStart)) {
      throw new IllegalArgumentException("Step " + code + " must end after it starts");
    }
    this.plannedStart = plannedStart;
    this.plannedEnd = plannedEnd;
  }

  /**
   * Applies a person's action at time {@code now}. The {@link StepStateMachine} decides whether the
   * action is allowed, so the rules live in one place.
   *
   * @return the status before the action, for the audit trail
   * @throws IllegalStepTransitionException if the current status does not allow the action
   */
  public StepStatus apply(StepAction action, String comment, Instant now) {
    StepStatus before = status;
    status = StepStateMachine.next(status, action);
    statusComment = comment;
    switch (action) {
      case START -> {
        actualStart = now;
        actualEnd = null;
      }
      case COMPLETE -> actualEnd = now;
      case REOPEN -> {
        actualStart = null;
        actualEnd = null;
      }
      default -> {
        // SKIP, POSTPONE and FAIL change status and comment only.
      }
    }
    return before;
  }

  /** Completed after its planned end. Only meaningful once the step is completed. */
  public boolean isCompletedLate() {
    return status == StepStatus.COMPLETED && actualEnd != null && actualEnd.isAfter(plannedEnd);
  }

  /** Adds a step that must be completed (or skipped) before this one is unblocked. */
  public void addDependency(Step other) {
    if (other == this) {
      throw new IllegalArgumentException("A step cannot depend on itself");
    }
    dependsOn.add(other);
  }

  public Long getId() {
    return id;
  }

  public Runbook getRunbook() {
    return runbook;
  }

  public Phase getPhase() {
    return phase;
  }

  public Team getTeam() {
    return team;
  }

  public String getCode() {
    return code;
  }

  public String getTitle() {
    return title;
  }

  public String getOwner() {
    return owner;
  }

  public String getBackupOwner() {
    return backupOwner;
  }

  public void setBackupOwner(String backupOwner) {
    this.backupOwner = backupOwner;
  }

  public Instant getPlannedStart() {
    return plannedStart;
  }

  public Instant getPlannedEnd() {
    return plannedEnd;
  }

  public Instant getActualStart() {
    return actualStart;
  }

  public Instant getActualEnd() {
    return actualEnd;
  }

  public StepStatus getStatus() {
    return status;
  }

  public String getStatusComment() {
    return statusComment;
  }

  public boolean isMandatory() {
    return mandatory;
  }

  public void setMandatory(boolean mandatory) {
    this.mandatory = mandatory;
  }

  public boolean isEvidenceRequired() {
    return evidenceRequired;
  }

  public void setEvidenceRequired(boolean evidenceRequired) {
    this.evidenceRequired = evidenceRequired;
  }

  public Set<Step> getDependsOn() {
    return Collections.unmodifiableSet(dependsOn);
  }

  public long getVersion() {
    return version;
  }
}
