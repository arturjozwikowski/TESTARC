package com.prototype.importservice.format;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class PaymentConverterUnitTest {

    private final PaymentConverter converter = new PaymentConverter();

    @Test
    void normalizesIbanToUppercaseWithoutSpaces() {
        ParsedRow row = ParsedRow.valid(Map.of(
                "id", "PP001",
                "iban", "pl10 10500 0997 6031 2345 6789 123",
                "amount", "100.00",
                "date", "2024-01-15"
        ));
        var payment = converter.convert(row, InputProfileType.PAYPAL, null);
        assertThat(payment.getPayerIban()).isEqualTo("PL10105000997603123456789123");
    }

    @Test
    void normalizesTaxIdToDigitsOnly() {
        ParsedRow row = ParsedRow.valid(Map.of(
                "id", "CC001",
                "taxid", "123-456-7890",
                "amount", "50.00",
                "date", "2024-01-15"
        ));
        var payment = converter.convert(row, InputProfileType.CUSTCAN, null);
        assertThat(payment.getPayerTaxId()).isEqualTo("1234567890");
    }

    @Test
    void setsCorrectProfileOnPayment() {
        ParsedRow row = ParsedRow.valid(Map.of(
                "id", "BP001",
                "payer_id", "ACC001",
                "amount", "100.00",
                "date", "2024-01-15",
                "currency", "PLN"
        ));
        var payment = converter.convert(row, InputProfileType.BANKPL, null);
        assertThat(payment.getSourceProfile()).isEqualTo(InputProfileType.BANKPL);
    }

    @Test
    void setsSourcePaymentId() {
        ParsedRow row = ParsedRow.valid(Map.of(
                "id", "SRC-999",
                "payer_id", "ACC001",
                "amount", "100.00",
                "date", "2024-01-15",
                "currency", "PLN"
        ));
        var payment = converter.convert(row, InputProfileType.BANKPL, null);
        assertThat(payment.getSourcePaymentId()).isEqualTo("SRC-999");
    }

    @Test
    void handlesNullIbanGracefully() {
        ParsedRow row = ParsedRow.valid(Map.of(
                "id", "BP001",
                "payer_id", "ACC001",
                "amount", "100.00",
                "date", "2024-01-15",
                "currency", "PLN"
        ));
        var payment = converter.convert(row, InputProfileType.BANKPL, null);
        assertThat(payment.getPayerIban()).isNull();
    }
}
