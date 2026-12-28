package com.healthtracker.wellness.logic;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.healthtracker.wellness.api.Wellness;
import com.healthtracker.wellness.api.Wellness.Day;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class WearableImport {
    private static final int MAX_BYTES = 256 * 1024;
    private static final int MAX_RECORDS = 366;
    private static final String[] FIELDS = Wellness.CSV_HEADER.split(",");
    private static final Set<String> FIELD_SET = Set.of(FIELDS);
    private static final JsonFactory JSON = new JsonFactory();

    private WearableImport() {
    }

    public static String format(String filename) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".csv")) return "CSV";
        if (lower.endsWith(".json")) return "JSON";
        throw new IllegalArgumentException("Choose a .csv or .json file.");
    }

    public static List<Day> read(String format, InputStream input) {
        try {
            byte[] bytes = input.readNBytes(MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) {
                throw new IllegalArgumentException("The import file must be at most 256 KB.");
            }
            String content = new String(bytes, StandardCharsets.UTF_8).replaceFirst("^\uFEFF", "");
            List<Day> records = format.equals("CSV") ? readCsv(content) : readJson(content);
            if (records.isEmpty()) throw new IllegalArgumentException("The file contains no daily records.");
            return records;
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the wearable file.", e);
        }
    }

    private static List<Day> readCsv(String content) {
        List<String> lines = content.lines().toList();
        if (lines.isEmpty() || !lines.get(0).trim().equals(Wellness.CSV_HEADER)) {
            throw new IllegalArgumentException("CSV header must be " + Wellness.CSV_HEADER + ".");
        }
        List<Day> days = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            String[] values = lines.get(i).split(",", -1);
            if (values.length != FIELDS.length) {
                throw new IllegalArgumentException("CSV line " + (i + 1) + " must contain six columns.");
            }
            Map<String, String> fields = new HashMap<>();
            for (int col = 0; col < FIELDS.length; col++) {
                String value = values[col].trim();
                fields.put(FIELDS[col], value.replaceFirst("^\"([^\"]*)\"$", "$1"));
            }
            add(days, parseDay(fields, "CSV line " + (i + 1)));
        }
        return days;
    }

    private static List<Day> readJson(String content) throws IOException {
        List<Day> days = new ArrayList<>();
        try (JsonParser parser = JSON.createParser(content)) {
            if (parser.nextToken() != JsonToken.START_ARRAY) {
                throw new IllegalArgumentException("JSON must be an array of daily records.");
            }
            while (parser.nextToken() != JsonToken.END_ARRAY) {
                String row = "JSON record " + (days.size() + 1);
                if (parser.currentToken() != JsonToken.START_OBJECT) {
                    throw new IllegalArgumentException(row + " must be an object.");
                }
                Map<String, String> fields = new HashMap<>();
                while (parser.nextToken() == JsonToken.FIELD_NAME) {
                    String field = parser.currentName();
                    JsonToken type = parser.nextToken();
                    boolean valid = field.equals("date") ? type == JsonToken.VALUE_STRING
                            : type == JsonToken.VALUE_NUMBER_INT || (field.equals("sleep") && type == JsonToken.VALUE_NUMBER_FLOAT);
                    if (!FIELD_SET.contains(field) || !valid || fields.putIfAbsent(field, parser.getText()) != null) {
                        throw new IllegalArgumentException(row + " has an unknown, duplicate or invalid field: " + field + ".");
                    }
                }
                if (parser.currentToken() != JsonToken.END_OBJECT || fields.size() != FIELDS.length) {
                    throw new IllegalArgumentException(row + " must contain " + Wellness.CSV_HEADER + ".");
                }
                add(days, parseDay(fields, row));
            }
            if (parser.nextToken() != null) throw new IllegalArgumentException("Unexpected data after the JSON array.");
        }
        return days;
    }

    private static void add(List<Day> days, Day day) {
        if (days.size() == MAX_RECORDS) {
            throw new IllegalArgumentException("Import up to 366 daily records at a time.");
        }
        days.add(day);
    }

    private static Day parseDay(Map<String, String> fields, String row) {
        try {
            Day day = new Day(LocalDate.parse(fields.get("date")), Integer.parseInt(fields.get("steps")),
                    Integer.parseInt(fields.get("calories")), Integer.parseInt(fields.get("heartRate")),
                    Double.parseDouble(fields.get("sleep")), Integer.parseInt(fields.get("water")));
            WellnessRules.validate(day);
            return day;
        } catch (DateTimeParseException | NumberFormatException e) {
            throw new IllegalArgumentException(row + " must use YYYY-MM-DD and numeric metrics.");
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(row + ": " + e.getMessage(), e);
        }
    }
}
