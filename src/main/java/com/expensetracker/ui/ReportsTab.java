package com.expensetracker.ui;

import com.expensetracker.exception.DataAccessException;
import com.expensetracker.model.Category;
import com.expensetracker.model.Expense;
import com.expensetracker.service.ExpenseService;
import com.expensetracker.service.ReportService;
import com.expensetracker.service.ReportService.MonthlyReport;
import com.expensetracker.util.Formats;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.io.IOException;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** "Reports & Charts" tab: monthly summary, PieChart by category, BarChart by month, top-5 list, export. */
public class ReportsTab {

    private final ExpenseService service;
    private final ReportService reportService;
    private final Stage stage;
    private final Consumer<String> status;

    private final ScrollPane root = new ScrollPane();
    private final ComboBox<YearMonth> monthBox = new ComboBox<>();

    private final Label totalValue = new Label("-");
    private final Label countValue = new Label("-");
    private final Label averageValue = new Label("-");
    private final Label topCategoryValue = new Label("-");

    private final PieChart pieChart = new PieChart();
    private final CategoryAxis monthAxis = new CategoryAxis();
    private final NumberAxis amountAxis = new NumberAxis();
    private final BarChart<String, Number> barChart = new BarChart<>(monthAxis, amountAxis);

    private final ListView<String> categoryList = new ListView<>();
    private final ListView<String> topExpensesList = new ListView<>();

    private MonthlyReport currentReport;
    private boolean updatingMonths = false;

    public ReportsTab(ExpenseService service, Stage stage, Consumer<String> status) {
        this.service = service;
        this.reportService = new ReportService(service);
        this.stage = stage;
        this.status = status;
        buildLayout();
        refresh();
    }

    public Parent getRoot() {
        return root;
    }

    private void buildLayout() {
        Label title = new Label("Monthly Report");
        title.getStyleClass().add("section-title");

        monthBox.setPrefWidth(180);
        monthBox.setConverter(new StringConverter<YearMonth>() {
            @Override
            public String toString(YearMonth month) {
                return month == null ? "" : month.format(Formats.MONTH_LONG);
            }

            @Override
            public YearMonth fromString(String text) {
                return null;   // not editable
            }
        });
        monthBox.valueProperty().addListener((obs, oldMonth, newMonth) -> {
            if (!updatingMonths) {
                showMonth(newMonth);
            }
        });

        Button refreshBtn = new Button("Refresh");
        refreshBtn.setOnAction(event -> refresh());
        Button exportBtn = new Button("Export report (.txt)");
        exportBtn.getStyleClass().add("primary");
        exportBtn.setOnAction(event -> exportReport());

        HBox controls = new HBox(10, title, new Label("   Month:"), monthBox, refreshBtn, exportBtn);
        controls.setAlignment(Pos.CENTER_LEFT);

        HBox stats = new HBox(12,
                statCard("Total spent", totalValue),
                statCard("Transactions", countValue),
                statCard("Daily average", averageValue),
                statCard("Top category", topCategoryValue));

        pieChart.setAnimated(false);
        pieChart.setLabelsVisible(true);
        pieChart.setPrefHeight(400);
        pieChart.setTitle("Category-wise spending");

        barChart.setAnimated(false);
        monthAxis.setAnimated(false);
        amountAxis.setAnimated(false);
        monthAxis.setLabel("Month");
        amountAxis.setLabel("Amount (Rs.)");
        barChart.setLegendVisible(false);
        barChart.setTitle("Total spending per month");
        barChart.setPrefHeight(400);

        HBox charts = new HBox(12, card(pieChart), card(barChart));

        categoryList.setPrefHeight(230);
        topExpensesList.setPrefHeight(230);
        HBox lists = new HBox(12,
                card(new VBox(8, subTitle("Category-wise totals"), categoryList)),
                card(new VBox(8, subTitle("Top 5 expenses of the month"), topExpensesList)));

        VBox content = new VBox(14, controls, stats, charts, lists);
        content.setPadding(new Insets(14));
        root.setContent(content);
        root.setFitToWidth(true);
    }

