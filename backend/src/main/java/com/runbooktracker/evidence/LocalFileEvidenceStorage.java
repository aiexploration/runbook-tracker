package com.runbooktracker.evidence;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Stores evidence on local disk under {@code rbt.evidence.root}, in folders by upload date, with
 * random file names. Computes the SHA-256 while copying so large files are read once.
 */
@Component
public class LocalFileEvidenceStorage implements EvidenceStorage {

  private final Path root;
  private final Clock clock;

  public LocalFileEvidenceStorage(
      @Value("${rbt.evidence.root:./evidence-store}") Path root, Clock clock) {
    this.root = root.toAbsolutePath().normalize();
    this.clock = clock;
  }

  @Override
  public StoredFile store(InputStream content) throws IOException {
    LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
    String key = "%d/%02d/%s".formatted(today.getYear(), today.getMonthValue(), UUID.randomUUID());
    Path target = resolve(key);
    Files.createDirectories(target.getParent());
    MessageDigest digest = sha256();
    long size;
    try (DigestInputStream in = new DigestInputStream(content, digest);
        OutputStream out = Files.newOutputStream(target)) {
      size = in.transferTo(out);
    } catch (IOException | RuntimeException e) {
      Files.deleteIfExists(target);
      throw e;
    }
    return new StoredFile(key, size, HexFormat.of().formatHex(digest.digest()));
  }

  @Override
  public InputStream open(String key) throws IOException {
    return Files.newInputStream(resolve(key));
  }

  @Override
  public void delete(String key) throws IOException {
    Files.deleteIfExists(resolve(key));
  }

  /** Resolves a key inside the root, refusing anything that would escape it. */
  private Path resolve(String key) {
    Path path = root.resolve(key).normalize();
    if (!path.startsWith(root)) {
      throw new IllegalArgumentException("Storage key escapes the evidence root");
    }
    return path;
  }

  private static MessageDigest sha256() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 not available", e);
    }
  }
}
