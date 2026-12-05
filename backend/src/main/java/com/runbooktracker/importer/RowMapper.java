package com.runbooktracker.importer;

import com.runbooktracker.importer.parse.RawRow;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Turns raw header → text rows into typed {@link ImportRow}s.
 *
 * <p>Times are accepted as ISO-8601 with an offset ({@code 2026-12-04T09:30:00Z}), or as local
 * date-times in the zone chosen at upload ({@code 2026-12-04 09:30}, {@code 2026-12-04T09:30},
 * {@code 04/12/2026 09:30}).
 */
public final class RowMapper {

  private static final List<DateTimeFormatter> LOCAL_FORMATS =
      List.of(
          DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm[:ss]"),
          DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm[:ss]"),
          DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm[:ss]"));

  private static final Set<String> TRUE_WORDS = Set.of("y", "yes", "true", "1", "x");

  private final ZoneId zone;

  public RowMapper(ZoneId zone) {
    this.zone = zone;
  }

  /** Maps every row, keeping the row number from the file. */
  public List<ImportRow> map(List<RawRow> rawRows) {
    List<ImportRow> rows = new ArrayList<>();
    for (RawRow raw : rawRows) {
      rows.add(map(raw.rowNumber(), byField(raw.values())));
    }
    return rows;
  }

  /** Headers in the file that no field recognises, for a warning. */
  public static List<String> unknownHeaders(List<RawRow> rawRows) {
    if (rawRows.isEmpty()) {
      return List.of();
    }
    return rawRows.get(0).values().keySet().stream()
        .filter(h -> ImportField.forHeader(h).isEmpty())
        .toList();
  }

  private ImportRow map(int rowNumber, Map<ImportField, String> v) {
    String start = v.get(ImportField.PLANNED_START);
    String end = v.get(ImportField.PLANNED_END);
    return new ImportRow(
        rowNumber,
        v.get(ImportField.STEP_CODE),
        v.get(ImportField.TITLE),
        v.get(ImportField.TEAM),
        v.get(ImportField.OWNER),
        v.get(ImportField.BACKUP_OWNER),
        v.get(ImportField.PHASE),
        parseTime(start),
        parseTime(end),
        start,
        end,
        splitCodes(v.get(ImportField.DEPENDS_ON)),
        v.get(ImportField.DETAILS),
        v.get(ImportField.INSTRUCTIONS),
        v.get(ImportField.ROLLBACK),
        flag(v.get(ImportField.MANDATORY), true),
        flag(v.get(ImportField.EVIDENCE_REQUIRED), false));
  }

  private static Map<ImportField, String> byField(Map<String, String> raw) {
    Map<ImportField, String> values = new EnumMap<>(ImportField.class);
    raw.forEach(
        (header, value) ->
            ImportField.forHeader(header)
                .ifPresent(f -> values.putIfAbsent(f, blankToNull(value))));
    return values;
  }

  Instant parseTime(String text) {
    if (text == null) {
      return null;
    }
    try {
      return OffsetDateTime.parse(text).toInstant();
    } catch (DateTimeParseException ignored) {
      // Not ISO with offset; try local formats in the upload's zone.
    }
    for (DateTimeFormatter format : LOCAL_FORMATS) {
      try {
        return LocalDateTime.parse(text, format).atZone(zone).toInstant();
      } catch (DateTimeParseException ignored) {
        // Try the next format.
      }
    }
    return null;
  }

  private static List<String> splitCodes(String text) {
    if (text == null) {
      return List.of();
    }
    return Arrays.stream(text.split("[,;\\s]+")).filter(s -> !s.isBlank()).toList();
  }

  private static boolean flag(String text, boolean defaultValue) {
    return text == null ? defaultValue : TRUE_WORDS.contains(text.toLowerCase(Locale.ROOT));
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
