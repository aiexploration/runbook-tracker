package com.runbooktracker.importer.rule;

import java.util.ArrayList;
import java.util.List;

/** Problems found in an import. Errors stop the import; warnings are reported only. */
public final class ValidationReport {

  private final List<String> errors = new ArrayList<>();
  private final List<String> warnings = new ArrayList<>();

  public void error(int row, String message) {
    errors.add("Row " + row + ": " + message);
  }

  public void error(String message) {
    errors.add(message);
  }

  public void warning(String message) {
    warnings.add(message);
  }

  public boolean isValid() {
    return errors.isEmpty();
  }

  public List<String> errors() {
    return List.copyOf(errors);
  }

  public List<String> warnings() {
    return List.copyOf(warnings);
  }
}
