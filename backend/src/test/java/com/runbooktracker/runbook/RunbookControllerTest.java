package com.runbooktracker.runbook;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import com.runbooktracker.common.NotFoundException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RunbookController.class)
@Import(ClockConfig.class)
class RunbookControllerTest {

  private static final RunbookDto CUTOVER =
      new RunbookDto(
          1L,
          "DC cutover",
          null,
          Instant.parse("2026-12-04T08:00:00Z"),
          Instant.parse("2026-12-07T08:00:00Z"));

  @Autowired private MockMvc mvc;
  @MockBean private RunbookService service;

  @Test
  void listsRunbooks() throws Exception {
    when(service.list()).thenReturn(List.of(CUTOVER));

    mvc.perform(get("/api/v1/runbooks"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].name").value("DC cutover"))
        .andExpect(jsonPath("$[0].windowStart").value("2026-12-04T08:00:00Z"));
  }

  @Test
  void getsOneRunbook() throws Exception {
    when(service.get(1L)).thenReturn(CUTOVER);

    mvc.perform(get("/api/v1/runbooks/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1));
  }

  @Test
  void unknownRunbookIs404() throws Exception {
    when(service.get(9L)).thenThrow(new NotFoundException("Runbook", 9L));

    mvc.perform(get("/api/v1/runbooks/9"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void nonNumericIdIs400() throws Exception {
    mvc.perform(get("/api/v1/runbooks/x"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
  }
}
