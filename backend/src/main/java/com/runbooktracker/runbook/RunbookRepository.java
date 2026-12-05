package com.runbooktracker.runbook;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence for {@link Runbook}. */
public interface RunbookRepository extends JpaRepository<Runbook, Long> {

  List<Runbook> findAllByOrderByWindowStartDesc();
}
