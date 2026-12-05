package com.runbooktracker.step;

import com.runbooktracker.runbook.Phase;
import com.runbooktracker.runbook.Runbook;
import com.runbooktracker.step.domain.DisplayStatusResolver;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.service.StepDtoMapper;
import com.runbooktracker.team.Team;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

/** Builds unsaved domain objects for unit tests. */
public final class StepFixtures {

  public static final Instant T0 = Instant.parse("2026-12-04T08:00:00Z");

  private StepFixtures() {}

  public static Runbook runbook() {
    Runbook runbook = new Runbook("Cutover", T0, T0.plus(Duration.ofDays(3)), T0);
    setId(runbook, 1L);
    return runbook;
  }

  public static Team team() {
    Team team = new Team("DB", "#5DCAA5", 1);
    setId(team, 3L);
    return team;
  }

  /** A step planned from T0+startMinutes to T0+endMinutes, with the given id. */
  public static Step step(long id, String code, int startMinutes, int endMinutes) {
    Runbook runbook = runbook();
    Step step =
        new Step(
            runbook,
            new Phase(runbook, "DB migration", 1),
            team(),
            code,
            "Switch replica to primary",
            "R. Patel",
            T0.plusSeconds(startMinutes * 60L),
            T0.plusSeconds(endMinutes * 60L));
    setId(step, id);
    return step;
  }

  /** A DTO mapper whose clock is fixed at {@link #T0}. */
  public static StepDtoMapper mapper() {
    return new StepDtoMapper(new DisplayStatusResolver(Clock.fixed(T0, ZoneOffset.UTC)));
  }

  /** Sets a generated id on an entity, as the database would. Test use only. */
  public static void setId(Object entity, Long id) {
    try {
      Field field = entity.getClass().getDeclaredField("id");
      field.setAccessible(true);
      field.set(entity, id);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }
}
