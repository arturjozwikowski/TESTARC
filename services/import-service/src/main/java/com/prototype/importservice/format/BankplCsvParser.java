package com.prototype.importservice.format;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import org.springframework.stereotype.Component;

import java.io.FileReader;
import java.io.IOException;
import java.util.*;

/**
 * BANKPL CSV columns: id, payer_id, payer_name, amount, date, currency
 */
@Component
public class BankplCsvParser {

    private static final List<String> REQUIRED_COLUMNS = List.of("id", "payer_id", "amount", "date", "currency");

    public List<ParsedRow> parse(String filePath) throws IOException, CsvException {
        List<ParsedRow> result = new ArrayList<>();
        try (CSVReader reader = new CSVReader(new FileReader(filePath))) {
            List<String[]> all = reader.readAll();
            if (all.isEmpty()) return result;

            String[] header = all.getFirst();
            List<String> headers = Arrays.stream(header).map(String::trim).map(String::toLowerCase).toList();

            for (int i = 1; i < all.size(); i++) {
                String[] row = all.get(i);
                Map<String, String> fields = new LinkedHashMap<>();
                for (int j = 0; j < headers.size() && j < row.length; j++) {
                    fields.put(headers.get(j), row[j].trim());
                }

                List<String> missing = REQUIRED_COLUMNS.stream()
                        .filter(c -> !fields.containsKey(c) || fields.get(c).isBlank())
                        .toList();

                if (!missing.isEmpty()) {
                    result.add(ParsedRow.invalid("Missing required fields for BANKPL profile: " + String.join(", ", missing)));
                } else {
                    result.add(ParsedRow.valid(fields));
                }
            }
        }
        return result;
    }
}
