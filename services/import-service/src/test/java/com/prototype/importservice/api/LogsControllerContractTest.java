package com.prototype.importservice.api;

import com.prototype.importservice.domain.ApplicationLog;
import com.prototype.importservice.service.ApplicationLogQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LogsController.class)
class LogsControllerContractTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    ApplicationLogQueryService queryService;

    private ApplicationLog buildLog(String eventType, String outcome, String message) throws Exception {
        ApplicationLog log = new ApplicationLog();
        var idField = ApplicationLog.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(log, UUID.randomUUID());
        log.setEventType(eventType);
        log.setServiceName("import-service");
        log.setOutcome(outcome);
        log.setDetails(message != null ? Map.of("message", message) : null);
        log.setTraceId("trace-001");
        return log;
    }

    @Test
    void listReturns200WithLogs() throws Exception {
        ApplicationLog log = buildLog("FILE_IMPORTED", "SUCCESS", "File imported successfully");
        when(queryService.query(isNull(), isNull(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(List.of(log));
        mvc.perform(get("/api/v1/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("FILE_IMPORTED"))
                .andExpect(jsonPath("$[0].outcome").value("SUCCESS"))
                .andExpect(jsonPath("$[0].message").value("File imported successfully"));
    }

    @Test
    void listReturnsEmptyArrayWhenNoLogs() throws Exception {
        when(queryService.query(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of());
        mvc.perform(get("/api/v1/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void listFiltersPassedToQueryService() throws Exception {
        when(queryService.query(
                org.mockito.Mockito.eq("import-service"),
                org.mockito.Mockito.eq("InputFile"),
                any(), any(), any(), any()))
                .thenReturn(List.of());
        mvc.perform(get("/api/v1/logs?serviceName=import-service&entityType=InputFile"))
                .andExpect(status().isOk());
    }

    @Test
    void listReturnsTraceIdWhenPresent() throws Exception {
        ApplicationLog log = buildLog("PAYMENT_VALIDATED", "SUCCESS", null);
        log.setTraceId("trace-xyz");
        when(queryService.query(isNull(), isNull(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(List.of(log));
        mvc.perform(get("/api/v1/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].traceId").value("trace-xyz"));
    }
}
