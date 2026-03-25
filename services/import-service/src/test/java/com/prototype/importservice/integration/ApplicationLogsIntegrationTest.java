package com.prototype.importservice.integration;

import com.prototype.importservice.domain.ApplicationLog;
import com.prototype.importservice.domain.ApplicationLogRepository;
import com.prototype.importservice.service.ApplicationLogQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@Testcontainers
@SpringBootTest
class ApplicationLogsIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:14-alpine")
                    .withDatabaseName("payment_billing_db");

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    ApplicationLogRepository repository;

    @Autowired
    ApplicationLogQueryService queryService;

    @BeforeEach
    void clearLogs() {
        repository.deleteAll();
    }

    private ApplicationLog createLog(String service, String entityType, UUID entityId,
                                      String outcome, String message) {
        ApplicationLog log = new ApplicationLog();
        log.setEventType("TEST_EVENT");
        log.setServiceName(service);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setOutcome(outcome);
        log.setDetails(message != null ? Map.of("message", message) : null);
        log.setTraceId("trace-" + UUID.randomUUID());
        return repository.save(log);
    }

    @Test
    void queryWithNoFiltersReturnsAllLogs() {
        createLog("import-service", "InputFile", UUID.randomUUID(), "SUCCESS", "ok");
        createLog("handoff-service", "HandoffRequest", UUID.randomUUID(), "FAILURE", "fail");
        List<ApplicationLog> result = queryService.query(null, null, null, null, null, null);
        assertThat(result).hasSize(2);
    }

    @Test
    void filterByServiceName() {
        createLog("import-service", "InputFile", UUID.randomUUID(), "SUCCESS", null);
        createLog("matching-service", "BillingAccount", UUID.randomUUID(), "SUCCESS", null);
        List<ApplicationLog> result = queryService.query("import-service", null, null, null, null, null);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getServiceName()).isEqualTo("import-service");
    }

    @Test
    void filterByOutcome() {
        createLog("import-service", "InputFile", UUID.randomUUID(), "SUCCESS", null);
        createLog("import-service", "InputFile", UUID.randomUUID(), "FAILURE", null);
        List<ApplicationLog> result = queryService.query(null, null, null, "FAILURE", null, null);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOutcome()).isEqualTo("FAILURE");
    }

    @Test
    void filterByEntityId() {
        UUID entityId = UUID.randomUUID();
        createLog("import-service", "InputFile", entityId, "SUCCESS", null);
        createLog("import-service", "InputFile", UUID.randomUUID(), "SUCCESS", null);
        List<ApplicationLog> result = queryService.query(null, null, entityId, null, null, null);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEntityId()).isEqualTo(entityId);
    }

    @Test
    void filterByTimeRange() {
        ApplicationLog log = createLog("import-service", "InputFile", UUID.randomUUID(), "SUCCESS", null);
        OffsetDateTime future = OffsetDateTime.now().plusHours(1);
        List<ApplicationLog> result = queryService.query(null, null, null, null, null, future);
        assertThat(result).isNotEmpty();
    }
}
