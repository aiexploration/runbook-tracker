package com.runbooktracker.live;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import com.runbooktracker.runbook.RunbookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@WebMvcTest(LiveUpdateController.class)
@Import(ClockConfig.class)
class LiveUpdateControllerTest {

  @Autowired private MockMvc mvc;
  @MockBean private LiveUpdateBroadcaster broadcaster;
  @MockBean private RunbookService runbooks;

  @Test
  void opensAnEventStreamForAKnownRunbook() throws Exception {
    when(runbooks.exists(1L)).thenReturn(true);
    when(broadcaster.subscribe(1L)).thenReturn(new SseEmitter(0L));

    mvc.perform(get("/api/v1/runbooks/1/stream").accept(MediaType.TEXT_EVENT_STREAM))
        .andExpect(status().isOk())
        .andExpect(request().asyncStarted())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM));
  }

  @Test
  void unknownRunbookIs404WithNoBodyForEventSource() throws Exception {
    when(runbooks.exists(9L)).thenReturn(false);

    mvc.perform(get("/api/v1/runbooks/9/stream").accept(MediaType.TEXT_EVENT_STREAM))
        .andExpect(status().isNotFound())
        .andExpect(content().string(""));
  }

  @Test
  void nonNumericIdIsAClientError() throws Exception {
    // With Accept: text/event-stream the JSON error body cannot be written, so only the status
    // class is guaranteed; EventSource stops on any non-200.
    mvc.perform(get("/api/v1/runbooks/abc/stream").accept(MediaType.TEXT_EVENT_STREAM))
        .andExpect(status().is4xxClientError());
  }
}
