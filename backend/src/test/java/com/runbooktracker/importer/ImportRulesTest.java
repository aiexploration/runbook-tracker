package com.runbooktracker.importer;

import static org.assertj.core.api.Assertions.assertThat;

import com.runbooktracker.importer.rule.DependencyRule;
import com.runbooktracker.importer.rule.FieldLengthRule;
import com.runbooktracker.importer.rule.RequiredFieldsRule;
import com.runbooktracker.importer.rule.TimeOrderRule;
import com.runbooktracker.importer.rule.UniqueCodeRule;
import com.runbooktracker.importer.rule.ValidationReport;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ImportRulesTest {

  private static final Instant T0 = Instant.parse("2026-12-04T08:00:00Z");

  @Test
  void requiredFieldsReportsEachMissingValueWithRowNumber() {
    ImportRow row =
        new ImportRow(
            5, "S-001", null, "DB", null, null, null, T0, null, "08:00?", null, List.of(), null,
            null, null, true, false);
    ValidationReport report = new ValidationReport();

    new RequiredFieldsRule().check(List.of(row), report);

    assertThat(report.errors())
        .containsExactlyInAnyOrder(
            "Row 5: missing title", "Row 5: missing owner", "Row 5: missing planned end");
  }

  @Test
  void emptyFileIsAnError() {
    ValidationReport report = new ValidationReport();

    new RequiredFieldsRule().check(List.of(), report);

    assertThat(report.isValid()).isFalse();
  }

  @Test
  void overLongValuesAreReportedAgainstTheirRow() {
    ImportRow row =
        new ImportRow(
            9,
            "S-" + "1".repeat(40),
            "t".repeat(301),
            "DB",
            "R. Patel",
            null,
            null,
            T0,
            T0.plusSeconds(60),
            "x",
            "x",
            List.of(),
            null,
            "i".repeat(8001),
            null,
            true,
            false);
    ValidationReport report = new ValidationReport();

    new FieldLengthRule().check(List.of(row), report);

    assertThat(report.errors())
        .containsExactly(
            "Row 9: step code is longer than 40 characters",
            "Row 9: title is longer than 300 characters",
            "Row 9: instructions is longer than 8000 characters");
  }

  @Test
  void valuesAtTheLimitAreAccepted() {
    ImportRow row =
        new ImportRow(
            2,
            "c".repeat(40),
            "t".repeat(300),
            "d".repeat(80),
            "o".repeat(120),
            null,
            null,
            T0,
            T0.plusSeconds(60),
            "x",
            "x",
            List.of(),
            "d".repeat(4000),
            null,
            null,
            true,
            false);
    ValidationReport report = new ValidationReport();

    new FieldLengthRule().check(List.of(row), report);

    assertThat(report.isValid()).isTrue();
  }

  @Test
  void endBeforeStartIsAnError() {
    ValidationReport report = new ValidationReport();

    new TimeOrderRule().check(List.of(row(2, "S-001", 60, 30)), report);

    assertThat(report.errors()).containsExactly("Row 2: planned end is not after planned start");
  }

  @Test
  void duplicateCodeNamesFirstRow() {
    ValidationReport report = new ValidationReport();

    new UniqueCodeRule().check(List.of(row(2, "S-001", 0, 30), row(7, "S-001", 30, 60)), report);

    assertThat(report.errors()).containsExactly("Row 7: step code S-001 already used on row 2");
  }

  @Test
  void unknownDependencyIsAnError() {
    ValidationReport report = new ValidationReport();

    new DependencyRule().check(List.of(row(2, "S-002", 0, 30, "S-404")), report);

    assertThat(report.errors())
        .containsExactly("Row 2: depends on S-404, which is not in the file");
  }

  @Test
  void cycleIsAnError() {
    ValidationReport report = new ValidationReport();

    new DependencyRule()
        .check(
            List.of(
                row(2, "S-001", 0, 30, "S-003"),
                row(3, "S-002", 30, 60, "S-001"),
                row(4, "S-003", 60, 90, "S-002")),
            report);

    assertThat(report.errors()).singleElement().asString().startsWith("Dependencies form a loop");
  }

  @Test
  void overlappingDependencyIsOnlyAWarning() {
    ValidationReport report = new ValidationReport();

    new DependencyRule()
        .check(List.of(row(2, "S-001", 0, 60), row(3, "S-002", 30, 90, "S-001")), report);

    assertThat(report.isValid()).isTrue();
    assertThat(report.warnings()).containsExactly("Row 3: S-002 starts before S-001 ends");
  }

  private static ImportRow row(int n, String code, int start, int end, String... deps) {
    return new ImportRow(
        n,
        code,
        "Title",
        "DB",
        "R. Patel",
        null,
        null,
        T0.plusSeconds(start * 60L),
        T0.plusSeconds(end * 60L),
        "x",
        "x",
        List.of(deps),
        null,
        null,
        null,
        true,
        false);
  }
}
