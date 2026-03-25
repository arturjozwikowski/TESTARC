package com.prototype.matchingservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ImportedPaymentReadOnlyRepository extends JpaRepository<ImportedPaymentReadOnly, UUID> {

    @Query("""
        SELECT p FROM ImportedPaymentReadOnly p
        WHERE p.validationStatus = 'VALID'
          AND p.lifecycleStatus NOT IN ('HANDED_OFF')
        """)
    List<ImportedPaymentReadOnly> findEligibleForMatching();
}
