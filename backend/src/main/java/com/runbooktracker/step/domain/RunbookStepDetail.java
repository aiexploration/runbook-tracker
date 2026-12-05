package com.runbooktracker.step.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

/**
 * The runbook's own text for a step (what to do, how, how to roll back), keyed by runbook id and
 * step code so it can be re-imported without touching tracking data.
 */
@Entity
@Table(name = "runbook_step_detail")
public class RunbookStepDetail {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "runbook_id", nullable = false)
  private Long runbookId;

  @Column(name = "step_code", nullable = false)
  private String stepCode;

  @Column(name = "step_no", nullable = false)
  private int stepNo;

  private String description;

  private String instructions;

  private String rollback;

  protected RunbookStepDetail() {}

  public RunbookStepDetail(Long runbookId, String stepCode, int stepNo) {
    this.runbookId = Objects.requireNonNull(runbookId);
    this.stepCode = Objects.requireNonNull(stepCode);
    this.stepNo = stepNo;
  }

  public Long getId() {
    return id;
  }

  public Long getRunbookId() {
    return runbookId;
  }

  public String getStepCode() {
    return stepCode;
  }

  public int getStepNo() {
    return stepNo;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getInstructions() {
    return instructions;
  }

  public void setInstructions(String instructions) {
    this.instructions = instructions;
  }

  public String getRollback() {
    return rollback;
  }

  public void setRollback(String rollback) {
    this.rollback = rollback;
  }
}
