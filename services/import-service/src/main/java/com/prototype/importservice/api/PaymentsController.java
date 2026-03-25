package com.prototype.importservice.api;

import com.prototype.importservice.domain.ImportedPayment;
import com.prototype.importservice.domain.ImportedPaymentRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentsController {

    private final ImportedPaymentRepository paymentRepository;

    public PaymentsController(ImportedPaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentDetailDto> getPayment(@PathVariable UUID paymentId) {
        return paymentRepository.findById(paymentId)
                .map(p -> ResponseEntity.ok(PaymentDetailDto.from(p)))
                .orElse(ResponseEntity.notFound().build());
    }

    public record PaymentDetailDto(
            String id, String inputFileId, String sourceProfile, String sourcePaymentId,
            String payerAccountId, String payerIban, String payerTaxId, String payerName,
            String amount, String currency, String paymentDate,
            Object rawData, String validationStatus, String validationMessage,
            String lifecycleStatus, String createdAt, String updatedAt) {
        static PaymentDetailDto from(ImportedPayment p) {
            return new PaymentDetailDto(
                    p.getId().toString(),
                    p.getInputFile().getId().toString(),
                    p.getSourceProfile(),
                    p.getSourcePaymentId(),
                    p.getPayerAccountId(),
                    p.getPayerIban(),
                    p.getPayerTaxId(),
                    p.getPayerName(),
                    p.getAmount() != null ? p.getAmount().toPlainString() : null,
                    p.getCurrency(),
                    p.getPaymentDate() != null ? p.getPaymentDate().toString() : null,
                    p.getRawData(),
                    p.getValidationStatus(),
                    p.getValidationMessage(),
                    p.getLifecycleStatus(),
                    p.getCreatedAt().toString(),
                    p.getUpdatedAt().toString());
        }
    }
}
