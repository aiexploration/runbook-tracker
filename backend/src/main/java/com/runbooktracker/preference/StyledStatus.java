package com.runbooktracker.preference;

import java.util.Map;

/**
 * Display statuses with their own colours (upcoming and blocked use the team colour), and their
 * default colours per skin. These defaults match {@code V2__seed_status_styles.sql}.
 */
public enum StyledStatus {
  STARTED("#FFD8A8", "#C2410C", "#5C3A16", "#FDBA74"),
  COMPLETED("#DCEFD8", "#5F875B", "#2F4A2C", "#A9D3A6"),
  COMPLETED_LATE("#F4CFCF", "#9A4B4B", "#4F2A2A", "#F09595"),
  OVERDUE("#E24B4A", "#FFFFFF", "#C0392B", "#FFFFFF"),
  POSTPONED("#E24B4A", "#FFFFFF", "#C0392B", "#FFFFFF"),
  FAILED("#8E1F1F", "#FFFFFF", "#6E1414", "#FFFFFF"),
  SKIPPED("#EEEEEE", "#6B6B6B", "#2C2D30", "#A3A19B");

  /** A fill and text colour pair. */
  public record Colours(String fill, String text) {}

  private final Map<Skin, Colours> defaults;

  StyledStatus(String lightFill, String lightText, String darkFill, String darkText) {
    this.defaults =
        Map.of(
            Skin.LIGHT,
            new Colours(lightFill, lightText),
            Skin.DARK,
            new Colours(darkFill, darkText));
  }

  public Colours defaultFor(Skin skin) {
    return defaults.get(skin);
  }
}
