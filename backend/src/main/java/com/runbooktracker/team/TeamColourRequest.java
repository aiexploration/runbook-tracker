package com.runbooktracker.team;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Body of {@code PUT /api/v1/teams/{id}/colour}. */
public record TeamColourRequest(@NotNull @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String colour) {}
