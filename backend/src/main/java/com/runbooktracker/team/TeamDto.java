package com.runbooktracker.team;

/** API view of a team. */
public record TeamDto(Long id, String name, String colour, int displayOrder, String oncallContact) {

  static TeamDto from(Team team) {
    return new TeamDto(
        team.getId(),
        team.getName(),
        team.getColour(),
        team.getDisplayOrder(),
        team.getOncallContact());
  }
}
