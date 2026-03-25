package com.prototype.matchingservice.service;

import com.prototype.matchingservice.domain.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class BillingAccountService {

    private static final Logger log = LoggerFactory.getLogger(BillingAccountService.class);

    private final BillingAccountRepository repository;
    private final PaymentMatchResultRepository matchResultRepository;

    public BillingAccountService(BillingAccountRepository repository,
                                 PaymentMatchResultRepository matchResultRepository) {
        this.repository = repository;
        this.matchResultRepository = matchResultRepository;
    }

    public List<BillingAccount> listAll(AccountStatus statusFilter) {
        if (statusFilter != null) {
            return repository.findByStatus(statusFilter);
        }
        return repository.findAll();
    }

    public Optional<BillingAccount> findById(UUID id) {
        return repository.findById(id);
    }

    @Transactional
    public BillingAccount create(BillingAccount account) {
        validateUnique(account, null);
        if (account.getStatus() == null) {
            account.setStatus(AccountStatus.ACTIVE);
        }
        return repository.save(account);
    }

    @Transactional
    public BillingAccount update(UUID id, BillingAccount incoming) {
        BillingAccount existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Billing account not found: " + id));
        validateUnique(incoming, id);
        existing.setAccountIdentifier(incoming.getAccountIdentifier());
        existing.setCustomerName(incoming.getCustomerName());
        existing.setIban(incoming.getIban());
        existing.setTaxIdentifier(incoming.getTaxIdentifier());
        existing.setStatus(incoming.getStatus() != null ? incoming.getStatus() : existing.getStatus());
        return repository.save(existing);
    }

    @Transactional
    public void delete(UUID id) {
        BillingAccount account = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Billing account not found: " + id));
        long linkedMatches = matchResultRepository.countMatchedByBillingAccountId(id);
        if (linkedMatches > 0) {
            throw new AccountInUseException(
                    "Cannot delete billing account " + account.getAccountIdentifier()
                            + ": it is referenced by " + linkedMatches + " matched payment(s). "
                            + "Remove matches first or update payments.");
        }
        repository.delete(account);
    }

    private void validateUnique(BillingAccount account, UUID excludeId) {
        if (account.getAccountIdentifier() == null || account.getAccountIdentifier().isBlank()) {
            throw new ValidationException("accountIdentifier is required", List.of("accountIdentifier"));
        }
        if (account.getIban() == null || account.getIban().isBlank()) {
            throw new ValidationException("iban is required", List.of("iban"));
        }
        if (account.getTaxIdentifier() == null || account.getTaxIdentifier().isBlank()) {
            throw new ValidationException("taxIdentifier is required", List.of("taxIdentifier"));
        }
        if (excludeId == null) {
            repository.findByAccountIdentifier(account.getAccountIdentifier()).ifPresent(existing -> {
                throw new DuplicateAccountException(
                        "A billing account with identifier '" + account.getAccountIdentifier() + "' already exists");
            });
            repository.findByIban(account.getIban()).ifPresent(existing -> {
                throw new DuplicateAccountException(
                        "A billing account with IBAN '" + account.getIban() + "' already exists");
            });
            repository.findByTaxIdentifier(account.getTaxIdentifier()).ifPresent(existing -> {
                throw new DuplicateAccountException(
                        "A billing account with tax identifier '" + account.getTaxIdentifier() + "' already exists");
            });
        } else {
            if (repository.existsByAccountIdentifierAndIdNot(account.getAccountIdentifier(), excludeId)) {
                throw new DuplicateAccountException(
                        "A billing account with identifier '" + account.getAccountIdentifier() + "' already exists");
            }
            if (repository.existsByIbanAndIdNot(account.getIban(), excludeId)) {
                throw new DuplicateAccountException(
                        "A billing account with IBAN '" + account.getIban() + "' already exists");
            }
            if (repository.existsByTaxIdentifierAndIdNot(account.getTaxIdentifier(), excludeId)) {
                throw new DuplicateAccountException(
                        "A billing account with tax identifier '" + account.getTaxIdentifier() + "' already exists");
            }
        }
    }

    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String msg) { super(msg); }
    }

    public static class DuplicateAccountException extends RuntimeException {
        public DuplicateAccountException(String msg) { super(msg); }
    }

    public static class ValidationException extends RuntimeException {
        private final List<String> fields;
        public ValidationException(String msg, List<String> fields) {
            super(msg);
            this.fields = fields;
        }
        public List<String> getFields() { return fields; }
    }

    public static class AccountInUseException extends RuntimeException {
        public AccountInUseException(String msg) { super(msg); }
    }
}
