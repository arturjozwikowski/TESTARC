package com.prototype.handoffservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OutputFileRepository extends JpaRepository<OutputFile, UUID> {

    List<OutputFile> findByPaymentId(UUID paymentId);
}
