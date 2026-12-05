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

  public List<TeamDto> list() {
    return teams.findAllByOrderByDisplayOrderAscNameAsc().stream().map(TeamDto::from).toList();
  }
}
