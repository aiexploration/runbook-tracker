package com.runbooktracker.team;

import com.runbooktracker.common.NotFoundException;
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

  /** Changes a team's colour. */
  @Transactional
  public TeamDto changeColour(Long teamId, String colour) {
    Team team = teams.findById(teamId).orElseThrow(() -> new NotFoundException("Team", teamId));
    team.changeColour(colour);
    return TeamDto.from(team);
  }

  /** Puts every team back to its default colour (by display order). */
  @Transactional
  public List<TeamDto> resetColours() {
    List<Team> all = teams.findAllByOrderByDisplayOrderAscNameAsc();
    all.forEach(t -> t.changeColour(TeamColourPalette.colourFor(t.getDisplayOrder())));
    return all.stream().map(TeamDto::from).toList();
  }

  public List<TeamDto> list() {
    return teams.findAllByOrderByDisplayOrderAscNameAsc().stream().map(TeamDto::from).toList();
  }
}
