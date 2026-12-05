package com.runbooktracker.live;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.runbooktracker.runbook.Runbook;
import com.runbooktracker.runbook.RunbookRepository;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.persistence.StepRepository;
import com.runbooktracker.step.service.StepActionService;
import com.runbooktracker.step.service.StepChangedEvent;
import com.runbooktracker.team.Team;
import com.runbooktracker.team.TeamRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Proves that after-commit listeners (as {@link LiveUpdateBroadcaster} is) see committed changes
 * only, never ones that roll back.
 */
@SpringBootTest
@ActiveProfiles("test")
class StepChangedAfterCommitIntegrationTest {

  @Autowired private StepActionService actions;
  @Autowired private RunbookRepository runbooks;
  @Autowired private TeamRepository teams;
  @Autowired private StepRepository steps;
  @Autowired private TransactionTemplate tx;
  @Autowired private RecordingListener listener;

  private Long stepId;

  @BeforeEach
  void setUp() {
    listener.events.clear();
    Instant t0 = Instant.parse("2026-12-04T08:00:00Z");
    Runbook runbook =
        runbooks.save(new Runbook("Commit test", t0, t0.plus(Duration.ofDays(1)), t0));
    Team team =
        teams
            .findByNameIgnoreCase("Commit team")
            .orElseGet(() -> teams.save(new Team("Commit team", "#85B7EB", 9)));
    stepId =
        steps
            .save(
                new Step(
                    runbook,
                    null,
                    team,
                    "S-" + System.nanoTime(),
                    "t",
                    "o",
                    t0,
                    t0.plusSeconds(1800)))
            .getId();
  }

  @Test
  void committedChangeIsAnnouncedOnce() {
    actions.apply(stepId, StepAction.START, null, 0L, "tester");

    assertThat(listener.events).containsExactly(stepId);
  }

  @Test
  void rolledBackChangeIsNeverAnnounced() {
    assertThatThrownBy(
            () ->
                tx.executeWithoutResult(
                    status -> {
                      actions.apply(stepId, StepAction.START, null, 0L, "tester");
                      throw new IllegalStateException("roll back");
                    }))
        .isInstanceOf(IllegalStateException.class);

    assertThat(listener.events).isEmpty();
  }

  @TestConfiguration
  static class Config {
    @Bean
    RecordingListener recordingListener() {
      return new RecordingListener();
    }
  }

  static class RecordingListener {
    final List<Long> events = new CopyOnWriteArrayList<>();

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void on(StepChangedEvent event) {
      events.add(event.stepId());
    }
  }
}
