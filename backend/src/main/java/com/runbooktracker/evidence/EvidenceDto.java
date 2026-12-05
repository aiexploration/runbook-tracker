package com.runbooktracker.evidence;

import java.time.Instant;

/** API view of one evidence file. */
public record EvidenceDto(
    Long id,
    Long stepId,
    String fileName,
    String contentType,
    long sizeBytes,
    String sha256,
    String uploadedBy,
    Instant uploadedAt) {

  static EvidenceDto from(Evidence e) {
    return new EvidenceDto(
        e.getId(),
        e.getStepId(),
        e.getFileName(),
        e.getContentType(),
        e.getSizeBytes(),
        e.getSha256(),
        e.getUploadedBy(),
        e.getUploadedAt());
  }
}
