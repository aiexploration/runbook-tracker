package com.runbooktracker.importer;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.importer.parse.ParserRegistry;
import com.runbooktracker.importer.parse.RawRow;
import com.runbooktracker.importer.parse.RunbookFileParser;
import com.runbooktracker.importer.rule.ImportRule;
import com.runbooktracker.importer.rule.ValidationReport;
import com.runbooktracker.runbook.Phase;
import com.runbooktracker.runbook.Runbook;
import com.runbooktracker.runbook.RunbookService;
import com.runbooktracker.step.service.NewStep;
import com.runbooktracker.step.service.StepCatalogService;
import com.runbooktracker.team.Team;
import com.runbooktracker.team.TeamService;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Imports a runbook file: parse → map columns → validate with every {@link ImportRule} → save. All
 * or nothing: a file with any error saves nothing.
 */
@Service
public class ImportService {

  private static final Logger log = LoggerFactory.getLogger(ImportService.class);

  private final ParserRegistry parsers;
  private final List<ImportRule> rules;
  private final RunbookService runbooks;
  private final TeamService teams;
  private final StepCatalogService catalog;
  private final ImportBatchRepository batches;
  private final Clock clock;

  public ImportService(
      ParserRegistry parsers,
      List<ImportRule> rules,
      RunbookService runbooks,
      TeamService teams,
      StepCatalogService catalog,
      ImportBatchRepository batches,
      Clock clock) {
    this.parsers = parsers;
    this.rules = List.copyOf(rules);
    this.runbooks = runbooks;
    this.teams = teams;
    this.catalog = catalog;
    this.batches = batches;
    this.clock = clock;
  }

  /**
   * Imports a file as a new runbook.
   *
   * @param zone zone for times written without an offset
   * @param dryRun validate and report only; save nothing
   */
  @Transactional
  public ImportResult importFile(
      String fileName, InputStream content, String runbookName, ZoneId zone, boolean dryRun) {
    List<RawRow> raw = parse(fileName, content);
    List<ImportRow> rows = new RowMapper(zone).map(raw);

    ValidationReport report = new ValidationReport();
    RowMapper.unknownHeaders(raw).forEach(h -> report.warning("Column '" + h + "' was ignored"));
    rules.forEach(rule -> rule.check(rows, report));

    int teamCount =
        (int) rows.stream().map(ImportRow::team).filter(Objects::nonNull).distinct().count();
    int phaseCount =
        (int) rows.stream().map(ImportRow::phase).filter(Objects::nonNull).distinct().count();
    if (!report.isValid() || dryRun) {
      return new ImportResult(
          null,
          report.isValid(),
          rows.size(),
          teamCount,
          phaseCount,
          report.errors(),
          report.warnings());
    }

    Runbook runbook = save(runbookName, rows);
    batches.save(new ImportBatch(runbook.getId(), fileName, rows.size(), Instant.now(clock)));
    log.info("Imported {} steps from {} as runbook {}", rows.size(), fileName, runbook.getId());
    return new ImportResult(
        runbook.getId(), true, rows.size(), teamCount, phaseCount, List.of(), report.warnings());
  }

  private List<RawRow> parse(String fileName, InputStream content) {
    RunbookFileParser parser = parsers.forFile(fileName);
    try {
      return parser.parse(content);
    } catch (IOException | RuntimeException e) {
      log.warn("Could not parse {}: {}", fileName, e.toString());
      throw new InvalidRequestException(
          "Could not read the file. Check it is a valid CSV or Excel file with a header row.");
    }
  }

  private Runbook save(String runbookName, List<ImportRow> rows) {
    Instant start =
        rows.stream().map(ImportRow::plannedStart).min(Comparator.naturalOrder()).orElseThrow();
    Instant end =
        rows.stream().map(ImportRow::plannedEnd).max(Comparator.naturalOrder()).orElseThrow();
    Runbook runbook = runbooks.create(runbookName, start, end);

    Map<String, Phase> phases = new LinkedHashMap<>();
    Map<String, Team> teamsByName = new LinkedHashMap<>();
    List<NewStep> newSteps =
        rows.stream()
            .map(
                row ->
                    new NewStep(
                        row.rowNumber() - 1,
                        row.code(),
                        row.title(),
                        teamsByName.computeIfAbsent(
                            row.team().toLowerCase(), k -> teams.findOrCreate(row.team())),
                        row.phase() == null
                            ? null
                            : phases.computeIfAbsent(
                                row.phase(),
                                name -> runbooks.addPhase(runbook, name, phases.size() + 1)),
                        row.owner(),
                        row.backupOwner(),
                        row.plannedStart(),
                        row.plannedEnd(),
                        row.mandatory(),
                        row.evidenceRequired(),
                        row.dependsOn(),
                        row.details(),
                        row.instructions(),
                        row.rollback()))
            .toList();
    catalog.createAll(runbook, newSteps);
    return runbook;
  }
}
