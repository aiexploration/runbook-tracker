package com.runbooktracker.importer;

import static org.assertj.core.api.Assertions.assertThat;

import com.runbooktracker.importer.parse.RawRow;
import java.time.Instant;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RowMapperTest {

  private final RowMapper ist = new RowMapper(ZoneId.of("Asia/Kolkata"));

  @ParameterizedTest
  @CsvSource({
    "2026-12-04T09:30:00Z,     2026-12-04T09:30:00Z",
    "2026-12-04T15:00:00+05:30, 2026-12-04T09:30:00Z",
    "2026-12-04 15:00,          2026-12-04T09:30:00Z",
    "2026-12-04T15:00,          2026-12-04T09:30:00Z",
    "04/12/2026 15:00,          2026-12-04T09:30:00Z"
  })
  void parsesSupportedTimeFormatsInUploadZone(String text, String expected) {
    assertThat(ist.parseTime(text)).isEqualTo(Instant.parse(expected));
  }

  @Test
  void unreadableTimeIsNull() {
    assertThat(ist.parseTime("tomorrow-ish")).isNull();
  }

  @Test
  void mapsHeadersCaseAndSpacingInsensitively() {
    Map<String, String> raw = new LinkedHashMap<>();
    raw.put("STEP_ID", "S-001");
    raw.put("title", "Stop writes");
    raw.put("Team", "DB");
    raw.put("owner", "R. Patel");
    raw.put("planned-start", "2026-12-04 08:00");
    raw.put("PlannedEnd", "2026-12-04 08:30");
    raw.put("Depends on", "S-000; S-0001");
    raw.put("Evidence required", "yes");

    ImportRow row = ist.map(List.of(new RawRow(7, raw))).get(0);

    assertThat(row.rowNumber()).isEqualTo(7);
    assertThat(row.code()).isEqualTo("S-001");
    assertThat(row.dependsOn()).containsExactly("S-000", "S-0001");
    assertThat(row.evidenceRequired()).isTrue();
    assertThat(row.mandatory()).isTrue();
  }

  @Test
  void descriptionColumnIsDetailsNotTitle() {
    Map<String, String> raw = new LinkedHashMap<>();
    raw.put("Title", "Stop writes");
    raw.put("Description", "Put the app in read-only mode");

    ImportRow row = ist.map(List.of(new RawRow(2, raw))).get(0);

    assertThat(row.title()).isEqualTo("Stop writes");
    assertThat(row.details()).isEqualTo("Put the app in read-only mode");
  }

  @Test
  void reportsUnknownHeaders() {
    Map<String, String> raw = new LinkedHashMap<>();
    raw.put("Step ID", "S-001");
    raw.put("Colour", "red");

    assertThat(RowMapper.unknownHeaders(List.of(new RawRow(2, raw)))).containsExactly("Colour");
  }
}
