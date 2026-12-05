package com.runbooktracker.importer.rule;

import com.runbooktracker.importer.ImportRow;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Every row needs a code, title, team, owner and parseable planned start and end. */
@Component
@Order(1)
public class RequiredFieldsRule implements ImportRule {

  @Override
  public void check(List<ImportRow> rows, ValidationReport report) {
    if (rows.isEmpty()) {
      report.error("The file has no steps");
    }
    for (ImportRow row : rows) {
      require(row.code(), "step code", row, report);
      require(row.title(), "title", row, report);
      require(row.team(), "team", row, report);
      require(row.owner(), "owner", row, report);
      time(row.plannedStart(), row.rawPlannedStart(), "planned start", row, report);
      time(row.plannedEnd(), row.rawPlannedEnd(), "planned end", row, report);
    }
  }

  private static void require(String value, String name, ImportRow row, ValidationReport report) {
    if (value == null) {
      report.error(row.rowNumber(), "missing " + name);
    }
  }

  private static void time(
      Object parsed, String raw, String name, ImportRow row, ValidationReport report) {
    if (raw == null) {
      report.error(row.rowNumber(), "missing " + name);
    } else if (parsed == null) {
      report.error(row.rowNumber(), name + " '" + raw + "' is not a date and time I can read");
    }
  }
}
