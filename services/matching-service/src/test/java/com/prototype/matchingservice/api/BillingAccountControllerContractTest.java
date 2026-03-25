package com.prototype.matchingservice.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.prototype.matchingservice.domain.*;
import com.prototype.matchingservice.service.BillingAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BillingAccountController.class)
class BillingAccountControllerContractTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockBean
    BillingAccountService service;

    private BillingAccount sampleAccount;

    @BeforeEach
    void setUp() throws Exception {
        sampleAccount = new BillingAccount();
        var idField = BillingAccount.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(sampleAccount, UUID.fromString("b1000000-0000-0000-0000-000000000001"));
        sampleAccount.setAccountIdentifier("BA-001");
        sampleAccount.setCustomerName("Acme Corp");
        sampleAccount.setIban("PL10105000997603123456789123");
        sampleAccount.setTaxIdentifier("1234567890");
        sampleAccount.setStatus(AccountStatus.ACTIVE);
        var createdField = BillingAccount.class.getDeclaredField("createdAt");
        createdField.setAccessible(true);
        createdField.set(sampleAccount, Instant.parse("2026-03-25T10:00:00Z"));
        var updatedField = BillingAccount.class.getDeclaredField("updatedAt");
        updatedField.setAccessible(true);
        updatedField.set(sampleAccount, Instant.parse("2026-03-25T10:00:00Z"));
    }

    @Test
    void listReturnsAllAccounts() throws Exception {
        when(service.listAll(null)).thenReturn(List.of(sampleAccount));
        mvc.perform(get("/api/v1/billing-accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountIdentifier").value("BA-001"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));
    }

    @Test
    void listFiltersByStatus() throws Exception {
        when(service.listAll(AccountStatus.ACTIVE)).thenReturn(List.of(sampleAccount));
        mvc.perform(get("/api/v1/billing-accounts?status=ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountIdentifier").value("BA-001"));
    }

    @Test
    void getOneReturns200WhenFound() throws Exception {
        UUID id = sampleAccount.getId();
        when(service.findById(id)).thenReturn(Optional.of(sampleAccount));
        mvc.perform(get("/api/v1/billing-accounts/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountIdentifier").value("BA-001"));
    }

    @Test
    void getOneReturns404WhenNotFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.findById(id)).thenReturn(Optional.empty());
        mvc.perform(get("/api/v1/billing-accounts/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void createReturns201OnSuccess() throws Exception {
        when(service.create(any())).thenReturn(sampleAccount);
        String body = """
            {"accountIdentifier":"BA-001","customerName":"Acme Corp",
             "iban":"PL10105000997603123456789123","taxIdentifier":"1234567890","status":"ACTIVE"}
            """;
        mvc.perform(post("/api/v1/billing-accounts")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountIdentifier").value("BA-001"));
    }

    @Test
    void createReturns400WhenMissingRequired() throws Exception {
        when(service.create(any()))
                .thenThrow(new BillingAccountService.ValidationException(
                        "accountIdentifier is required", List.of("accountIdentifier")));
        mvc.perform(post("/api/v1/billing-accounts")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    void createReturns409WhenDuplicate() throws Exception {
        when(service.create(any()))
                .thenThrow(new BillingAccountService.DuplicateAccountException(
                        "A billing account with identifier 'BA-001' already exists"));
        String body = """
            {"accountIdentifier":"BA-001","iban":"PL10105000997603123456789123",
             "taxIdentifier":"1234567890"}
            """;
        mvc.perform(post("/api/v1/billing-accounts")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_ACCOUNT"));
    }

    @Test
    void deleteReturns204OnSuccess() throws Exception {
        UUID id = sampleAccount.getId();
        doNothing().when(service).delete(id);
        mvc.perform(delete("/api/v1/billing-accounts/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteReturns409WhenAccountInUse() throws Exception {
        UUID id = sampleAccount.getId();
        doThrow(new BillingAccountService.AccountInUseException("Account in use"))
                .when(service).delete(id);
        mvc.perform(delete("/api/v1/billing-accounts/{id}", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ACCOUNT_IN_USE"));
    }
}
