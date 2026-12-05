package com.runbooktracker.step.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import com.runbooktracker.common.ConflictException;
import com.runbooktracker.common.NotFoundException;
import com.runbooktracker.step.StepFixtures;
import com.runbooktracker.step.domain.IllegalStepTransitionException;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.domain.StepStatus;
import com.runbooktracker.step.service.StepActionService;
import com.runbooktracker.step.service.StepDtoMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(StepActionController.class)
@Import(ClockConfig.class)
class StepActionControllerTest {

  @Autowired private MockMvc mvc;
  @MockBean private StepActionService actions;

  @Test
  void startReturnsUpdatedStep() throws Exception {
    Step step = StepFixtures.step(10L, "S-047", 0, 30);
    step.apply(StepAction.START, null, StepFixtures.T0);
    when(actions.apply(eq(10L), eq(StepAction.START), isNull(), eq(0L), eq("r.patel")))
        .thenReturn(new StepDtoMapper().toDto(step));

    mvc.perform(action("{\"action\":\"START\",\"version\":0}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("STARTED"));
  }

  @Test
  void missingActionIs400() throws Exception {
    mvc.perform(action("{\"version\":0}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void missingVersionIs400() throws Exception {
    mvc.perform(action("{\"action\":\"START\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void commentLongerThan1000Is400() throws Exception {
    String body =
        "{\"action\":\"POSTPONE\",\"version\":0,\"comment\":\"" + "x".repeat(1001) + "\"}";

    mvc.perform(action(body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void unknownActionIs400() throws Exception {
    mvc.perform(action("{\"action\":\"DANCE\",\"version\":0}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("MALFORMED_BODY"));
  }

  @Test
  void malformedJsonIs400() throws Exception {
    mvc.perform(action("{\"action\":"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("MALFORMED_BODY"));
  }

  @Test
  void missingUserHeaderIs400() throws Exception {
    mvc.perform(
            post("/api/v1/steps/10/actions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\":\"START\",\"version\":0}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
  }

  @Test
  void userHeaderLongerThan120Is400() throws Exception {
    mvc.perform(
            post("/api/v1/steps/10/actions")
                .header("X-User", "u".repeat(121))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\":\"START\",\"version\":0}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void unknownStepIs404() throws Exception {
    when(actions.apply(eq(99L), any(), any(), anyLong(), any()))
        .thenThrow(new NotFoundException("Step", 99L));

    mvc.perform(
            post("/api/v1/steps/99/actions")
                .header("X-User", "r.patel")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\":\"START\",\"version\":0}"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void disallowedActionIs409() throws Exception {
    when(actions.apply(eq(10L), eq(StepAction.COMPLETE), any(), anyLong(), any()))
        .thenThrow(new IllegalStepTransitionException(StepStatus.NOT_STARTED, StepAction.COMPLETE));

    mvc.perform(action("{\"action\":\"COMPLETE\",\"version\":0}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ACTION_NOT_ALLOWED"));
  }

  @Test
  void staleVersionIs409() throws Exception {
    when(actions.apply(eq(10L), any(), any(), eq(3L), any()))
        .thenThrow(new ConflictException("STALE_UPDATE", "changed"));

    mvc.perform(action("{\"action\":\"START\",\"version\":3}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("STALE_UPDATE"));
  }

  private static MockHttpServletRequestBuilder action(String body) {
    return post("/api/v1/steps/10/actions")
        .header("X-User", "r.patel")
        .contentType(MediaType.APPLICATION_JSON)
        .content(body);
  }
}
