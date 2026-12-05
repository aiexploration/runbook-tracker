package com.runbooktracker.importer.rule;

import com.runbooktracker.importer.ImportRow;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Every dependency must name a step in the same file, a step may not depend on itself, and there
 * must be no cycles. Also warns when a step is planned to start before a step it depends on ends.
 */
@Component
@Order(5)
public class DependencyRule implements ImportRule {

  @Override
  public void check(List<ImportRow> rows, ValidationReport report) {
    Map<String, ImportRow> byCode = new HashMap<>();
    rows.stream().filter(r -> r.code() != null).forEach(r -> byCode.putIfAbsent(r.code(), r));

    for (ImportRow row : rows) {
      for (String dep : row.dependsOn()) {
        ImportRow target = byCode.get(dep);
        if (dep.equals(row.code())) {
          report.error(row.rowNumber(), "step depends on itself");
        } else if (target == null) {
          report.error(row.rowNumber(), "depends on " + dep + ", which is not in the file");
        } else if (startsBeforeEnd(row, target)) {
          report.warning(
              "Row " + row.rowNumber() + ": " + row.code() + " starts before " + dep + " ends");
        }
      }
    }
    findCycle(byCode).ifPresent(code -> report.error("Dependencies form a loop through " + code));
  }

  private static boolean startsBeforeEnd(ImportRow row, ImportRow target) {
    return row.plannedStart() != null
        && target.plannedEnd() != null
        && row.plannedStart().isBefore(target.plannedEnd());
  }

  private static Optional<String> findCycle(Map<String, ImportRow> byCode) {
    Set<String> done = new HashSet<>();
    for (String code : byCode.keySet()) {
      String found = visit(code, byCode, new HashSet<>(), done);
      if (found != null) {
        return Optional.of(found);
      }
    }
    return Optional.empty();
  }

  /** Depth-first search; returns a code on a cycle, or null. */
  private static String visit(
      String code, Map<String, ImportRow> byCode, Set<String> path, Set<String> done) {
    if (done.contains(code)) {
      return null;
    }
    if (!path.add(code)) {
      return code;
    }
    ImportRow row = byCode.get(code);
    if (row != null) {
      for (String dep : row.dependsOn()) {
        if (byCode.containsKey(dep) && !dep.equals(code)) {
          String found = visit(dep, byCode, path, done);
          if (found != null) {
            return found;
          }
        }
      }
    }
    path.remove(code);
    done.add(code);
    return null;
  }
}
