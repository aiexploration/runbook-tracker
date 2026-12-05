package com.runbooktracker.evidence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileEvidenceStorageTest {

  @TempDir Path root;

  private LocalFileEvidenceStorage storage() {
    return new LocalFileEvidenceStorage(
        root, Clock.fixed(Instant.parse("2026-12-04T10:00:00Z"), ZoneOffset.UTC));
  }

  @Test
  void storesUnderDateFolderWithSizeAndSha256() throws Exception {
    EvidenceStorage.StoredFile stored =
        storage().store(new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)));

    assertThat(stored.key()).startsWith("2026/12/");
    assertThat(stored.sizeBytes()).isEqualTo(5);
    assertThat(stored.sha256())
        .isEqualTo("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824");
    assertThat(Files.readString(root.resolve(stored.key()))).isEqualTo("hello");
  }

  @Test
  void opensAndDeletesStoredFiles() throws Exception {
    LocalFileEvidenceStorage storage = storage();
    EvidenceStorage.StoredFile stored = storage.store(new ByteArrayInputStream(new byte[] {1, 2}));

    try (InputStream in = storage.open(stored.key())) {
      assertThat(in.readAllBytes()).containsExactly(1, 2);
    }
    storage.delete(stored.key());

    assertThat(root.resolve(stored.key())).doesNotExist();
  }

  @Test
  void failedCopyLeavesNoPartialFile() throws Exception {
    InputStream broken =
        new InputStream() {
          private int sent;

          @Override
          public int read() throws java.io.IOException {
            if (sent++ < 10) {
              return 1;
            }
            throw new java.io.IOException("connection reset");
          }
        };

    assertThatThrownBy(() -> storage().store(broken)).isInstanceOf(java.io.IOException.class);

    try (var files = Files.walk(root)) {
      assertThat(files.filter(Files::isRegularFile)).isEmpty();
    }
  }

  @Test
  void refusesKeysThatEscapeTheRoot() {
    assertThatThrownBy(() -> storage().open("../../etc/passwd"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
