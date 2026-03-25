package com.prototype.importservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface ApplicationLogRepository extends JpaRepository<ApplicationLog, UUID> {

    @Query("""
        SELECT l FROM ApplicationLog l
        WHERE (:serviceName IS NULL OR l.serviceName = :serviceName)
          AND (:entityType IS NULL OR l.entityType = :entityType)
          AND (:entityId IS NULL OR l.entityId = :entityId)
          AND (:outcome IS NULL OR l.outcome = :outcome)
          AND (:from IS NULL OR l.eventTimestamp >= :from)
          AND (:to IS NULL OR l.eventTimestamp <= :to)
        ORDER BY l.eventTimestamp DESC
        """)
    List<ApplicationLog> findFiltered(
            @Param("serviceName") String serviceName,
            @Param("entityType") String entityType,
            @Param("entityId") UUID entityId,
            @Param("outcome") String outcome,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);
}
