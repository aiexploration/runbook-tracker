package com.runbooktracker.importer;

import static org.assertj.core.api.Assertions.assertThat;

import com.runbooktracker.runbook.RunbookRepository;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.persistence.RunbookStepDetailRepository;
import com.runbooktracker.step.persistence.StepRepository;
import com.runbooktracker.team.TeamRepository;
import java.io.InputStream;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ImportServiceIntegrationTest {

  @Autowired private ImportService imports;
  @Autowired private RunbookRepository runbooks;
  @Autowired private StepRepository steps;
  @Autowired private TeamRepository teams;
  @Autowired private RunbookStepDetailRepository details;

  @Test
  void importsValidFileWithTeamsPhasesDependenciesAndText() throws Exception {
    ImportResult result = importFile("import/valid-runbook.csv", false);

    assertThat(result.valid()).isTrue();
    assertThat(result.stepCount()).isEqualTo(3);
    assertThat(result.warnings()).containsExactly("Column 'Colour' was ignored");
    assertThat(runbooks.findById(result.runbookId()))
        .get()
        .satisfies(
            r -> {
              assertThat(r.getWindowStart()).isEqualTo(Instant.parse("2026-12-04T08:00:00Z"));
              assertThat(r.getWindowEnd()).isEqualTo(Instant.parse("2026-12-04T09:30:00Z"));
            });

    List<Step> saved = steps.findByRunbookIdOrderByPlannedStartAscCodeAsc(result.runbookId());
    assertThat(saved).extracting(Step::getCode).containsExactly("S-001", "S-002", "S-003");
    assertThat(saved.get(2).getDependsOn())
        .extracting(Step::getCode)
        .containsOnly("S-001", "S-002");
    assertThat(saved.get(0).isEvidenceRequired()).isTrue();
    // "DB" and "db" are the same team.
    assertThat(teams.findByNameIgnoreCase("db")).isPresent();
    assertThat(teams.count()).isEqualTo(2);
    assertThat(details.findByRunbookIdAndStepCode(result.runbookId(), "S-001"))
        .get()
        .extracting(d -> d.getDescription())
        .isEqualTo("Read-only mode");
  }

  @Test
  void invalidFileSavesNothingAndListsEveryError() throws Exception {
    long before = runbooks.count();

    ImportResult result = importFile("import/invalid-runbook.csv", false);

    assertThat(result.valid()).isFalse();
    assertThat(runbooks.count()).isEqualTo(before);
    assertThat(result.errors())
        .contains(
            "Row 2: planned end is not after planned start",
            "Row 3: missing owner",
            "Row 3: planned end 'soon' is not a date and time I can read",
            "Row 3: step code S-001 already used on row 2",
            "Row 3: depends on S-404, which is not in the file",
            // A blank line sits before this row; its number must still match the file.
            "Row 5: planned end is not after planned start");
  }

  @Test
  void dryRunValidatesButSavesNothing() throws Exception {
    long before = runbooks.count();

    ImportResult result = importFile("import/valid-runbook.csv", true);

    assertThat(result.valid()).isTrue();
    assertThat(result.runbookId()).isNull();
    assertThat(runbooks.count()).isEqualTo(before);
  }

  private ImportResult importFile(String path, boolean dryRun) throws Exception {
    try (InputStream in = new ClassPathResource(path).getInputStream()) {
      return imports.importFile(path, in, "Test cutover", ZoneOffset.UTC, dryRun);
    }
  }
}
