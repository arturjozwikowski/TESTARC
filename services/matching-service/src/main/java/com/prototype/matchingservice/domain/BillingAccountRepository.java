package com.prototype.matchingservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BillingAccountRepository extends JpaRepository<BillingAccount, UUID> {

    Optional<BillingAccount> findByAccountIdentifier(String accountIdentifier);

    Optional<BillingAccount> findByIban(String iban);

    Optional<BillingAccount> findByTaxIdentifier(String taxIdentifier);

    List<BillingAccount> findByStatus(AccountStatus status);

    boolean existsByAccountIdentifierAndIdNot(String accountIdentifier, UUID id);

    boolean existsByIbanAndIdNot(String iban, UUID id);

    boolean existsByTaxIdentifierAndIdNot(String taxIdentifier, UUID id);
}
