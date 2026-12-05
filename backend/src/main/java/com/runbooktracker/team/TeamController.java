package com.runbooktracker.team;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

  @PutMapping("/{teamId}/colour")
  public TeamDto changeColour(
      @PathVariable Long teamId, @Valid @RequestBody TeamColourRequest request) {
    return service.changeColour(teamId, request.colour());
  }

  @PostMapping("/colours/reset")
  public List<TeamDto> resetColours() {
    return service.resetColours();
  }
}
