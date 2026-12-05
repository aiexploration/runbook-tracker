package com.runbooktracker.runbook;

import com.runbooktracker.common.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read use cases for runbooks. */
@Service
@Transactional(readOnly = true)
public class RunbookService {

  private final RunbookRepository runbooks;
  private final PhaseRepository phases;
  private final Clock clock;

  public RunbookService(RunbookRepository runbooks, PhaseRepository phases, Clock clock) {
    this.runbooks = runbooks;
    this.phases = phases;
    this.clock = clock;
  }

  /** Creates a runbook covering the given window. */
  @Transactional
  public Runbook create(String name, Instant windowStart, Instant windowEnd) {
    return runbooks.save(new Runbook(name, windowStart, windowEnd, Instant.now(clock)));
  }

  /** Adds a phase to a runbook in the given position. */
  @Transactional
  public Phase addPhase(Runbook runbook, String name, int seq) {
    return phases.save(new Phase(runbook, name, seq));
  }

  public List<RunbookDto> list() {
    return runbooks.findAllByOrderByWindowStartDesc().stream().map(RunbookDto::from).toList();
  }

  public RunbookDto get(Long id) {
    return RunbookDto.from(require(id));
  }

  public boolean hasAny() {
    return runbooks.count() > 0;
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
