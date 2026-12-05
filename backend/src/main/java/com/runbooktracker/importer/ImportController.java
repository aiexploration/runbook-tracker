package com.runbooktracker.importer;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.common.SupportedZone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Upload a runbook as CSV or Excel.
 *
 * <p>Returns 201 with the new runbook id, 200 for a dry run, or 400 with every row error when the
 * file is not valid (nothing is saved).
 */
@RestController
public class ImportController {

  private final ImportService imports;

  public ImportController(ImportService imports) {
    this.imports = imports;
  }

  @PostMapping("/api/v1/imports")
  public ResponseEntity<ImportResult> upload(
      @RequestParam("file") MultipartFile file,
      @RequestParam("runbookName") @NotBlank @Size(max = 200) String runbookName,
      @RequestParam(defaultValue = "UTC") SupportedZone timezone,
      @RequestParam(defaultValue = "false") boolean dryRun)
      throws IOException {
    if (file.isEmpty()) {
      throw new InvalidRequestException("The uploaded file is empty");
    }
    ImportResult result;
    try (InputStream in = file.getInputStream()) {
      result =
          imports.importFile(
              file.getOriginalFilename(), in, runbookName.strip(), timezone.zoneId(), dryRun);
    }
    if (!result.valid()) {
      throw new InvalidRequestException(
          "The file has errors; nothing was imported", result.errors());
    }
    return ResponseEntity.status(dryRun ? HttpStatus.OK : HttpStatus.CREATED).body(result);
  }
}
