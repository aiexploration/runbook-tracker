package com.runbooktracker.evidence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.step.service.StepAuditService;
import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EvidenceServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

  private final EvidenceRepository repository = mock(EvidenceRepository.class);
  private final EvidenceStorage storage = mock(EvidenceStorage.class);
  private final StepAuditService steps = mock(StepAuditService.class);
  private final EvidenceService service =
      new EvidenceService(
          repository, storage, new EvidencePolicy(), steps, Clock.fixed(NOW, ZoneOffset.UTC));

  @BeforeEach
  void setUp() throws Exception {
    when(storage.store(any())).thenReturn(new EvidenceStorage.StoredFile("2026/12/k", 3, "abc"));
    when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
  }

  @Test
  void storesEachFileAndAuditsIt() {
    List<EvidenceDto> saved =
        service.upload(7L, List.of(upload("lag.png"), upload("failover.log")), "r.patel");

    assertThat(saved).extracting(EvidenceDto::fileName).containsExactly("lag.png", "failover.log");
    assertThat(saved.get(0).contentType()).isEqualTo("image/png");
    assertThat(saved.get(0).uploadedAt()).isEqualTo(NOW);
    verify(steps).evidenceAdded(7L, "r.patel", "lag.png");
    verify(steps).evidenceAdded(7L, "r.patel", "failover.log");
  }

  @Test
  void checksEveryFileBeforeStoringAny() throws Exception {
    assertThatThrownBy(
            () -> service.upload(7L, List.of(upload("lag.png"), upload("evil.sh")), "r.patel"))
        .isInstanceOf(InvalidRequestException.class);
    verify(storage, never()).store(any());
  }

  @Test
  void rejectsNoFilesAndTooManyFiles() {
    assertThatThrownBy(() -> service.upload(7L, List.of(), "r.patel"))
        .isInstanceOf(InvalidRequestException.class);
    assertThatThrownBy(
            () -> service.upload(7L, Collections.nCopies(11, upload("a.txt")), "r.patel"))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void unknownStepIsNotFound() {
    doThrow(new NotFoundException("Step", 9L)).when(steps).requireExists(9L);

    assertThatThrownBy(() -> service.upload(9L, List.of(upload("a.txt")), "r.patel"))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  void unknownEvidenceIsNotFound() {
    when(repository.findById(5L)).thenReturn(java.util.Optional.empty());

    assertThatThrownBy(() -> service.download(5L)).isInstanceOf(NotFoundException.class);
  }

  private static EvidenceService.Upload upload(String name) {
    return new EvidenceService.Upload(name, () -> new ByteArrayInputStream(new byte[] {1, 2, 3}));
  }
}
