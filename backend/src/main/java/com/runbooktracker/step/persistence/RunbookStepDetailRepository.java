package com.runbooktracker.step.persistence;

import com.runbooktracker.step.domain.RunbookStepDetail;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence for {@link RunbookStepDetail}. */
public interface RunbookStepDetailRepository extends JpaRepository<RunbookStepDetail, Long> {

  Optional<RunbookStepDetail> findByRunbookIdAndStepCode(Long runbookId, String stepCode);
}
