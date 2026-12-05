package com.runbooktracker.importer.parse;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/**
 * Reads a runbook file into rows of header → raw text. One implementation per file format; register
 * a new one as a Spring bean and {@link ParserRegistry} picks it up.
 */
public interface RunbookFileParser {

  /** True if this parser handles files with this name (decided by extension). */
  boolean supports(String fileName);

  /**
   * Parses the file. The first row is the header. Blank rows are skipped.
   *
   * @return one map per data row, keyed by header text exactly as written, in file order
   */
  List<Map<String, String>> parse(InputStream in) throws IOException;
}
