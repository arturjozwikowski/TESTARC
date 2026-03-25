package com.prototype.importservice.api;

import com.prototype.importservice.service.ImportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/{fileId}/import")
    public ResponseEntity<Object> triggerImport(
            @PathVariable UUID fileId,
            @RequestHeader(value = "X-Trace-Id", required = false) String traceId) {
        try {
            var file = importService.triggerImport(fileId, traceId);
            return ResponseEntity.ok(Map.of(
                    "fileId", file.getId().toString(),
                    "importStatus", file.getImportStatus(),
                    "recordCount", file.getRecordCount() != null ? file.getRecordCount() : 0,
                    "validCount", file.getValidCount() != null ? file.getValidCount() : 0,
                    "invalidCount", file.getInvalidCount() != null ? file.getInvalidCount() : 0,
                    "importedAt", file.getImportedAt() != null ? file.getImportedAt().toString() : ""
            ));
        } catch (ImportService.DuplicateImportException e) {
            return ResponseEntity.status(409).body(Map.of(
                    "error", "ALREADY_IMPORTED",
                    "message", e.getMessage(),
                    "fileId", fileId.toString()
            ));
        } catch (ImportService.ProfileUnknownException e) {
            return ResponseEntity.unprocessableEntity().body(Map.of(
                    "error", "IMPORT_FAILED",
                    "message", e.getMessage(),
                    "fileId", fileId.toString()
            ));
        } catch (ImportService.ResourceNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
