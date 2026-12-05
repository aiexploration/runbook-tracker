package com.runbooktracker.live;

import com.runbooktracker.runbook.RunbookService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Server-Sent Events stream of changes to one runbook. */
@RestController
public class LiveUpdateController {

  private final LiveUpdateBroadcaster broadcaster;
  private final RunbookService runbooks;

  public LiveUpdateController(LiveUpdateBroadcaster broadcaster, RunbookService runbooks) {
    this.broadcaster = broadcaster;
    this.runbooks = runbooks;
  }

  @GetMapping(
      value = "/api/v1/runbooks/{runbookId}/stream",
      produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream(@PathVariable Long runbookId) {
    runbooks.requireExists(runbookId);
    return broadcaster.subscribe(runbookId);
  }
}
