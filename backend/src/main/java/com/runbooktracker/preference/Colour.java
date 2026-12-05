package com.runbooktracker.preference;

import java.util.Locale;
import java.util.regex.Pattern;

/** Validation for #RRGGBB colours. */
final class Colour {

  static final String PATTERN = "^#[0-9A-Fa-f]{6}$";
  private static final Pattern HEX = Pattern.compile(PATTERN);

  private Colour() {}

  /** Returns the colour in upper case, or throws if it is not #RRGGBB. */
  static String require(String value) {
    if (value == null || !HEX.matcher(value).matches()) {
      throw new IllegalArgumentException("Colour must be #RRGGBB, was " + value);
    }
    return value.toUpperCase(Locale.ROOT);
  }
}
