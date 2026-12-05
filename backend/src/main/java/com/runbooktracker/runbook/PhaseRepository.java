package com.runbooktracker.runbook;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence for {@link Phase}. */
public interface PhaseRepository extends JpaRepository<Phase, Long> {

  List<Phase> findByRunbookIdOrderBySeq(Long runbookId);
}
