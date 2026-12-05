package com.runbooktracker.team;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** HTTP API for teams. */
@RestController
@RequestMapping("/api/v1/teams")
public class TeamController {

  private final TeamService service;

  public TeamController(TeamService service) {
    this.service = service;
  }

  @GetMapping
  public List<TeamDto> list() {
    return service.list();
  }
}