    /** Reloads months and charts from the database. Called after any data change. */
    public void refresh() {
        try {
            Map<YearMonth, Double> monthlyTotals = service.getMonthlyTotals();   // oldest first
            List<YearMonth> months = new ArrayList<>(monthlyTotals.keySet());
            Collections.reverse(months);                                           // newest first

            YearMonth previous = monthBox.getValue();
            YearMonth toShow = (previous != null && months.contains(previous))
                    ? previous
                    : (months.isEmpty() ? null : months.get(0));

            updatingMonths = true;
            try {
                monthBox.getItems().setAll(months);
                monthBox.setValue(toShow);
            } finally {
                updatingMonths = false;
            }

            updateBarChart(monthlyTotals);
            showMonth(toShow);
        } catch (DataAccessException ex) {
            Dialogs.showError("Database error", ex.getMessage());
        }
    }

    private void updateBarChart(Map<YearMonth, Double> monthlyTotals) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Total");
        List<String> labels = new ArrayList<>();
        for (Map.Entry<YearMonth, Double> entry : monthlyTotals.entrySet()) {
            String label = entry.getKey().format(Formats.MONTH_SHORT);
            labels.add(label);
            series.getData().add(new XYChart.Data<>(label, entry.getValue()));
        }
        barChart.getData().clear();
        monthAxis.setCategories(FXCollections.observableArrayList(labels));
        barChart.getData().add(series);
    }

    private void showMonth(YearMonth month) {
        if (month == null) {
            currentReport = null;
            totalValue.setText("-");
            countValue.setText("-");
            averageValue.setText("-");
            topCategoryValue.setText("-");
            pieChart.getData().clear();
            pieChart.setTitle("No data yet");
            categoryList.getItems().clear();
            topExpensesList.getItems().clear();
            return;
        }
        try {
            MonthlyReport report = reportService.generate(month);
            currentReport = report;

            totalValue.setText(Formats.money(report.total()));
            countValue.setText(String.valueOf(report.count()));
            averageValue.setText(Formats.money(report.dailyAverage()) + " / day");
            topCategoryValue.setText(report.topCategory().map(Category::toString).orElse("-"));

            ObservableList<PieChart.Data> slices = FXCollections.observableArrayList();
            List<String> categoryLines = new ArrayList<>();
            for (Map.Entry<Category, Double> entry : report.categoryTotals().entrySet()) {
                String pct = Formats.percent(report.percentOf(entry.getKey()));
                slices.add(new PieChart.Data(entry.getKey() + " (" + pct + ")", entry.getValue()));
                categoryLines.add(entry.getKey() + "   -   " + Formats.money(entry.getValue()) + "   (" + pct + ")");
            }
            pieChart.setData(slices);
            pieChart.setTitle("Category-wise spending: " + month.format(Formats.MONTH_LONG));
            categoryList.getItems().setAll(categoryLines);

            List<String> topLines = new ArrayList<>();
            int rank = 1;
            for (Expense e : report.topExpenses()) {
                String description = (e.getDescription() == null || e.getDescription().isBlank())
                        ? "" : "   |   " + e.getDescription();
                topLines.add(rank + ".  " + e.getDate().format(Formats.DISPLAY_DATE) + "   |   " + e.getCategory()
                        + "   |   " + Formats.money(e.getAmount()) + description);
                rank++;
            }
            topExpensesList.getItems().setAll(topLines);
        } catch (DataAccessException ex) {
            Dialogs.showError("Database error", ex.getMessage());
        }
    }

    private void exportReport() {
        if (currentReport == null) {
            Dialogs.showWarning("No report", "There is no data to export yet.");
            return;
        }
        Path file = Dialogs.chooseSaveFile(stage, "Save monthly report", "Text files", "*.txt",
                "expense_report_" + currentReport.month() + ".txt");
        if (file == null) {
            return;
        }
        try {
            reportService.exportText(currentReport, file);
            status.accept("Report saved to " + file);
            Dialogs.showInfo("Report exported", "Monthly report saved to:\n" + file);
        } catch (IOException ex) {
            Dialogs.showError("Could not save the report", ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ small UI helpers

    private static Node statCard(String title, Label value) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("stat-title");
        value.getStyleClass().add("stat-value");
        VBox box = new VBox(4, titleLabel, value);
        box.getStyleClass().addAll("card", "stat-card");
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private static Node card(Node content) {
        VBox box = new VBox(content);
        VBox.setVgrow(content, Priority.ALWAYS);
        box.getStyleClass().add("card");
        box.setMaxWidth(Double.MAX_VALUE);
        box.setPrefWidth(500);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private static Label subTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("sub-title");
        return label;
    }
}
