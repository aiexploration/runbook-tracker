package com.runbooktracker.team;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import com.runbooktracker.common.NotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TeamController.class)
@Import(ClockConfig.class)
class TeamControllerTest {

  @Autowired private MockMvc mvc;
  @MockBean private TeamService service;

  @Test
  void listsTeamsInDisplayOrder() throws Exception {
    when(service.list())
        .thenReturn(
            List.of(
                new TeamDto(1L, "Infra", "#85B7EB", 0, null),
                new TeamDto(2L, "DB", "#5DCAA5", 1, "db-oncall@example.com")));

    mvc.perform(get("/api/v1/teams"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("Infra"))
        .andExpect(jsonPath("$[1].colour").value("#5DCAA5"));
  }

  @Test
  void changesATeamColour() throws Exception {
    when(service.changeColour(2L, "#123456")).thenReturn(new TeamDto(2L, "DB", "#123456", 1, null));

    mvc.perform(
            put("/api/v1/teams/2/colour")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"colour\":\"#123456\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.colour").value("#123456"));
  }

  @Test
  void invalidColourIs400() throws Exception {
    mvc.perform(
            put("/api/v1/teams/2/colour")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"colour\":\"blue\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void unknownTeamIs404() throws Exception {
    when(service.changeColour(9L, "#123456")).thenThrow(new NotFoundException("Team", 9L));

    mvc.perform(
            put("/api/v1/teams/9/colour")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"colour\":\"#123456\"}"))
        .andExpect(status().isNotFound());
  }

  @Test
  void resetsColours() throws Exception {
    when(service.resetColours()).thenReturn(List.of(new TeamDto(1L, "Infra", "#85B7EB", 0, null)));

    mvc.perform(post("/api/v1/teams/colours/reset"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].colour").value("#85B7EB"));
  }

  @Test
  void emptyListIsOk() throws Exception {
    when(service.list()).thenReturn(List.of());

    mvc.perform(get("/api/v1/teams")).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
  }
}
