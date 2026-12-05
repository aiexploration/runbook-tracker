package com.runbooktracker.importer.parse;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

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
   * @return one entry per non-blank data row, in file order, with its real row number
   */
  List<RawRow> parse(InputStream in) throws IOException;
}
