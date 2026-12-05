package com.runbooktracker.runbook;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** HTTP API for runbooks. */
@RestController
@RequestMapping("/api/v1/runbooks")
public class RunbookController {

  private final RunbookService service;

  public RunbookController(RunbookService service) {
    this.service = service;
  }

  @GetMapping
  public List<RunbookDto> list() {
    return service.list();
  }

  @GetMapping("/{id}")
  public RunbookDto get(@PathVariable Long id) {
    return service.get(id);
  }
}
