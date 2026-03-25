package com.prototype.importservice.service;

import com.prototype.importservice.domain.ApplicationLog;
import com.prototype.importservice.domain.ApplicationLogRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ApplicationLogQueryService {

    private final ApplicationLogRepository repository;

    public ApplicationLogQueryService(ApplicationLogRepository repository) {
        this.repository = repository;
    }

    public List<ApplicationLog> query(String serviceName, String entityType,
                                       UUID entityId, String outcome,
                                       OffsetDateTime from, OffsetDateTime to) {
        return repository.findFiltered(serviceName, entityType, entityId, outcome, from, to);
    }
}
