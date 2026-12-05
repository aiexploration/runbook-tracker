package com.runbooktracker.step.service;

import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.runbook.Runbook;
import com.runbooktracker.step.domain.RunbookStepDetail;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.domain.StepEvent;
import com.runbooktracker.step.domain.StepStatus;
import com.runbooktracker.step.persistence.RunbookStepDetailRepository;
import com.runbooktracker.step.persistence.StepEventRepository;
import com.runbooktracker.step.persistence.StepRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates a runbook's steps, their dependencies and their runbook text in one go. */
@Service
public class StepCatalogService {

  private final StepRepository steps;
  private final RunbookStepDetailRepository details;
  private final StepEventRepository events;

  public StepCatalogService(
      StepRepository steps, RunbookStepDetailRepository details, StepEventRepository events) {
    this.steps = steps;
    this.details = details;
    this.events = events;
  }

  /**
   * Saves all steps for a runbook. Input must already be validated: codes unique and every
   * dependency present in the batch.
   *
   * @return the saved steps in input order
   */
  @Transactional
  public List<Step> createAll(Runbook runbook, List<NewStep> newSteps) {
    Map<String, Step> byCode = new LinkedHashMap<>();
    for (NewStep n : newSteps) {
      Step step =
          new Step(
              runbook,
              n.phase(),
              n.team(),
              n.code(),
              n.title(),
              n.owner(),
              n.plannedStart(),
              n.plannedEnd());
      step.setBackupOwner(n.backupOwner());
      step.setMandatory(n.mandatory());
      step.setEvidenceRequired(n.evidenceRequired());
      byCode.put(n.code(), step);
    }
    for (NewStep n : newSteps) {
      Step step = byCode.get(n.code());
      n.dependsOn().forEach(code -> step.addDependency(byCode.get(code)));
    }
    List<Step> saved = steps.saveAll(byCode.values());
    details.saveAll(newSteps.stream().map(n -> detailOf(runbook, n)).toList());
    return saved;
  }

  /**
   * Records something that already happened to a step, at the time it happened. Today only the
   * local demo data uses it; it is the intended basis for importing actual times from a file. Goes
   * through the same state machine and writes the same audit event as a live action, but publishes
   * no {@link StepChangedEvent}: callers seed data in bulk before anyone is watching.
   */
  @Transactional
  public void recordHistory(
      Long stepId, StepAction action, String comment, Instant at, String actor) {
    Step step = steps.findById(stepId).orElseThrow(() -> new NotFoundException("Step", stepId));
    StepStatus before = step.apply(action, comment, at);
    events.save(StepEvent.statusChanged(stepId, before, step.getStatus(), actor, comment, at));
  }

  private static RunbookStepDetail detailOf(Runbook runbook, NewStep n) {
    RunbookStepDetail detail = new RunbookStepDetail(runbook.getId(), n.code(), n.stepNo());
    detail.setDescription(n.description());
    detail.setInstructions(n.instructions());
    detail.setRollback(n.rollback());
    return detail;
  }
}
