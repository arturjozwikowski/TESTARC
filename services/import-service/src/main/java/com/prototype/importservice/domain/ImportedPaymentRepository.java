package com.prototype.importservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ImportedPaymentRepository extends JpaRepository<ImportedPayment, UUID> {

    List<ImportedPayment> findByInputFileIdOrderByCreatedAt(UUID inputFileId);

    long countByInputFileId(UUID inputFileId);
}
