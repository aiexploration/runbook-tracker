package com.runbooktracker.live;

import com.runbooktracker.step.service.StepChangedEvent;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Pushes live updates to every browser watching a runbook, over Server-Sent Events.
 *
 * <ul>
 *   <li>a {@code connected} comment straight away, so the response starts at once.
 *   <li>{@code step-changed} — sent after a status change commits; clients refetch that step.
 *   <li>{@code tick} — sent every 30 s so clients re-derive overdue states and the connection stays
 *       open through proxies.
 * </ul>
 */
@Component
public class LiveUpdateBroadcaster {

  private static final Logger log = LoggerFactory.getLogger(LiveUpdateBroadcaster.class);

  private final Map<Long, Set<SseEmitter>> subscribers = new ConcurrentHashMap<>();
  private final Supplier<SseEmitter> emitterFactory;
  private final Clock clock;

  /** Production constructor: emitters never time out; the client reconnects if dropped. */
  @Autowired
  public LiveUpdateBroadcaster(Clock clock) {
    this(() -> new SseEmitter(0L), clock);
  }

  LiveUpdateBroadcaster(Supplier<SseEmitter> emitterFactory, Clock clock) {
    this.emitterFactory = emitterFactory;
    this.clock = clock;
  }

  /** Registers a new subscriber for a runbook and returns its emitter. */
  public SseEmitter subscribe(Long runbookId) {
    SseEmitter emitter = emitterFactory.get();
    Set<SseEmitter> set = subscribers.computeIfAbsent(runbookId, id -> new CopyOnWriteArraySet<>());
    set.add(emitter);
    Runnable remove =
        () -> {
          set.remove(emitter);
          subscribers.computeIfPresent(runbookId, (id, s) -> s.isEmpty() ? null : s);
        };
    emitter.onCompletion(remove);
    emitter.onTimeout(remove);
    emitter.onError(e -> remove.run());
    try {
      // Without a first event the response headers are not sent until the first tick (up to
      // 30 s), so browsers and proxies see a hanging request. A comment line is ignored by
      // EventSource but commits the 200 and the event-stream headers at once.
      emitter.send(SseEmitter.event().comment("connected"));
    } catch (IOException | IllegalStateException e) {
      remove.run();
      emitter.completeWithError(e);
    }
    return emitter;
  }

  /** Only after commit, so clients never refetch data that was rolled back. */
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void onStepChanged(StepChangedEvent event) {
    send(event.runbookId(), "step-changed", new StepChangedMessage(event.stepId()));
  }

  @Scheduled(fixedRateString = "${rbt.live.tick-ms:30000}")
  public void tick() {
    TickMessage message = new TickMessage(Instant.now(clock));
    subscribers.keySet().forEach(runbookId -> send(runbookId, "tick", message));
  }

  int subscriberCount(Long runbookId) {
    return subscribers.getOrDefault(runbookId, Set.of()).size();
  }

  private void send(Long runbookId, String name, Object data) {
    Set<SseEmitter> set = subscribers.getOrDefault(runbookId, Set.of());
    for (SseEmitter emitter : set) {
      try {
        emitter.send(SseEmitter.event().name(name).data(data));
      } catch (IOException | IllegalStateException e) {
        log.debug("Dropping live subscriber for runbook {}: {}", runbookId, e.getMessage());
        set.remove(emitter);
        emitter.completeWithError(e);
      }
    }
  }

  /** Payload of {@code step-changed}. */
  public record StepChangedMessage(Long stepId) {}

  /** Payload of {@code tick}. */
  public record TickMessage(Instant now) {}
}
