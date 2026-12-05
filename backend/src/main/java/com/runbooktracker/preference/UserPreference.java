package com.runbooktracker.preference;

import com.runbooktracker.common.SupportedZone;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.Set;

/** One person's display settings. Defaults: UTC, 8-hour window, 30-minute grid, light skin. */
@Entity
@Table(name = "user_preference")
public class UserPreference {

  static final Set<Integer> GRID_MINUTES = Set.of(15, 30, 60);

  @Id
  @Column(name = "user_id")
  private String userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private SupportedZone timezone = SupportedZone.UTC;

  @Column(name = "window_hours", nullable = false)
  private int windowHours = 8;

  @Column(name = "grid_minutes", nullable = false)
  private int gridMinutes = 30;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Skin skin = Skin.LIGHT;

  protected UserPreference() {}

  public UserPreference(String userId) {
    this.userId = Objects.requireNonNull(userId);
  }

  /** Replaces every setting. Grid must be 15, 30 or 60 minutes; window 1 to 168 hours. */
  public void update(SupportedZone timezone, int windowHours, int gridMinutes, Skin skin) {
    if (!GRID_MINUTES.contains(gridMinutes)) {
      throw new IllegalArgumentException("Grid must be 15, 30 or 60 minutes");
    }
    if (windowHours < 1 || windowHours > 168) {
      throw new IllegalArgumentException("Window must be between 1 and 168 hours");
    }
    this.timezone = Objects.requireNonNull(timezone);
    this.windowHours = windowHours;
    this.gridMinutes = gridMinutes;
    this.skin = Objects.requireNonNull(skin);
  }

  public String getUserId() {
    return userId;
  }

  public SupportedZone getTimezone() {
    return timezone;
  }

  public int getWindowHours() {
    return windowHours;
  }

  public int getGridMinutes() {
    return gridMinutes;
  }

  public Skin getSkin() {
    return skin;
  }
}
