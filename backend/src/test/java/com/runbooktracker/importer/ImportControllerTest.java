package com.runbooktracker.importer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.runbooktracker.common.ClockConfig;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ImportController.class)
@Import(ClockConfig.class)
class ImportControllerTest {

  private static final MockMultipartFile FILE =
      new MockMultipartFile("file", "plan.csv", "text/csv", "Step ID\nS-001\n".getBytes());

  @Autowired private MockMvc mvc;
  @MockBean private ImportService imports;

  @Test
  void validImportReturns201() throws Exception {
    when(imports.importFile(
            eq("plan.csv"), any(), eq("Cutover"), eq(ZoneId.of("Asia/Kolkata")), eq(false)))
        .thenReturn(new ImportResult(5L, true, 1, 1, 0, List.of(), List.of()));

    mvc.perform(
            multipart("/api/v1/imports")
                .file(FILE)
                .param("runbookName", "Cutover")
                .param("timezone", "IST"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.runbookId").value(5));
  }

  @Test
  void dryRunReturns200() throws Exception {
    when(imports.importFile(any(), any(), any(), any(), eq(true)))
        .thenReturn(new ImportResult(null, true, 1, 1, 0, List.of(), List.of()));

    mvc.perform(
            multipart("/api/v1/imports")
                .file(FILE)
                .param("runbookName", "Cutover")
                .param("dryRun", "true"))
        .andExpect(status().isOk());
  }

  @Test
  void invalidFileReturns400WithRowErrors() throws Exception {
    when(imports.importFile(any(), any(), any(), any(), anyBoolean()))
        .thenReturn(
            new ImportResult(null, false, 1, 1, 0, List.of("Row 2: missing owner"), List.of()));

    mvc.perform(multipart("/api/v1/imports").file(FILE).param("runbookName", "Cutover"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
        .andExpect(jsonPath("$.details[0]").value("Row 2: missing owner"));
  }

  @Test
  void blankRunbookNameIs400() throws Exception {
    mvc.perform(multipart("/api/v1/imports").file(FILE).param("runbookName", " "))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void unsupportedTimezoneIs400() throws Exception {
    mvc.perform(
            multipart("/api/v1/imports")
                .file(FILE)
                .param("runbookName", "Cutover")
                .param("timezone", "PST"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_PARAMETER"));
  }

  @Test
  void missingFileIs400() throws Exception {
    mvc.perform(multipart("/api/v1/imports").param("runbookName", "Cutover"))
        .andExpect(status().isBadRequest());
  }
}
