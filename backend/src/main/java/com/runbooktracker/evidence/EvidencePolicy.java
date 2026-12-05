package com.runbooktracker.evidence;

import com.runbooktracker.common.InvalidRequestException;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * What may be uploaded as evidence: screenshots, logs, documents and exports. The content type is
 * decided by the extension, not by what the browser claims, so a file is always served as what its
 * name says.
 */
@Component
public class EvidencePolicy {

  private static final Map<String, String> TYPES =
      Map.ofEntries(
          Map.entry("png", "image/png"),
          Map.entry("jpg", "image/jpeg"),
          Map.entry("jpeg", "image/jpeg"),
          Map.entry("gif", "image/gif"),
          Map.entry("pdf", "application/pdf"),
          Map.entry("txt", "text/plain"),
          Map.entry("log", "text/plain"),
          Map.entry("csv", "text/csv"),
          Map.entry("json", "application/json"),
          Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
          Map.entry(
              "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));

  /** Maximum length of a stored file name. */
  static final int MAX_NAME = 200;

  /**
   * Returns a safe display name: no path, no control characters, at most {@value #MAX_NAME}
   * characters.
   *
   * @throws InvalidRequestException if the name is empty after cleaning
   */
  public String cleanName(String original) {
    String name = original == null ? "" : original.replace('\\', '/');
    name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"]", "").strip();
    if (name.isEmpty()) {
      throw new InvalidRequestException("Each file needs a name");
    }
    return name.length() <= MAX_NAME ? name : name.substring(name.length() - MAX_NAME);
  }

  /**
   * Returns the content type for a file name.
   *
   * @throws InvalidRequestException if the extension is not allowed
   */
  public String contentTypeFor(String fileName) {
    int dot = fileName.lastIndexOf('.');
    String ext = dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    String type = TYPES.get(ext);
    if (type == null) {
      throw new InvalidRequestException(
          "'"
              + fileName
              + "' is not an allowed evidence type. Use images, PDF, text, logs, CSV,"
              + " JSON, Excel or Word.");
    }
    return type;
  }
}
