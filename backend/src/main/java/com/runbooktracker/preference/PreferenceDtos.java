package com.runbooktracker.preference;

import com.runbooktracker.common.SupportedZone;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;

/** Request and response records for the preference APIs. */
public final class PreferenceDtos {

  private PreferenceDtos() {}

  /** Colours of one status. */
  public record StatusStyleDto(
      @NotNull StyledStatus status,
      @NotNull @Pattern(regexp = Colour.PATTERN) String fill,
      @NotNull @Pattern(regexp = Colour.PATTERN) String text) {}

  /** Body of {@code PUT /api/v1/status-styles/{skin}}: the statuses to change. */
  public record StatusStylesRequest(@NotEmpty List<@Valid StatusStyleDto> styles) {}

  /** A person's display settings. */
  public record PreferencesDto(
      @NotNull SupportedZone timezone,
      @Min(1) @Max(168) int windowHours,
      @NotNull Integer gridMinutes,
      @NotNull Skin skin) {}
}
