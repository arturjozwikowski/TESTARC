package com.prototype.importservice.format;

import java.util.Map;

public record ParsedRow(Map<String, String> fields, boolean valid, String errorMessage) {

    public static ParsedRow valid(Map<String, String> fields) {
        return new ParsedRow(fields, true, null);
    }

    public static ParsedRow invalid(String errorMessage) {
        return new ParsedRow(Map.of(), false, errorMessage);
    }
}
