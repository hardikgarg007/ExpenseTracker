package com.expensetracker.ui;

import com.expensetracker.db.DBConnection;
import com.expensetracker.exception.DataAccessException;
import com.expensetracker.exception.InvalidExpenseException;
import com.expensetracker.model.Expense;
import com.expensetracker.service.BackupService;
import com.expensetracker.service.CsvService;
import com.expensetracker.service.DatasetLoader;
import com.expensetracker.service.ExpenseService;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Logger;

/**
 * Main window layout (BorderPane):
 *   top    = MenuBar (File / Help)
 *   center = TabPane (Expenses, Reports & Charts)
 *   bottom = status bar
 */
public class MainView {

    private static final Logger LOG = Logger.getLogger(MainView.class.getName());
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Stage stage;
    private final ExpenseService service;
    private final CsvService csvService = new CsvService();
    private final BackupService backupService = new BackupService();

    private final BorderPane root = new BorderPane();
    private final Label statusLabel = new Label("Ready");
    private final ExpensesTab expensesTab;
    private final ReportsTab reportsTab;

    public MainView(Stage stage, ExpenseService service) {
        this.stage = stage;
        this.service = service;

        expensesTab = new ExpensesTab(service, this::onExpensesChanged, this::setStatus);
        reportsTab = new ReportsTab(service, stage, this::setStatus);

        Tab expenses = new Tab("Expenses", expensesTab.getRoot());
        Tab reports = new Tab("Reports & Charts", reportsTab.getRoot());
        expenses.setClosable(false);
        reports.setClosable(false);
        TabPane tabs = new TabPane(expenses, reports);
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == reports) {
                reportsTab.refresh();
            }
        });

        root.setTop(buildMenuBar());
        root.setCenter(tabs);
        root.setBottom(buildStatusBar());
        setStatus("Loaded " + service.countExpenses() + " expenses from the database");
    }

    public Parent getRoot() {
        return root;
    }

    private MenuBar buildMenuBar() {
        MenuItem importItem = new MenuItem("Import expenses from CSV...");
        importItem.setOnAction(e -> importCsv());
        MenuItem exportItem = new MenuItem("Export all expenses to CSV...");
        exportItem.setOnAction(e -> exportCsv());
        MenuItem backupItem = new MenuItem("Backup data (serialize to .ser)...");
        backupItem.setOnAction(e -> backup());
        MenuItem restoreItem = new MenuItem("Restore backup (.ser)...");
        restoreItem.setOnAction(e -> restore());
        MenuItem sampleItem = new MenuItem("Reload sample dataset");
        sampleItem.setOnAction(e -> reloadSampleData());
        MenuItem exitItem = new MenuItem("Exit");
        exitItem.setOnAction(e -> Platform.exit());

        Menu file = new Menu("File");
        file.getItems().addAll(importItem, exportItem, new SeparatorMenuItem(),
                backupItem, restoreItem, new SeparatorMenuItem(),
                sampleItem, new SeparatorMenuItem(), exitItem);

        MenuItem aboutItem = new MenuItem("About");
        aboutItem.setOnAction(e -> Dialogs.showInfo("About Expense Tracker",
                "Expense Tracker v1.0\n\n"
                + "Java mini project: JavaFX (UI) + JDBC with SQLite (DAO pattern).\n"
                + "Features: add / update / delete expenses, search and filters,\n"
                + "monthly reports with charts, CSV import/export, serialized backups.\n\n"
                + "Database: " + DBConnection.getUrl()));
        Menu help = new Menu("Help");
        help.getItems().add(aboutItem);

        return new MenuBar(file, help);
    }

    private HBox buildStatusBar() {
        Label dbLabel = new Label("Database: " + DBConnection.getUrl());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(10, statusLabel, spacer, dbLabel);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    private void setStatus(String message) {
        statusLabel.setText(LocalTime.now().format(TIME) + "   " + message);
        LOG.info(message);
    }

    /** Called by the Expenses tab after add / update / delete. */
    private void onExpensesChanged() {
        reportsTab.refresh();
    }

    /** Called after bulk changes (import, restore, sample data). */
    private void reloadEverything() {
        expensesTab.reload();
        reportsTab.refresh();
    }

    // ------------------------------------------------------------------ File menu actions

    private void importCsv() {
        Path file = Dialogs.chooseOpenFile(stage, "Import expenses from CSV", "CSV files", "*.csv");
        if (file == null) {
            return;
        }
        try {
            CsvService.ImportResult result = csvService.read(file);
            int saved = result.getExpenses().isEmpty() ? 0 : service.importExpenses(result.getExpenses());
            if (saved > 0) {
                reloadEverything();
            }
            setStatus("Imported " + saved + " expenses from " + file.getFileName());

            StringBuilder message = new StringBuilder("Imported " + saved + " expense(s) from " + file.getFileName() + ".");
            List<String> errors = result.getErrors();
            if (errors.isEmpty()) {
                Dialogs.showInfo("Import complete", message.toString());
            } else {
                errors.forEach(err -> LOG.warning("CSV import - " + err));
                message.append("\n\nSkipped ").append(errors.size()).append(" invalid line(s):\n");
                errors.stream().limit(8).forEach(err -> message.append("- ").append(err).append('\n'));
                if (errors.size() > 8) {
                    message.append("... full list in logs/app.log");
                }
                Dialogs.showWarning("Import finished with some errors", message.toString());
            }
        } catch (IOException ex) {
            Dialogs.showError("Could not read the file", ex.getMessage());
        } catch (InvalidExpenseException | DataAccessException ex) {
            Dialogs.showError("Import failed", ex.getMessage());
        }
    }

    private void exportCsv() {
        Path file = Dialogs.chooseSaveFile(stage, "Export expenses to CSV", "CSV files", "*.csv", "expenses_export.csv");
        if (file == null) {
            return;
        }
        try {
            List<Expense> all = service.getAllExpenses();
            csvService.write(all, file);
            setStatus("Exported " + all.size() + " expenses to " + file);
            Dialogs.showInfo("Export complete", "Saved " + all.size() + " expenses to:\n" + file);
        } catch (IOException | DataAccessException ex) {
            Dialogs.showError("Export failed", ex.getMessage());
        }
    }

    private void backup() {
        Path file = Dialogs.chooseSaveFile(stage, "Backup expenses", "Backup files", "*.ser", "expenses_backup.ser");
        if (file == null) {
            return;
        }
        try {
            List<Expense> all = service.getAllExpenses();
            backupService.save(all, file);
            setStatus("Backup saved (" + all.size() + " expenses)");
            Dialogs.showInfo("Backup complete", "Serialized " + all.size() + " expenses to:\n" + file);
        } catch (IOException | DataAccessException ex) {
            Dialogs.showError("Backup failed", ex.getMessage());
        }
    }

    private void restore() {
        Path file = Dialogs.chooseOpenFile(stage, "Restore backup", "Backup files", "*.ser");
        if (file == null) {
            return;
        }
        if (!Dialogs.confirm("Restore backup",
                "This will REPLACE all current expenses with the data in the backup file.\n\nContinue?")) {
            return;
        }
        try {
            List<Expense> restored = backupService.load(file);
            service.replaceAll(restored);
            reloadEverything();
            setStatus("Restored " + restored.size() + " expenses from backup");
            Dialogs.showInfo("Restore complete", "Restored " + restored.size() + " expenses.");
        } catch (IOException | ClassNotFoundException ex) {
            Dialogs.showError("Not a valid backup file", ex.getMessage());
        } catch (InvalidExpenseException | DataAccessException ex) {
            Dialogs.showError("Restore failed", ex.getMessage());
        }
    }

    private void reloadSampleData() {
        if (!Dialogs.confirm("Reload sample dataset",
                "This will DELETE all current expenses and load the sample dataset again.\n\nContinue?")) {
            return;
        }
        try {
            int loaded = DatasetLoader.loadSampleData(service);
            reloadEverything();
            setStatus("Loaded " + loaded + " sample expenses");
        } catch (IOException | InvalidExpenseException | DataAccessException ex) {
            Dialogs.showError("Could not load sample data", ex.getMessage());
        }
    }
}
