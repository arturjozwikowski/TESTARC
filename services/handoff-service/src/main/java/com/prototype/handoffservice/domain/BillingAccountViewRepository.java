package com.prototype.handoffservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BillingAccountViewRepository extends JpaRepository<BillingAccountView, UUID> {
}
