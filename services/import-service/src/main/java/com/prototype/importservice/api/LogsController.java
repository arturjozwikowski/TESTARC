package com.prototype.importservice.api;

import com.prototype.importservice.domain.ApplicationLog;
import com.prototype.importservice.service.ApplicationLogQueryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/logs")
public class LogsController {

    private final ApplicationLogQueryService queryService;

    public LogsController(ApplicationLogQueryService queryService) {
        this.queryService = queryService;
    }

    record LogEntryDto(UUID id, String eventType, String eventTimestamp,
                       String serviceName, String entityType, String entityId,
                       String outcome, String message, String traceId) {}

    @GetMapping
    public ResponseEntity<List<LogEntryDto>> list(
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(required = false) String outcome,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {
        List<ApplicationLog> logs = queryService.query(serviceName, entityType, entityId, outcome, from, to);
        return ResponseEntity.ok(logs.stream().map(this::toDto).toList());
    }

    private LogEntryDto toDto(ApplicationLog l) {
        String message = null;
        if (l.getDetails() != null && l.getDetails().containsKey("message")) {
            Object msg = l.getDetails().get("message");
            message = msg != null ? msg.toString() : null;
        }
        return new LogEntryDto(
                l.getId(),
                l.getEventType(),
                l.getEventTimestamp() != null ? l.getEventTimestamp().toString() : null,
                l.getServiceName(),
                l.getEntityType(),
                l.getEntityId() != null ? l.getEntityId().toString() : null,
                l.getOutcome(),
                message,
                l.getTraceId()
        );
    }
}
