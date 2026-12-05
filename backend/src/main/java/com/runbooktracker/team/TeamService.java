package com.runbooktracker.team;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Use cases for teams. */
@Service
@Transactional(readOnly = true)
public class TeamService {

  private final TeamRepository teams;

  public TeamService(TeamRepository teams) {
    this.teams = teams;
  }

  /**
   * Returns the team with this name (case-insensitive), creating it with the next default colour if
   * it does not exist yet.
   */
  @Transactional
  public Team findOrCreate(String name) {
    return teams
        .findByNameIgnoreCase(name.strip())
        .orElseGet(
            () -> {
              int order = (int) teams.count();
              return teams.save(new Team(name.strip(), TeamColourPalette.colourFor(order), order));
            });
  }

  public List<TeamDto> list() {
    return teams.findAllByOrderByDisplayOrderAscNameAsc().stream().map(TeamDto::from).toList();
  }
}
