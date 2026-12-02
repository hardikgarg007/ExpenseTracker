package com.expensetracker.service;

import com.expensetracker.exception.InvalidExpenseException;
import com.expensetracker.model.Category;
import com.expensetracker.model.Expense;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Reads and writes expenses as CSV text files (CHARACTER streams: Reader / Writer).
 * CSV columns: date,category,amount,payment_method,description,recurring
 * Bad rows are skipped and reported instead of stopping the whole import.
 */
public class CsvService {

    public static final String HEADER = "date,category,amount,payment_method,description,recurring";

    /** Result of reading a CSV: the valid expenses + a message for every bad line. */
    public static final class ImportResult {
        private final List<Expense> expenses = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();

        public List<Expense> getExpenses() {
            return Collections.unmodifiableList(expenses);
        }

        public List<String> getErrors() {
            return Collections.unmodifiableList(errors);
        }
    }

    public ImportResult read(Path file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return read(reader);
        }
    }

    public ImportResult read(Reader source) throws IOException {
        BufferedReader reader = (source instanceof BufferedReader) ? (BufferedReader) source : new BufferedReader(source);
        ImportResult result = new ImportResult();
        String line;
        int lineNo = 0;
        while ((line = reader.readLine()) != null) {
            lineNo++;
            if (lineNo == 1 && line.startsWith("﻿")) {      // remove Excel's UTF-8 BOM
                line = line.substring(1);
            }
            if (line.isBlank()) {
                continue;
            }
            if (lineNo == 1 && line.toLowerCase(Locale.ROOT).startsWith("date")) {
                continue;                                      // header row
            }
            try {
                result.expenses.add(parseLine(line));
            } catch (InvalidExpenseException ex) {
                result.errors.add("Line " + lineNo + ": " + ex.getMessage());
            }
        }
        return result;
    }

    public void write(List<Expense> expenses, Path file) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write(HEADER);
            w.newLine();
            for (Expense e : expenses) {
                w.write(String.join(",",
                        e.getDate().toString(),
                        e.getCategory().name(),
                        String.format(Locale.US, "%.2f", e.getAmount()),
                        escape(e.getPaymentMethod()),
                        escape(e.getDescription()),
                        String.valueOf(e.isRecurring())));
                w.newLine();
            }
        }
    }

    /** Converts one CSV line into a validated Expense. */
    Expense parseLine(String line) throws InvalidExpenseException {
        List<String> f = splitCsvLine(line);
        if (f.size() < 3) {
            throw new InvalidExpenseException("needs at least date, category and amount");
        }
        LocalDate date;
        try {
            date = LocalDate.parse(f.get(0).trim());
        } catch (DateTimeParseException ex) {
            throw new InvalidExpenseException("invalid date '" + f.get(0).trim() + "' (use YYYY-MM-DD)", ex);
        }
        Category category = Category.fromText(f.get(1));
        double amount = ExpenseValidator.parseAmount(f.get(2));
        String payment = (f.size() > 3 && !f.get(3).isBlank()) ? f.get(3).trim() : "Cash";
        String description = f.size() > 4 ? f.get(4).trim() : "";
        boolean recurring = f.size() > 5 && isTrue(f.get(5));

        Expense e = new Expense(date, category, amount, payment, description, recurring);
        ExpenseValidator.validate(e);
        return e;
    }

    private static boolean isTrue(String s) {
        String v = s.trim().toLowerCase(Locale.ROOT);
        return v.equals("true") || v.equals("yes") || v.equals("1") || v.equals("y");
    }

    /** Splits a CSV line on commas, but not on commas inside "double quotes". */
    static List<String> splitCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');               // "" inside quotes = one "
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        String value = s.replaceAll("\\R", " ");
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
