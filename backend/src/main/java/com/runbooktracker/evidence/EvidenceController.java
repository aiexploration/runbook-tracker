package com.runbooktracker.evidence;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** HTTP API for step evidence. */
@RestController
public class EvidenceController {

  private final EvidenceService service;

  public EvidenceController(EvidenceService service) {
    this.service = service;
  }

  @PostMapping(
      value = "/api/v1/steps/{stepId}/evidence",
      consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<List<EvidenceDto>> upload(
      @PathVariable Long stepId,
      @RequestParam("files") List<MultipartFile> files,
      @RequestHeader("X-User") @NotBlank @Size(max = 120) String user) {
    List<EvidenceService.Upload> uploads =
        files.stream()
            .filter(f -> !f.isEmpty())
            .map(f -> new EvidenceService.Upload(f.getOriginalFilename(), f::getInputStream))
            .toList();
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(service.upload(stepId, uploads, user.strip()));
  }

  @GetMapping("/api/v1/steps/{stepId}/evidence")
  public List<EvidenceDto> list(@PathVariable Long stepId) {
    return service.list(stepId);
  }

  /** Always a download (never rendered inline), with sniffing disabled. */
  @GetMapping("/api/v1/evidence/{evidenceId}/content")
  public ResponseEntity<InputStreamResource> download(@PathVariable Long evidenceId) {
    EvidenceService.Download file = service.download(evidenceId);
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(file.meta().contentType()))
        .contentLength(file.meta().sizeBytes())
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment()
                .filename(file.meta().fileName(), StandardCharsets.UTF_8)
                .build()
                .toString())
        .header("X-Content-Type-Options", "nosniff")
        .body(new InputStreamResource(file.content()));
  }
}
