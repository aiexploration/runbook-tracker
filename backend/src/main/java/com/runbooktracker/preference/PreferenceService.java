package com.runbooktracker.preference;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.preference.PreferenceDtos.PreferencesDto;
import com.runbooktracker.preference.PreferenceDtos.StatusStyleDto;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Status colours per skin and each person's display settings. */
@Service
public class PreferenceService {

  private final StatusStyleRepository styles;
  private final UserPreferenceRepository preferences;

  public PreferenceService(StatusStyleRepository styles, UserPreferenceRepository preferences) {
    this.styles = styles;
    this.preferences = preferences;
  }

  /** Every styled status for a skin; any missing row falls back to its default. */
  @Transactional(readOnly = true)
  public List<StatusStyleDto> statusStyles(Skin skin) {
    Map<StyledStatus, StatusStyle> stored = byStatus(skin);
    return Arrays.stream(StyledStatus.values())
        .map(
            s -> {
              StatusStyle row = stored.get(s);
              return row == null
                  ? new StatusStyleDto(s, s.defaultFor(skin).fill(), s.defaultFor(skin).text())
                  : new StatusStyleDto(s, row.getFill(), row.getTextColour());
            })
        .toList();
  }

  /** Changes the given statuses' colours for a skin; others are left as they are. */
  @Transactional
  public List<StatusStyleDto> updateStatusStyles(Skin skin, List<StatusStyleDto> changes) {
    Map<StyledStatus, StatusStyle> stored = byStatus(skin);
    for (StatusStyleDto change : changes) {
      StatusStyle row = stored.get(change.status());
      if (row == null) {
        styles.save(new StatusStyle(skin, change.status(), change.fill(), change.text()));
      } else {
        row.recolour(change.fill(), change.text());
      }
    }
    return statusStyles(skin);
  }

  /** Puts every status in a skin back to its default colours. */
  @Transactional
  public List<StatusStyleDto> resetStatusStyles(Skin skin) {
    return updateStatusStyles(
        skin,
        Arrays.stream(StyledStatus.values())
            .map(s -> new StatusStyleDto(s, s.defaultFor(skin).fill(), s.defaultFor(skin).text()))
            .toList());
  }

  /** A person's settings, or the defaults if they have never saved any. */
  @Transactional(readOnly = true)
  public PreferencesDto preferences(String userId) {
    return toDto(preferences.findById(userId).orElseGet(() -> new UserPreference(userId)));
  }

  @Transactional
  public PreferencesDto savePreferences(String userId, PreferencesDto dto) {
    UserPreference pref = preferences.findById(userId).orElseGet(() -> new UserPreference(userId));
    try {
      pref.update(dto.timezone(), dto.windowHours(), dto.gridMinutes(), dto.skin());
    } catch (IllegalArgumentException e) {
      throw new InvalidRequestException(e.getMessage());
    }
    return toDto(preferences.save(pref));
  }

  private Map<StyledStatus, StatusStyle> byStatus(Skin skin) {
    Map<StyledStatus, StatusStyle> map = new EnumMap<>(StyledStatus.class);
    styles.findBySkin(skin).forEach(s -> map.put(s.getStatus(), s));
    return map;
  }

  private static PreferencesDto toDto(UserPreference p) {
    return new PreferencesDto(p.getTimezone(), p.getWindowHours(), p.getGridMinutes(), p.getSkin());
  }
}
