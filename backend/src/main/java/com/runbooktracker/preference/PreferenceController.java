package com.runbooktracker.preference;

import com.runbooktracker.preference.PreferenceDtos.PreferencesDto;
import com.runbooktracker.preference.PreferenceDtos.StatusStyleDto;
import com.runbooktracker.preference.PreferenceDtos.StatusStylesRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** HTTP API for status colours per skin and the caller's display settings. */
@RestController
public class PreferenceController {

  private final PreferenceService service;

  public PreferenceController(PreferenceService service) {
    this.service = service;
  }

  @GetMapping("/api/v1/status-styles/{skin}")
  public List<StatusStyleDto> statusStyles(@PathVariable Skin skin) {
    return service.statusStyles(skin);
  }

  @PutMapping("/api/v1/status-styles/{skin}")
  public List<StatusStyleDto> updateStatusStyles(
      @PathVariable Skin skin, @Valid @RequestBody StatusStylesRequest request) {
    return service.updateStatusStyles(skin, request.styles());
  }

  @PostMapping("/api/v1/status-styles/{skin}/reset")
  public List<StatusStyleDto> resetStatusStyles(@PathVariable Skin skin) {
    return service.resetStatusStyles(skin);
  }

  @GetMapping("/api/v1/preferences/me")
  public PreferencesDto myPreferences(
      @RequestHeader("X-User") @NotBlank @Size(max = 120) String user) {
    return service.preferences(user.strip());
  }

  @PutMapping("/api/v1/preferences/me")
  public PreferencesDto saveMyPreferences(
      @RequestHeader("X-User") @NotBlank @Size(max = 120) String user,
      @Valid @RequestBody PreferencesDto request) {
    return service.savePreferences(user.strip(), request);
  }
}
