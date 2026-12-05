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
import com.runbooktracker.step.domain.StepEvent;
import com.runbooktracker.step.domain.StepStatus;
import com.runbooktracker.step.service.StepDetailDto;
import com.runbooktracker.step.service.StepDto;
import com.runbooktracker.step.service.StepDtoMapper;
import com.runbooktracker.step.service.StepEventDto;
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
@Import(ClockConfig.class)
class StepControllerTest {

  private static final Instant FROM = Instant.parse("2026-12-04T08:00:00Z");
  private static final Instant TO = Instant.parse("2026-12-04T16:00:00Z");

  @Autowired private MockMvc mvc;
  @MockBean private StepQueryService queries;

  private final StepDtoMapper mapper = StepFixtures.mapper();

  @Test
  void returnsStepsInWindow() throws Exception {
    StepDto step = mapper.toDto(StepFixtures.step(10L, "S-047", 0, 30));
    when(queries.stepsInWindow(1L, FROM, TO)).thenReturn(List.of(step));

    mvc.perform(
            get("/api/v1/runbooks/1/steps")
                .param("from", FROM.toString())
                .param("to", TO.toString()))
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
                .param("from", FROM.toString())
                .param("to", FROM.toString()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
  }

  @Test
  void malformedTimeReturns400() throws Exception {
    mvc.perform(get("/api/v1/runbooks/1/steps").param("from", "yesterday").param("to", "today"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"))
        .andExpect(jsonPath("$.message").value("Value of 'from' is not valid"));
  }

  @Test
  void stepsOfUnknownRunbookReturn404() throws Exception {
    when(queries.stepsInWindow(eq(99L), any(), any()))
        .thenThrow(new NotFoundException("Runbook", 99L));

    mvc.perform(get("/api/v1/runbooks/99/steps"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void stepDetailIncludesRunbookText() throws Exception {
    StepDto step = mapper.toDto(StepFixtures.step(10L, "S-047", 0, 30));
    when(queries.stepDetail(10L))
        .thenReturn(new StepDetailDto(step, "Promote replica", "run fo_promote.sh", "fail back"));

    mvc.perform(get("/api/v1/steps/10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.step.code").value("S-047"))
        .andExpect(jsonPath("$.description").value("Promote replica"))
        .andExpect(jsonPath("$.instructions").value("run fo_promote.sh"))
        .andExpect(jsonPath("$.rollback").value("fail back"));
  }

  @Test
  void unknownStepReturns404() throws Exception {
    when(queries.stepDetail(77L)).thenThrow(new NotFoundException("Step", 77L));

    mvc.perform(get("/api/v1/steps/77"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void nonNumericStepIdReturns400() throws Exception {
    mvc.perform(get("/api/v1/steps/abc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
  }

  @Test
  void returnsEventsNewestFirst() throws Exception {
    when(queries.events(10L))
        .thenReturn(
            List.of(
                new StepEventDto(
                    2L,
                    StepEvent.Type.STATUS_CHANGED,
                    StepStatus.STARTED,
                    StepStatus.COMPLETED,
                    "r.patel",
                    null,
                    TO)));

    mvc.perform(get("/api/v1/steps/10/events"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].toStatus").value("COMPLETED"))
        .andExpect(jsonPath("$[0].actor").value("r.patel"));
  }

  @Test
  void eventsOfUnknownStepReturn404() throws Exception {
    when(queries.events(77L)).thenThrow(new NotFoundException("Step", 77L));

    mvc.perform(get("/api/v1/steps/77/events")).andExpect(status().isNotFound());
  }
}
