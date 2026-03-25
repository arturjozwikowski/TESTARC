package com.prototype.handoffservice.api;

import com.prototype.handoffservice.domain.OutputFile;
import com.prototype.handoffservice.service.HandoffService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/output-files")
public class OutputFilesController {

    private final HandoffService handoffService;

    public OutputFilesController(HandoffService handoffService) {
        this.handoffService = handoffService;
    }

    record OutputFileDto(UUID id, UUID paymentId, String fileName,
                          String filePath, String generationResult,
                          String generationMessage, Instant createdAt) {}

    @GetMapping
    public ResponseEntity<List<OutputFileDto>> list(@RequestParam(required = false) UUID paymentId) {
        List<OutputFile> files = handoffService.listOutputFiles(paymentId);
        return ResponseEntity.ok(files.stream().map(this::toDto).toList());
    }

    @GetMapping("/{outputFileId}")
    public ResponseEntity<?> getOne(@PathVariable UUID outputFileId) {
        return handoffService.findOutputFileById(outputFileId)
                .<ResponseEntity<?>>map(f -> ResponseEntity.ok(toDto(f)))
                .orElse(ResponseEntity.status(404)
                        .body(Map.of("error", "NOT_FOUND",
                                "message", "Output file not found: " + outputFileId)));
    }

    private OutputFileDto toDto(OutputFile f) {
        return new OutputFileDto(f.getId(), f.getPaymentId(), f.getFileName(),
                f.getFilePath(), f.getGenerationResult().name(),
                f.getGenerationMessage(), f.getCreatedAt());
    }
}
