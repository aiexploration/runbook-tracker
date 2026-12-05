package com.runbooktracker.importer;

import org.springframework.data.jpa.repository.JpaRepository;

/** Persistence for {@link ImportBatch}. */
public interface ImportBatchRepository extends JpaRepository<ImportBatch, Long> {}
