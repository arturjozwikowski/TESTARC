package com.prototype.matchingservice.api;

import com.prototype.matchingservice.domain.AccountStatus;
import com.prototype.matchingservice.domain.BillingAccount;
import com.prototype.matchingservice.service.BillingAccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/billing-accounts")
public class BillingAccountController {

    private final BillingAccountService service;

    public BillingAccountController(BillingAccountService service) {
        this.service = service;
    }

    record AccountDto(UUID id, String accountIdentifier, String customerName,
                      String iban, String taxIdentifier, String status,
                      Instant createdAt, Instant updatedAt) {}

    record AccountRequest(String accountIdentifier, String customerName,
                          String iban, String taxIdentifier, String status) {}

    @GetMapping
    public ResponseEntity<List<AccountDto>> list(@RequestParam(required = false) String status) {
        AccountStatus statusFilter = null;
        if (status != null) {
            try {
                statusFilter = AccountStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().build();
            }
        }
        List<BillingAccount> accounts = service.listAll(statusFilter);
        return ResponseEntity.ok(accounts.stream().map(this::toDto).toList());
    }

    @GetMapping("/{accountId}")
    public ResponseEntity<?> getOne(@PathVariable UUID accountId) {
        return service.findById(accountId)
                .<ResponseEntity<?>>map(a -> ResponseEntity.ok(toDto(a)))
                .orElse(ResponseEntity.status(404)
                        .body(Map.of("error", "NOT_FOUND", "message", "Billing account not found: " + accountId)));
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody AccountRequest req) {
        try {
            BillingAccount account = fromRequest(req);
            BillingAccount saved = service.create(account);
            return ResponseEntity.status(HttpStatus.CREATED).body(toDto(saved));
        } catch (BillingAccountService.ValidationException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "VALIDATION_ERROR", "message", e.getMessage(), "fields", e.getFields()));
        } catch (BillingAccountService.DuplicateAccountException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "DUPLICATE_ACCOUNT", "message", e.getMessage()));
        }
    }

    @PutMapping("/{accountId}")
    public ResponseEntity<?> update(@PathVariable UUID accountId, @RequestBody AccountRequest req) {
        try {
            BillingAccount incoming = fromRequest(req);
            BillingAccount saved = service.update(accountId, incoming);
            return ResponseEntity.ok(toDto(saved));
        } catch (BillingAccountService.ResourceNotFoundException e) {
            return ResponseEntity.status(404)
                    .body(Map.of("error", "NOT_FOUND", "message", e.getMessage()));
        } catch (BillingAccountService.ValidationException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "VALIDATION_ERROR", "message", e.getMessage(), "fields", e.getFields()));
        } catch (BillingAccountService.DuplicateAccountException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "DUPLICATE_ACCOUNT", "message", e.getMessage()));
        }
    }

    @DeleteMapping("/{accountId}")
    public ResponseEntity<?> delete(@PathVariable UUID accountId) {
        try {
            service.delete(accountId);
            return ResponseEntity.noContent().build();
        } catch (BillingAccountService.ResourceNotFoundException e) {
            return ResponseEntity.status(404)
                    .body(Map.of("error", "NOT_FOUND", "message", e.getMessage()));
        } catch (BillingAccountService.AccountInUseException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "ACCOUNT_IN_USE", "message", e.getMessage()));
        }
    }

    private AccountDto toDto(BillingAccount a) {
        return new AccountDto(a.getId(), a.getAccountIdentifier(), a.getCustomerName(),
                a.getIban(), a.getTaxIdentifier(),
                a.getStatus() != null ? a.getStatus().name() : null,
                a.getCreatedAt(), a.getUpdatedAt());
    }

    private BillingAccount fromRequest(AccountRequest req) {
        BillingAccount a = new BillingAccount();
        a.setAccountIdentifier(req.accountIdentifier());
        a.setCustomerName(req.customerName());
        a.setIban(req.iban());
        a.setTaxIdentifier(req.taxIdentifier());
        if (req.status() != null) {
            try {
                a.setStatus(AccountStatus.valueOf(req.status().toUpperCase()));
            } catch (IllegalArgumentException e) {
                a.setStatus(AccountStatus.ACTIVE);
            }
        }
        return a;
    }
}
