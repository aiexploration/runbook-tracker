package com.runbooktracker.step.persistence;

import com.runbooktracker.step.domain.Step;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Persistence for {@link Step}. */
public interface StepRepository extends JpaRepository<Step, Long> {

  /** Steps of a runbook that overlap the window [from, to), with team and phase loaded. */
  @EntityGraph(attributePaths = {"team", "phase", "dependsOn"})
  @Query(
      """
      select s from Step s
      where s.runbook.id = :runbookId
        and s.plannedEnd > :from and s.plannedStart < :to
      order by s.plannedStart, s.code
      """)
  List<Step> findInWindow(
      @Param("runbookId") Long runbookId, @Param("from") Instant from, @Param("to") Instant to);

  @EntityGraph(attributePaths = {"team", "phase", "dependsOn"})
  List<Step> findByRunbookIdOrderByPlannedStartAscCodeAsc(Long runbookId);

  @EntityGraph(attributePaths = {"team", "phase", "dependsOn"})
  Optional<Step> findWithDetailsById(Long id);

  Optional<Step> findByRunbookIdAndCode(Long runbookId, String code);
}
