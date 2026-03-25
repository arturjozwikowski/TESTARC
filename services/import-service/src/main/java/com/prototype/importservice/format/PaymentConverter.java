package com.prototype.importservice.format;

import com.prototype.importservice.domain.ImportedPayment;
import com.prototype.importservice.domain.InputFile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

@Component
public class PaymentConverter {

    public ImportedPayment convert(ParsedRow row, InputProfileType profile, InputFile inputFile) {
        ImportedPayment payment = new ImportedPayment();
        payment.setInputFile(inputFile);
        payment.setSourceProfile(profile.name());

        Map<String, String> f = row.fields();

        // raw_data stored as key→value map of original fields
        payment.setRawData(Map.copyOf(f));

        switch (profile) {
            case BANKPL -> {
                payment.setSourcePaymentId(f.get("id"));
                payment.setPayerAccountId(f.get("payer_id"));
                payment.setPayerName(f.getOrDefault("payer_name", null));
                setAmount(payment, f.get("amount"), profile.name());
                setDate(payment, f.get("date"), profile.name());
                payment.setCurrency(f.get("currency"));
            }
            case PAYPAL -> {
                payment.setSourcePaymentId(f.get("id"));
                payment.setPayerIban(normalizeIban(f.get("iban")));
                payment.setPayerName(f.getOrDefault("payer_name", null));
                setAmount(payment, f.get("amount"), profile.name());
                setDate(payment, f.get("date"), profile.name());
            }
            case CUSTCAN -> {
                payment.setSourcePaymentId(f.get("id"));
                payment.setPayerTaxId(normalizeTaxId(f.getOrDefault("taxid", f.get("taxId"))));
                setAmount(payment, f.get("amount"), profile.name());
                setDate(payment, f.get("date"), profile.name());
            }
            default -> {
            }
        }

        return payment;
    }

    private void setAmount(ImportedPayment payment, String raw, String profile) {
        if (raw == null || raw.isBlank()) {
            payment.setValidationStatus("INVALID");
            payment.setValidationMessage("Missing amount for " + profile + " record");
            return;
        }
        try {
            payment.setAmount(new BigDecimal(raw.replace(",", ".")));
        } catch (NumberFormatException e) {
            payment.setValidationStatus("INVALID");
            payment.setValidationMessage("Invalid amount value: " + raw);
        }
    }

    private void setDate(ImportedPayment payment, String raw, String profile) {
        if (raw == null || raw.isBlank()) {
            payment.setValidationStatus("INVALID");
            payment.setValidationMessage("Missing date for " + profile + " record");
            return;
        }
        try {
            payment.setPaymentDate(LocalDate.parse(raw));
        } catch (DateTimeParseException e) {
            payment.setValidationStatus("INVALID");
            payment.setValidationMessage("Invalid date format: " + raw + " (expected yyyy-MM-dd)");
        }
    }

    public static String normalizeIban(String raw) {
        if (raw == null) return null;
        return raw.toUpperCase().replaceAll("\\s+", "");
    }

    public static String normalizeTaxId(String raw) {
        if (raw == null) return null;
        return raw.replaceAll("[^0-9]", "");
    }
}
