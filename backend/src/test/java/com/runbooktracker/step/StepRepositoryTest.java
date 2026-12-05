package com.runbooktracker.step;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.runbooktracker.runbook.Phase;
import com.runbooktracker.runbook.PhaseRepository;
import com.runbooktracker.runbook.Runbook;
import com.runbooktracker.runbook.RunbookRepository;
import com.runbooktracker.step.domain.RunbookStepDetail;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepStatus;
import com.runbooktracker.step.persistence.RunbookStepDetailRepository;
import com.runbooktracker.step.persistence.StepRepository;
import com.runbooktracker.team.Team;
import com.runbooktracker.team.TeamRepository;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class StepRepositoryTest {

  private static final Instant T0 = Instant.parse("2026-12-04T08:00:00Z");

  @Autowired private RunbookRepository runbooks;
  @Autowired private PhaseRepository phases;
  @Autowired private TeamRepository teams;
  @Autowired private StepRepository steps;
  @Autowired private RunbookStepDetailRepository details;
  @Autowired private JdbcTemplate jdbc;

  private Runbook runbook;
  private Phase phase;
  private Team team;

  @BeforeEach
  void setUp() {
    runbook = runbooks.save(new Runbook("Cutover", T0, T0.plus(Duration.ofDays(3)), T0));
    phase = phases.save(new Phase(runbook, "DB migration", 1));
    team = teams.save(new Team("DB", "#5dcaa5", 1));
  }

  @Test
  void savesStepWithDefaultsAndTeamColourUppercased() {
    Step saved = steps.saveAndFlush(step("S-001", 0, 60));

    assertThat(saved.getId()).isNotNull();
    assertThat(saved.getStatus()).isEqualTo(StepStatus.NOT_STARTED);
    assertThat(saved.isMandatory()).isTrue();
    assertThat(team.getColour()).isEqualTo("#5DCAA5");
  }

  @Test
  void findInWindowReturnsOnlyOverlappingStepsInOrder() {
    steps.save(step("S-003", 240, 300));
    steps.save(step("S-001", 0, 60));
    steps.save(step("S-002", 50, 120));
    steps.flush();

    List<Step> found =
        steps.findInWindow(runbook.getId(), T0.plusSeconds(55 * 60), T0.plusSeconds(200 * 60));

    assertThat(found).extracting(Step::getCode).containsExactly("S-001", "S-002");
  }

  @Test
  void windowBoundsAreHalfOpenAndTiesOrderByCode() {
    steps.save(step("S-END-AT-FROM", 0, 60));
    steps.save(step("S-START-AT-TO", 120, 180));
    steps.save(step("S-B", 60, 90));
    steps.save(step("S-A", 60, 90));
    Runbook other = runbooks.save(new Runbook("Other", T0, T0.plus(Duration.ofDays(1)), T0));
    steps.save(
        new Step(
            other,
            null,
            team,
            "S-OTHER",
            "Other",
            "X",
            T0.plusSeconds(3600),
            T0.plusSeconds(5400)));
    steps.flush();

    List<Step> found =
        steps.findInWindow(runbook.getId(), T0.plusSeconds(60 * 60), T0.plusSeconds(120 * 60));

    assertThat(found).extracting(Step::getCode).containsExactly("S-A", "S-B");
  }

  @Test
  void databaseRejectsStepEndingBeforeItStarts() {
    assertThatThrownBy(
            () ->
                jdbc.update(
                    "insert into step (runbook_id, team_id, code, title, owner, planned_start,"
                        + " planned_end, status) values (?, ?, 'S-BAD', 't', 'o', ?, ?,"
                        + " 'NOT_STARTED')",
                    runbook.getId(),
                    team.getId(),
                    Timestamp.from(T0.plusSeconds(60)),
                    Timestamp.from(T0)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void stepCodeIsUniqueWithinRunbook() {
    steps.saveAndFlush(step("S-001", 0, 60));

    assertThatThrownBy(() -> steps.saveAndFlush(step("S-001", 60, 120)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void dependenciesAreStored() {
    Step first = steps.save(step("S-001", 0, 60));
    Step second = step("S-002", 60, 120);
    second.addDependency(first);
    steps.saveAndFlush(second);

    Step loaded = steps.findWithDetailsById(second.getId()).orElseThrow();

    assertThat(loaded.getDependsOn()).extracting(Step::getCode).containsExactly("S-001");
  }

  @Test
  void stepDetailIsFoundByRunbookAndCode() {
    RunbookStepDetail detail = new RunbookStepDetail(runbook.getId(), "S-001", 1);
    detail.setDescription("Promote replica");
    details.saveAndFlush(detail);

    assertThat(details.findByRunbookIdAndStepCode(runbook.getId(), "S-001"))
        .get()
        .extracting(RunbookStepDetail::getDescription)
        .isEqualTo("Promote replica");
  }

  @Test
  void rejectsStepThatEndsBeforeItStarts() {
    assertThatThrownBy(() -> step("S-009", 60, 30)).isInstanceOf(IllegalArgumentException.class);
  }

  private Step step(String code, int startMinutes, int endMinutes) {
    return new Step(
        runbook,
        phase,
        team,
        code,
        "Title " + code,
        "R. Patel",
        T0.plusSeconds(startMinutes * 60L),
        T0.plusSeconds(endMinutes * 60L));
  }
}
