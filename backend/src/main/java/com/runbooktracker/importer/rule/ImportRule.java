package com.runbooktracker.importer.rule;

import com.runbooktracker.importer.ImportRow;
import java.util.List;

/**
 * One validation rule for an import. Every rule bean runs on every import; add a rule by adding a
 * class, without changing the importer.
 */
public interface ImportRule {

  void check(List<ImportRow> rows, ValidationReport report);
}
