package com.runbooktracker.importer.rule;

import com.runbooktracker.importer.ImportRow;
import java.util.List;
import java.util.function.Function;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Every text value must fit its database column, so an over-long value is reported against its row
 * instead of failing the whole insert. Limits match {@code V1__baseline_schema.sql}.
 */
@Component
@Order(2)
public class FieldLengthRule implements ImportRule {

  /** Column limits from the schema. */
  public static final int CODE = 40;

  public static final int TITLE = 300;
  public static final int PERSON = 120;
  public static final int TEAM = 80;
  public static final int PHASE = 200;
  public static final int DETAILS = 4000;
  public static final int INSTRUCTIONS = 8000;
  public static final int ROLLBACK = 4000;

  private record Limit(String name, int max, Function<ImportRow, String> value) {}

  private static final List<Limit> LIMITS =
      List.of(
          new Limit("step code", CODE, ImportRow::code),
          new Limit("title", TITLE, ImportRow::title),
          new Limit("team", TEAM, ImportRow::team),
          new Limit("owner", PERSON, ImportRow::owner),
          new Limit("backup owner", PERSON, ImportRow::backupOwner),
          new Limit("phase", PHASE, ImportRow::phase),
          new Limit("details", DETAILS, ImportRow::details),
          new Limit("instructions", INSTRUCTIONS, ImportRow::instructions),
          new Limit("rollback", ROLLBACK, ImportRow::rollback));

  @Override
  public void check(List<ImportRow> rows, ValidationReport report) {
    for (ImportRow row : rows) {
      for (Limit limit : LIMITS) {
        String value = limit.value().apply(row);
        if (value != null && value.length() > limit.max()) {
          report.error(
              row.rowNumber(), limit.name() + " is longer than " + limit.max() + " characters");
        }
      }
    }
  }
}
