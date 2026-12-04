package com.runbooktracker.step.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.step.StepFixtures;
import com.runbooktracker.step.domain.DisplayStatusResolver;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.service.StepQueryService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StepController.class)
@Import({StepDtoMapper.class, DisplayStatusResolver.class, ClockConfig.class})
class StepControllerTest {

  @Autowired private MockMvc mvc;
  @MockBean private StepQueryService queries;

  @Test
  void returnsStepsInWindow() throws Exception {
    Step step = StepFixtures.step(10L, "S-047", 0, 30);
    when(queries.stepsInWindow(
            eq(1L),
            eq(Instant.parse("2026-12-04T08:00:00Z")),
            eq(Instant.parse("2026-12-04T16:00:00Z"))))
        .thenReturn(List.of(step));

    mvc.perform(
            get("/api/v1/runbooks/1/steps")
                .param("from", "2026-12-04T08:00:00Z")
                .param("to", "2026-12-04T16:00:00Z"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].code").value("S-047"))
        .andExpect(jsonPath("$[0].teamName").value("DB"))
        .andExpect(jsonPath("$[0].status").value("NOT_STARTED"));
  }

  @Test
  void badWindowReturns400() throws Exception {
    when(queries.stepsInWindow(eq(1L), any(), any()))
        .thenThrow(new InvalidRequestException("to must be after from"));

    mvc.perform(
            get("/api/v1/runbooks/1/steps")
                .param("from", "2026-12-04T08:00:00Z")
                .param("to", "2026-12-04T08:00:00Z"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
  }

  @Test
  void malformedTimeReturns400() throws Exception {
    mvc.perform(get("/api/v1/runbooks/1/steps").param("from", "yesterday").param("to", "today"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
  }

  @Test
  void unknownStepReturns404() throws Exception {
    when(queries.step(77L)).thenThrow(new NotFoundException("Step", 77L));

    mvc.perform(get("/api/v1/steps/77"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void stepWithoutRunbookTextStillReturns() throws Exception {
    Step step = StepFixtures.step(10L, "S-047", 0, 30);
    when(queries.step(10L)).thenReturn(step);

    mvc.perform(get("/api/v1/steps/10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.step.code").value("S-047"))
        .andExpect(jsonPath("$.description").doesNotExist());
  }
}
