package com.runbooktracker.importer.rule;

import com.runbooktracker.importer.ImportRow;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Planned end must be after planned start. */
@Component
@Order(3)
public class TimeOrderRule implements ImportRule {

  @Override
  public void check(List<ImportRow> rows, ValidationReport report) {
    for (ImportRow row : rows) {
      if (row.plannedStart() != null
          && row.plannedEnd() != null
          && !row.plannedEnd().isAfter(row.plannedStart())) {
        report.error(row.rowNumber(), "planned end is not after planned start");
      }
    }
  }
}
