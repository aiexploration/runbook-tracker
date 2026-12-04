package com.runbooktracker.step.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import com.runbooktracker.step.StepFixtures;
import com.runbooktracker.step.domain.DisplayStatusResolver;
import com.runbooktracker.step.domain.IllegalStepTransitionException;
import com.runbooktracker.step.domain.Step;
import com.runbooktracker.step.domain.StepAction;
import com.runbooktracker.step.domain.StepStatus;
import com.runbooktracker.step.service.StepActionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StepActionController.class)
@Import({StepDtoMapper.class, DisplayStatusResolver.class, ClockConfig.class})
class StepActionControllerTest {

  @Autowired private MockMvc mvc;
  @MockBean private StepActionService actions;

  @Test
  void startReturnsUpdatedStep() throws Exception {
    Step step = StepFixtures.step(10L, "S-047", 0, 30);
    step.apply(StepAction.START, null, StepFixtures.T0);
    when(actions.apply(eq(10L), eq(StepAction.START), isNull(), isNull(), eq("r.patel")))
        .thenReturn(step);

    mvc.perform(
            post("/api/v1/steps/10/actions")
                .header("X-User", "r.patel")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\":\"START\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("STARTED"));
  }

  @Test
  void missingActionIs400() throws Exception {
    mvc.perform(
            post("/api/v1/steps/10/actions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"comment\":\"hi\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void commentLongerThan1000Is400() throws Exception {
    String body = "{\"action\":\"POSTPONE\",\"comment\":\"" + "x".repeat(1001) + "\"}";

    mvc.perform(
            post("/api/v1/steps/10/actions").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest());
  }

  @Test
  void disallowedActionIs409() throws Exception {
    when(actions.apply(eq(10L), eq(StepAction.COMPLETE), any(), any(), any()))
        .thenThrow(new IllegalStepTransitionException(StepStatus.NOT_STARTED, StepAction.COMPLETE));

    mvc.perform(
            post("/api/v1/steps/10/actions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\":\"COMPLETE\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("ACTION_NOT_ALLOWED"));
  }
}
