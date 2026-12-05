package com.runbooktracker.evidence;

import java.io.IOException;
import java.io.InputStream;

/**
 * Where evidence bytes are kept. The local-disk implementation suits a single host; an S3 or MinIO
 * implementation can replace it as another bean without touching the service.
 */
public interface EvidenceStorage {

  /** Result of storing a file. */
  record StoredFile(String key, long sizeBytes, String sha256) {}

  /** Stores the stream under a new key chosen by the storage (never derived from the file name). */
  StoredFile store(InputStream content) throws IOException;

  /** Opens a stored file for reading. The caller closes the stream. */
  InputStream open(String key) throws IOException;

  /** Removes a stored file if it exists. Used to clean up after a failed upload. */
  void delete(String key) throws IOException;
}
