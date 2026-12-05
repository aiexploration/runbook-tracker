package com.runbooktracker.common;

import java.time.ZoneId;

/**
 * Time zones the product supports. Kept as a closed list so the UI and imports agree; add more here
 * later without touching callers.
 */
public enum SupportedZone {
  UTC("UTC"),
  EST("America/New_York"),
  IST("Asia/Kolkata");

  private final ZoneId zoneId;

  SupportedZone(String id) {
    this.zoneId = ZoneId.of(id);
  }

  public ZoneId zoneId() {
    return zoneId;
  }
}
