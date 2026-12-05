package com.runbooktracker.evidence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence for {@link Evidence}. */
public interface EvidenceRepository extends JpaRepository<Evidence, Long> {

  List<Evidence> findByStepIdOrderByUploadedAtDescIdDesc(Long stepId);
}
