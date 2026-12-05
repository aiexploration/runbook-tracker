package com.runbooktracker.importer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** A record of one completed import, for traceability. */
@Entity
@Table(name = "import_batch")
public class ImportBatch {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "runbook_id")
  private Long runbookId;

  @Column(name = "file_name", nullable = false)
  private String fileName;

  @Column(name = "row_count", nullable = false)
  private int rowCount;

  @Column(nullable = false)
  private String status;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  protected ImportBatch() {}

  public ImportBatch(Long runbookId, String fileName, int rowCount, Instant createdAt) {
    this.runbookId = runbookId;
    this.fileName = fileName;
    this.rowCount = rowCount;
    this.status = "IMPORTED";
    this.createdAt = createdAt;
  }

  public Long getId() {
    return id;
  }
}
