package com.runbooktracker.step.service;

import com.runbooktracker.runbook.Runbook;
import com.runbooktracker.step.domain.RunbookStepDetail;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.persistence.RunbookStepDetailRepository;
import com.runbooktracker.step.persistence.StepRepository;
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

  public StepCatalogService(StepRepository steps, RunbookStepDetailRepository details) {
    this.steps = steps;
    this.details = details;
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

  private static RunbookStepDetail detailOf(Runbook runbook, NewStep n) {
    RunbookStepDetail detail = new RunbookStepDetail(runbook.getId(), n.code(), n.stepNo());
    detail.setDescription(n.description());
    detail.setInstructions(n.instructions());
    detail.setRollback(n.rollback());
    return detail;
  }
}
