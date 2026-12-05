package com.runbooktracker.importer.parse;

import com.runbooktracker.common.InvalidRequestException;
import java.util.List;
import org.springframework.stereotype.Component;

/** Chooses the parser for a file. New formats plug in as beans with no change here. */
@Component
public class ParserRegistry {

  private final List<RunbookFileParser> parsers;

  public ParserRegistry(List<RunbookFileParser> parsers) {
    this.parsers = List.copyOf(parsers);
  }

  /**
   * Returns the parser for this file name.
   *
   * @throws InvalidRequestException if no parser supports the file type
   */
  public RunbookFileParser forFile(String fileName) {
    if (fileName == null || fileName.isBlank()) {
      throw new InvalidRequestException("File name is required");
    }
    return parsers.stream()
        .filter(p -> p.supports(fileName))
        .findFirst()
        .orElseThrow(
            () -> new InvalidRequestException("Unsupported file type. Upload .csv, .xlsx or .xls"));
  }
}
