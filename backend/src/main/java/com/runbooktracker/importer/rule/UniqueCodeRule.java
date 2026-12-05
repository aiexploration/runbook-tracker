package com.runbooktracker.importer.rule;

import com.runbooktracker.importer.ImportRow;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Step codes must be unique within the file. */
@Component
@Order(4)
public class UniqueCodeRule implements ImportRule {

  @Override
  public void check(List<ImportRow> rows, ValidationReport report) {
    Map<String, Integer> firstSeen = new HashMap<>();
    for (ImportRow row : rows) {
      if (row.code() == null) {
        continue;
      }
      Integer first = firstSeen.putIfAbsent(row.code(), row.rowNumber());
      if (first != null) {
        report.error(row.rowNumber(), "step code " + row.code() + " already used on row " + first);
      }
    }
  }
}
