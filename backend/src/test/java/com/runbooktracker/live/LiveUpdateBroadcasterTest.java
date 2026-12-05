package com.runbooktracker.live;

import static org.assertj.core.api.Assertions.assertThat;

import com.runbooktracker.step.service.StepChangedEvent;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class LiveUpdateBroadcasterTest {

  private final Clock clock = Clock.fixed(Instant.parse("2026-12-04T10:00:00Z"), ZoneOffset.UTC);

  @Test
  void stepChangeReachesOnlyThatRunbooksSubscribers() {
    List<RecordingEmitter> made = new ArrayList<>();
    LiveUpdateBroadcaster broadcaster = new LiveUpdateBroadcaster(() -> record(made), clock);
    broadcaster.subscribe(1L);
    broadcaster.subscribe(2L);

    broadcaster.onStepChanged(new StepChangedEvent(1L, 47L));

    // One "connected" comment each on subscribe, then the change only for runbook 1.
    assertThat(made.get(0).sends).isEqualTo(2);
    assertThat(made.get(1).sends).isEqualTo(1);
  }

  @Test
  void tickReachesEverySubscriber() {
    List<RecordingEmitter> made = new ArrayList<>();
    LiveUpdateBroadcaster broadcaster = new LiveUpdateBroadcaster(() -> record(made), clock);
    broadcaster.subscribe(1L);
    broadcaster.subscribe(2L);

    broadcaster.tick();

    assertThat(made).allSatisfy(e -> assertThat(e.sends).isEqualTo(2));
  }

  @Test
  void subscribingSendsAConnectedCommentStraightAway() {
    List<RecordingEmitter> made = new ArrayList<>();
    LiveUpdateBroadcaster broadcaster = new LiveUpdateBroadcaster(() -> record(made), clock);

    broadcaster.subscribe(1L);

    assertThat(made.get(0).sends).isEqualTo(1);
  }

  @Test
  void brokenSubscriberIsDropped() {
    LiveUpdateBroadcaster broadcaster =
        new LiveUpdateBroadcaster(() -> new RecordingEmitter(true), clock);
    broadcaster.subscribe(1L);

    broadcaster.tick();

    assertThat(broadcaster.subscriberCount(1L)).isZero();
  }

  private static RecordingEmitter record(List<RecordingEmitter> made) {
    RecordingEmitter emitter = new RecordingEmitter(false);
    made.add(emitter);
    return emitter;
  }

  /** Counts sends instead of writing to a response; can simulate a closed connection. */
  private static final class RecordingEmitter extends SseEmitter {
    private final boolean broken;
    private int sends;

    RecordingEmitter(boolean broken) {
      this.broken = broken;
    }

    @Override
    public void send(SseEventBuilder event) throws IOException {
      if (broken) {
        throw new IOException("connection closed");
      }
      sends++;
    }
  }
}
