package com.runbooktracker.importer.parse;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.io.input.BOMInputStream;
import org.springframework.stereotype.Component;

/** Parses comma-separated runbook files (UTF-8, optional byte-order mark, quoted fields). */
@Component
public class CsvRunbookParser implements RunbookFileParser {

  private static final CSVFormat FORMAT =
      CSVFormat.DEFAULT
          .builder()
          .setHeader()
          .setSkipHeaderRecord(true)
          .setIgnoreEmptyLines(true)
          .setTrim(true)
          .build();

  @Override
  public boolean supports(String fileName) {
    return fileName.toLowerCase(Locale.ROOT).endsWith(".csv");
  }

  @Override
  public List<Map<String, String>> parse(InputStream in) throws IOException {
    try (Reader reader =
            new InputStreamReader(
                BOMInputStream.builder().setInputStream(in).get(), StandardCharsets.UTF_8);
        CSVParser parser = FORMAT.parse(reader)) {
      List<String> headers = parser.getHeaderNames();
      List<Map<String, String>> rows = new ArrayList<>();
      for (CSVRecord record : parser) {
        Map<String, String> row = new LinkedHashMap<>();
        for (String header : headers) {
          row.put(header, record.isSet(header) ? record.get(header) : "");
        }
        if (row.values().stream().anyMatch(v -> !v.isBlank())) {
          rows.add(row);
        }
      }
      return rows;
    }
  }
}
