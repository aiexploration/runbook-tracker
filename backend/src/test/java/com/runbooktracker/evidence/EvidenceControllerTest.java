package com.runbooktracker.evidence;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.common.NotFoundException;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

@WebMvcTest(EvidenceController.class)
@Import(ClockConfig.class)
class EvidenceControllerTest {

  private static final EvidenceDto LAG =
      new EvidenceDto(
          3L,
          7L,
          "lag.png",
          "image/png",
          3,
          "abc",
          "r.patel",
          Instant.parse("2026-12-04T10:00:00Z"));

  @Autowired private MockMvc mvc;
  @MockBean private EvidenceService service;

  @Test
  void uploadReturns201WithStoredFiles() throws Exception {
    when(service.upload(eq(7L), any(), eq("r.patel"))).thenReturn(List.of(LAG));

    mvc.perform(
            multipart("/api/v1/steps/7/evidence")
                .file(new MockMultipartFile("files", "lag.png", "image/png", new byte[] {1, 2, 3}))
                .header("X-User", "r.patel"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$[0].fileName").value("lag.png"))
        .andExpect(jsonPath("$[0].sha256").value("abc"));
  }

  @Test
  void disallowedTypeIs400() throws Exception {
    when(service.upload(eq(7L), any(), any()))
        .thenThrow(new InvalidRequestException("not allowed"));

    mvc.perform(
            multipart("/api/v1/steps/7/evidence")
                .file(new MockMultipartFile("files", "run.sh", "text/plain", new byte[] {1}))
                .header("X-User", "r.patel"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
  }

  @Test
  void uploadWithoutUserIs400() throws Exception {
    mvc.perform(
            multipart("/api/v1/steps/7/evidence")
                .file(new MockMultipartFile("files", "lag.png", "image/png", new byte[] {1})))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
  }

  @Test
  void uploadToUnknownStepIs404() throws Exception {
    when(service.upload(eq(99L), any(), any())).thenThrow(new NotFoundException("Step", 99L));

    mvc.perform(
            multipart("/api/v1/steps/99/evidence")
                .file(new MockMultipartFile("files", "lag.png", "image/png", new byte[] {1}))
                .header("X-User", "r.patel"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void emptyFilesAreFilteredAndReportedAsNoFiles() throws Exception {
    when(service.upload(eq(7L), argThat(List::isEmpty), any()))
        .thenThrow(new InvalidRequestException("Choose at least one file"));

    mvc.perform(
            multipart("/api/v1/steps/7/evidence")
                .file(new MockMultipartFile("files", "empty.png", "image/png", new byte[0]))
                .header("X-User", "r.patel"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Choose at least one file"));
  }

  @Test
  void elevenFilesArePassedThroughAndRejected() throws Exception {
    when(service.upload(eq(7L), argThat(list -> list.size() == 11), any()))
        .thenThrow(new InvalidRequestException("Upload at most 10 files at a time"));
    MockMultipartHttpServletRequestBuilder request = multipart("/api/v1/steps/7/evidence");
    for (int i = 0; i < 11; i++) {
      request.file(new MockMultipartFile("files", "f" + i + ".txt", "text/plain", new byte[] {1}));
    }

    mvc.perform(request.header("X-User", "r.patel"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Upload at most 10 files at a time"));
  }

  @Test
  void downloadOfUnknownEvidenceIs404() throws Exception {
    when(service.download(42L)).thenThrow(new NotFoundException("Evidence", 42L));

    mvc.perform(get("/api/v1/evidence/42/content"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void listsEvidenceForAStep() throws Exception {
    when(service.list(7L)).thenReturn(List.of(LAG));

    mvc.perform(get("/api/v1/steps/7/evidence"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].uploadedBy").value("r.patel"));
  }

  @Test
  void listForUnknownStepIs404() throws Exception {
    when(service.list(9L)).thenThrow(new NotFoundException("Step", 9L));

    mvc.perform(get("/api/v1/steps/9/evidence")).andExpect(status().isNotFound());
  }

  @Test
  void downloadIsAnAttachmentWithNoSniff() throws Exception {
    when(service.download(3L))
        .thenReturn(
            new EvidenceService.Download(LAG, new ByteArrayInputStream(new byte[] {1, 2, 3})));

    mvc.perform(get("/api/v1/evidence/3/content"))
        .andExpect(status().isOk())
        .andExpect(
            header()
                .string(
                    "Content-Disposition",
                    allOf(startsWith("attachment;"), containsString("lag.png"))))
        .andExpect(header().string("X-Content-Type-Options", "nosniff"))
        .andExpect(content().contentType("image/png"))
        .andExpect(content().bytes(new byte[] {1, 2, 3}));
  }
}
