package com.prototype.importservice.format;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class ParserUnitTest {

    @Test
    void bankplParserAcceptsValidRow() {
        BankplCsvParser parser = new BankplCsvParser();
        Map<String, String> row = Map.of(
                "id", "PAY001",
                "payer_id", "ACC001",
                "amount", "100.50",
                "date", "2024-01-15",
                "currency", "PLN"
        );
        ParsedRow result = parser.parse(row);
        assertThat(result.valid()).isTrue();
        assertThat(result.fields().get("id")).isEqualTo("PAY001");
    }

    @Test
    void bankplParserRejectsRowMissingAmount() {
        BankplCsvParser parser = new BankplCsvParser();
        Map<String, String> row = Map.of(
                "id", "PAY001",
                "payer_id", "ACC001",
                "date", "2024-01-15",
                "currency", "PLN"
        );
        ParsedRow result = parser.parse(row);
        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("amount");
    }

    @Test
    void bankplParserRejectsRowMissingPayerId() {
        BankplCsvParser parser = new BankplCsvParser();
        Map<String, String> row = Map.of(
                "id", "PAY001",
                "amount", "50.00",
                "date", "2024-01-15",
                "currency", "PLN"
        );
        ParsedRow result = parser.parse(row);
        assertThat(result.valid()).isFalse();
    }

    @Test
    void paypalParserAcceptsValidRow() {
        PaypalCsvParser parser = new PaypalCsvParser();
        Map<String, String> row = Map.of(
                "id", "PP001",
                "date", "2024-01-15",
                "iban", "PL10105000997603123456789123",
                "amount", "200.00"
        );
        ParsedRow result = parser.parse(row);
        assertThat(result.valid()).isTrue();
    }

    @Test
    void paypalParserRejectsRowMissingIban() {
        PaypalCsvParser parser = new PaypalCsvParser();
        Map<String, String> row = Map.of(
                "id", "PP001",
                "date", "2024-01-15",
                "amount", "200.00"
        );
        ParsedRow result = parser.parse(row);
        assertThat(result.valid()).isFalse();
        assertThat(result.errorMessage()).contains("iban");
    }

    @Test
    void custcanParserAcceptsValidRow() {
        CustcanCsvParser parser = new CustcanCsvParser();
        Map<String, String> row = Map.of(
                "id", "CC001",
                "date", "2024-01-15",
                "taxid", "1234567890",
                "amount", "75.00"
        );
        ParsedRow result = parser.parse(row);
        assertThat(result.valid()).isTrue();
    }

    @Test
    void custcanParserRejectsRowMissingTaxId() {
        CustcanCsvParser parser = new CustcanCsvParser();
        Map<String, String> row = Map.of(
                "id", "CC001",
                "date", "2024-01-15",
                "amount", "75.00"
        );
        ParsedRow result = parser.parse(row);
        assertThat(result.valid()).isFalse();
    }
}
