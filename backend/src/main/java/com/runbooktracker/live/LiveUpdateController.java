package com.runbooktracker.live;

import com.runbooktracker.runbook.RunbookService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Server-Sent Events stream of changes to one runbook.
 *
 * <p>Browsers' {@code EventSource} asks only for {@code text/event-stream}, so a JSON error body
 * could not be written. An unknown runbook therefore returns 404 with no body; EventSource treats
 * any non-200 as fatal and stops reconnecting, which is what we want.
 */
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
  public ResponseEntity<SseEmitter> stream(@PathVariable Long runbookId) {
    if (!runbooks.exists(runbookId)) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(broadcaster.subscribe(runbookId));
  }
}
