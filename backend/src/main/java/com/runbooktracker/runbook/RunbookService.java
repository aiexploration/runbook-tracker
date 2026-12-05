package com.runbooktracker.runbook;

import com.runbooktracker.common.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read use cases for runbooks. */
@Service
@Transactional(readOnly = true)
public class RunbookService {

  private final RunbookRepository runbooks;

  public RunbookService(RunbookRepository runbooks) {
    this.runbooks = runbooks;
  }

  public List<RunbookDto> list() {
    return runbooks.findAllByOrderByWindowStartDesc().stream().map(RunbookDto::from).toList();
  }

  public RunbookDto get(Long id) {
    return RunbookDto.from(require(id));
  }

  public boolean exists(Long id) {
    return runbooks.existsById(id);
  }

  /** Throws {@link NotFoundException} unless the runbook exists. For use by other features. */
  public void requireExists(Long id) {
    if (!runbooks.existsById(id)) {
      throw new NotFoundException("Runbook", id);
    }
  }

  private Runbook require(Long id) {
    return runbooks.findById(id).orElseThrow(() -> new NotFoundException("Runbook", id));
  }
}
