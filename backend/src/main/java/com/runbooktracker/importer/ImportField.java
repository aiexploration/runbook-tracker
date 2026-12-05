package com.runbooktracker.importer;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The columns the importer understands, each with the header spellings it accepts. Matching ignores
 * case, spaces, underscores and hyphens, so "Planned Start", "planned_start" and "PlannedStart" all
 * match.
 */
public enum ImportField {
  STEP_CODE(true, "step id", "step code", "step", "code", "id"),
  TITLE(true, "title", "task", "activity", "step name"),
  TEAM(true, "team", "group", "owner team"),
  OWNER(true, "owner", "assignee", "responsible"),
  PLANNED_START(true, "planned start", "start", "start time", "start date time"),
  PLANNED_END(true, "planned end", "end", "end time", "end date time"),
  BACKUP_OWNER(false, "backup owner", "backup", "secondary owner"),
  PHASE(false, "phase", "stage", "group name"),
  DEPENDS_ON(false, "depends on", "dependencies", "predecessors", "after"),
  DETAILS(false, "details", "description", "notes", "long description"),
  INSTRUCTIONS(false, "instructions", "how to", "procedure", "commands"),
  ROLLBACK(false, "rollback", "back out", "backout"),
  MANDATORY(false, "mandatory", "required"),
  EVIDENCE_REQUIRED(false, "evidence required", "evidence");

  private final boolean required;
  private final List<String> aliases;

  ImportField(boolean required, String... aliases) {
    this.required = required;
    this.aliases = Stream.of(aliases).map(ImportField::normalise).toList();
  }

  public boolean isRequired() {
    return required;
  }

  /** Finds the field a header refers to, if any. */
  public static Optional<ImportField> forHeader(String header) {
    String key = normalise(header);
    return Stream.of(values()).filter(f -> f.aliases.contains(key)).findFirst();
  }

  static String normalise(String text) {
    return text == null ? "" : text.toLowerCase(Locale.ROOT).replaceAll("[\\s_\\-]", "");
  }
}
