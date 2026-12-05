package com.runbooktracker.preference;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import com.runbooktracker.common.SupportedZone;
import com.runbooktracker.preference.PreferenceDtos.PreferencesDto;
import com.runbooktracker.preference.PreferenceDtos.StatusStyleDto;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PreferenceController.class)
@Import(ClockConfig.class)
class PreferenceControllerTest {

  @Autowired private MockMvc mvc;
  @MockBean private PreferenceService service;

  @Test
  void getsStylesForASkin() throws Exception {
    when(service.statusStyles(Skin.DARK))
        .thenReturn(List.of(new StatusStyleDto(StyledStatus.STARTED, "#5C3A16", "#FDBA74")));

    mvc.perform(get("/api/v1/status-styles/DARK"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].fill").value("#5C3A16"));
  }

  @Test
  void unknownSkinIs400() throws Exception {
    mvc.perform(get("/api/v1/status-styles/PURPLE"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
  }

  @Test
  void invalidColourIs400() throws Exception {
    mvc.perform(
            put("/api/v1/status-styles/LIGHT")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"styles\":[{\"status\":\"STARTED\",\"fill\":\"orange\",\"text\":\"#000000\"}]}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void emptyStyleListIs400() throws Exception {
    mvc.perform(
            put("/api/v1/status-styles/LIGHT")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"styles\":[]}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void myPreferencesUseTheCaller() throws Exception {
    when(service.preferences("r.patel"))
        .thenReturn(new PreferencesDto(SupportedZone.IST, 8, 30, Skin.DARK));

    mvc.perform(get("/api/v1/preferences/me").header("X-User", "r.patel"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.timezone").value("IST"))
        .andExpect(jsonPath("$.skin").value("DARK"));
  }

  @Test
  void savingPreferencesWithoutUserIs400() throws Exception {
    mvc.perform(
            put("/api/v1/preferences/me")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"timezone\":\"UTC\",\"windowHours\":8,\"gridMinutes\":30,\"skin\":\"LIGHT\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
  }

  @Test
  void savesPreferences() throws Exception {
    PreferencesDto saved = new PreferencesDto(SupportedZone.EST, 12, 60, Skin.LIGHT);
    when(service.savePreferences(eq("r.patel"), any())).thenReturn(saved);

    mvc.perform(
            put("/api/v1/preferences/me")
                .header("X-User", "r.patel")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"timezone\":\"EST\",\"windowHours\":12,\"gridMinutes\":60,\"skin\":\"LIGHT\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.gridMinutes").value(60));
  }
}
