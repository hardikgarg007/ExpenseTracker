package com.expensetracker.service;

import com.expensetracker.model.Category;
import com.expensetracker.model.Expense;
import com.expensetracker.util.Formats;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Builds the monthly report shown in the "Reports & Charts" tab and exported as a .txt file. */
public class ReportService {

    private final ExpenseService service;

    public ReportService(ExpenseService service) {
        this.service = service;
    }

    /** Immutable data holder (Java record) for one month's report. */
    public record MonthlyReport(YearMonth month,
                                double total,
                                int count,
                                double dailyAverage,
                                Map<Category, Double> categoryTotals,
                                Map<String, Double> paymentTotals,
                                List<Expense> topExpenses) {

        public Optional<Category> topCategory() {
            return categoryTotals.keySet().stream().findFirst();
        }

        public double percentOf(Category c) {
            return total == 0 ? 0 : categoryTotals.getOrDefault(c, 0.0) * 100.0 / total;
        }
    }

    public MonthlyReport generate(YearMonth month) {
        List<Expense> expenses = service.getExpensesForMonth(month);
        double total = expenses.stream().mapToDouble(Expense::getAmount).sum();

        // Category totals come from SQL (GROUP BY ... ORDER BY total DESC)
        Map<Category, Double> categoryTotals = service.getCategoryTotals(month);

        // Payment-method totals are calculated in Java with a HashMap, then sorted by value
        Map<String, Double> byPayment = new HashMap<>();
        for (Expense e : expenses) {
            byPayment.merge(e.getPaymentMethod(), e.getAmount(), Double::sum);
        }
        Map<String, Double> paymentTotals = new LinkedHashMap<>();
        byPayment.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(entry -> paymentTotals.put(entry.getKey(), entry.getValue()));

        // Top 5 expenses using a Comparator (highest amount first)
        List<Expense> sorted = new ArrayList<>(expenses);
        sorted.sort(Comparator.comparingDouble(Expense::getAmount).reversed());
        List<Expense> top = new ArrayList<>(sorted.subList(0, Math.min(5, sorted.size())));

        // Daily average: for the current month only count the days passed so far
        int days = month.equals(YearMonth.now()) ? LocalDate.now().getDayOfMonth() : month.lengthOfMonth();
        double dailyAverage = days == 0 ? 0 : total / days;

        return new MonthlyReport(month, total, expenses.size(), dailyAverage,
                Collections.unmodifiableMap(categoryTotals),
                Collections.unmodifiableMap(paymentTotals),
                Collections.unmodifiableList(top));
    }

    /** Plain-text version of the report (used for export). */
    public String toText(MonthlyReport r) {
        StringBuilder sb = new StringBuilder();
        String line = "=".repeat(64);
        sb.append(line).append('\n');
        sb.append("   MONTHLY EXPENSE REPORT - ").append(r.month().format(Formats.MONTH_LONG).toUpperCase()).append('\n');
        sb.append(line).append('\n');
        sb.append(String.format("Generated on   : %s%n", LocalDateTime.now().format(Formats.DATE_TIME)));
        sb.append(String.format("Total spent    : %s%n", Formats.money(r.total())));
        sb.append(String.format("Transactions   : %d%n", r.count()));
        sb.append(String.format("Daily average  : %s%n", Formats.money(r.dailyAverage())));
        sb.append(String.format("Top category   : %s%n", r.topCategory().map(Category::toString).orElse("-")));

        sb.append("\nCATEGORY-WISE BREAKDOWN\n").append("-".repeat(64)).append('\n');
        for (Map.Entry<Category, Double> e : r.categoryTotals().entrySet()) {
            sb.append(String.format("%-22s %18s %10s%n", e.getKey(), Formats.money(e.getValue()),
                    Formats.percent(r.percentOf(e.getKey()))));
        }

        sb.append("\nPAYMENT METHODS\n").append("-".repeat(64)).append('\n');
        for (Map.Entry<String, Double> e : r.paymentTotals().entrySet()) {
            sb.append(String.format("%-22s %18s%n", e.getKey(), Formats.money(e.getValue())));
        }

        sb.append("\nTOP 5 EXPENSES\n").append("-".repeat(64)).append('\n');
        int rank = 1;
        for (Expense e : r.topExpenses()) {
            sb.append(String.format("%d. %-12s %-18s %15s  %s%n", rank++,
                    e.getDate().format(Formats.DISPLAY_DATE), e.getCategory(),
                    Formats.money(e.getAmount()), e.getDescription() == null ? "" : e.getDescription()));
        }
        sb.append(line).append('\n');
        return sb.toString();
    }

    /** Writes the report to a text file using a character stream (PrintWriter). */
    public void exportText(MonthlyReport report, Path file) throws IOException {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            out.print(toText(report));
        }
    }
}
