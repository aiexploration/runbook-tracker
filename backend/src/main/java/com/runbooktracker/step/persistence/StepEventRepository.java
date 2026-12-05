package com.runbooktracker.step.persistence;

import com.runbooktracker.step.domain.StepEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence for the append-only {@link StepEvent} audit trail. */
public interface StepEventRepository extends JpaRepository<StepEvent, Long> {

  /** Newest first; id breaks ties between events with the same timestamp. */
  List<StepEvent> findByStepIdOrderByOccurredAtDescIdDesc(Long stepId);
}
