package com.runbooktracker.evidence;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.step.service.StepAuditService;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Upload, list and download evidence for a step. */
@Service
public class EvidenceService {

  private static final Logger log = LoggerFactory.getLogger(EvidenceService.class);

  /** Most files accepted in one upload. */
  static final int MAX_FILES = 10;

  private final EvidenceRepository evidence;
  private final EvidenceStorage storage;
  private final EvidencePolicy policy;
  private final StepAuditService steps;
  private final Clock clock;

  public EvidenceService(
      EvidenceRepository evidence,
      EvidenceStorage storage,
      EvidencePolicy policy,
      StepAuditService steps,
      Clock clock) {
    this.evidence = evidence;
    this.storage = storage;
    this.policy = policy;
    this.steps = steps;
    this.clock = clock;
  }

  /** One file to upload: its original name and a way to read it. */
  public record Upload(String originalName, ContentSupplier content) {}

  /** Opens an upload's content; may be called once. */
  @FunctionalInterface
  public interface ContentSupplier {
    InputStream open() throws IOException;
  }

  /**
   * Stores every file and records it against the step. All files are checked before any is stored;
   * if saving fails, files already written are removed.
   *
   * @throws NotFoundException if the step does not exist
   * @throws InvalidRequestException if there are no files, too many, or one is not allowed
   */
  @Transactional
  public List<EvidenceDto> upload(Long stepId, List<Upload> uploads, String actor) {
    steps.requireExists(stepId);
    if (uploads.isEmpty()) {
      throw new InvalidRequestException("Choose at least one file");
    }
    if (uploads.size() > MAX_FILES) {
      throw new InvalidRequestException("Upload at most " + MAX_FILES + " files at a time");
    }
    List<String> names = uploads.stream().map(u -> policy.cleanName(u.originalName())).toList();
    List<String> types = names.stream().map(policy::contentTypeFor).toList();

    List<String> writtenKeys = new ArrayList<>();
    removeFilesIfRolledBack(writtenKeys);
    List<EvidenceDto> saved = new ArrayList<>();
    Instant now = Instant.now(clock);
    for (int i = 0; i < uploads.size(); i++) {
      EvidenceStorage.StoredFile stored = store(uploads.get(i));
      writtenKeys.add(stored.key());
      Evidence row =
          evidence.save(new Evidence(stepId, names.get(i), types.get(i), stored, actor, now));
      steps.evidenceAdded(stepId, actor, names.get(i));
      saved.add(EvidenceDto.from(row));
    }
    log.info("Stored {} evidence file(s) for step {}", saved.size(), stepId);
    return saved;
  }

  @Transactional(readOnly = true)
  public List<EvidenceDto> list(Long stepId) {
    steps.requireExists(stepId);
    return evidence.findByStepIdOrderByUploadedAtDescIdDesc(stepId).stream()
        .map(EvidenceDto::from)
        .toList();
  }

  /** Metadata and a stream for one file. The caller closes the stream. */
  public record Download(EvidenceDto meta, InputStream content) {}

  @Transactional(readOnly = true)
  public Download download(Long evidenceId) {
    Evidence row =
        evidence
            .findById(evidenceId)
            .orElseThrow(() -> new NotFoundException("Evidence", evidenceId));
    try {
      return new Download(EvidenceDto.from(row), storage.open(row.getStorageKey()));
    } catch (IOException e) {
      log.error("Evidence file {} is missing from storage", evidenceId, e);
      throw new NotFoundException("Evidence file", evidenceId);
    }
  }

  private EvidenceStorage.StoredFile store(Upload upload) {
    try (InputStream in = upload.content().open()) {
      return storage.store(in);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not store " + upload.originalName(), e);
    }
  }

  /** Database and disk can't share a transaction, so undo the disk writes on rollback. */
  private void removeFilesIfRolledBack(List<String> keys) {
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      return;
    }
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCompletion(int status) {
            if (status != STATUS_COMMITTED) {
              keys.forEach(
                  key -> {
                    try {
                      storage.delete(key);
                    } catch (IOException e) {
                      log.warn("Could not remove orphaned evidence file {}", key, e);
                    }
                  });
            }
          }
        });
  }
}
