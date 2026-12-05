package com.runbooktracker.team;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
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
  void emptyListIsOk() throws Exception {
    when(service.list()).thenReturn(List.of());

    mvc.perform(get("/api/v1/teams")).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
  }
}
