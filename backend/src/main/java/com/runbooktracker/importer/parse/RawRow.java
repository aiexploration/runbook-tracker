package com.runbooktracker.importer.parse;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One data row as read from the file.
 *
 * @param rowNumber the row number a person sees in the file or spreadsheet (header is row 1), kept
 *     even when blank rows before it are skipped
 * @param values header text as written → raw cell text
 */
public record RawRow(int rowNumber, Map<String, String> values) {

  public RawRow {
    values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
  }
}
