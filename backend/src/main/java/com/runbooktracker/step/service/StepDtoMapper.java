package com.runbooktracker.step.service;

import com.runbooktracker.step.domain.DisplayStatusResolver;
import com.runbooktracker.step.domain.RunbookStepDetail;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepStateMachine;
import java.util.Comparator;
import org.springframework.stereotype.Component;

/** Maps step entities to API records. Called inside service transactions only. */
@Component
public class StepDtoMapper {

  private final DisplayStatusResolver displayStatus;

  public StepDtoMapper(DisplayStatusResolver displayStatus) {
    this.displayStatus = displayStatus;
  }

  /** Maps a step. Team, phase and dependencies must already be loaded. */
  public StepDto toDto(Step step) {
    return new StepDto(
        step.getId(),
        step.getCode(),
        step.getTitle(),
        step.getTeam().getId(),
        step.getTeam().getName(),
        step.getPhase() == null ? null : step.getPhase().getName(),
        step.getOwner(),
        step.getBackupOwner(),
        step.getPlannedStart(),
        step.getPlannedEnd(),
        step.getActualStart(),
        step.getActualEnd(),
        step.getStatus(),
        displayStatus.resolve(step),
        StepStateMachine.allowedActions(step.getStatus()).stream().sorted().toList(),
        step.getStatusComment(),
        step.getDependsOn().stream().map(Step::getCode).sorted(Comparator.naturalOrder()).toList(),
        step.isEvidenceRequired(),
        step.getVersion());
  }

  /** Maps a step with its runbook text; {@code detail} may be null if none was imported. */
  public StepDetailDto toDetailDto(Step step, RunbookStepDetail detail) {
    StepDto dto = toDto(step);
    if (detail == null) {
      return new StepDetailDto(dto, null, null, null);
    }
    return new StepDetailDto(
        dto, detail.getDescription(), detail.getInstructions(), detail.getRollback());
  }
}
