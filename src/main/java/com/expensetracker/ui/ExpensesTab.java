package com.expensetracker.ui;

import com.expensetracker.exception.DataAccessException;
import com.expensetracker.exception.InvalidExpenseException;
import com.expensetracker.model.Category;
import com.expensetracker.model.Expense;
import com.expensetracker.service.ExpenseService;
import com.expensetracker.service.ExpenseValidator;
import com.expensetracker.util.Formats;

import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * "Expenses" tab: a form on the left (add / update / delete) and a searchable, sortable TableView on the right.
 */
public class ExpensesTab {

    private static final String ALL_CATEGORIES = "All categories";
    private static final String ALL_MONTHS = "All months";

    private final ExpenseService service;
    private final Runnable onDataChanged;
    private final Consumer<String> status;

    private final BorderPane root = new BorderPane();

    // Data: master list from the DB -> FilteredList (search/filters) -> SortedList (column sorting) -> TableView
    private final ObservableList<Expense> masterData = FXCollections.observableArrayList();
    private final FilteredList<Expense> filteredData = new FilteredList<>(masterData, e -> true);
    private final TableView<Expense> table = new TableView<>();

    // Form controls
    private final Label formTitle = new Label("Add New Expense");
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final ComboBox<Category> categoryBox = new ComboBox<>(FXCollections.observableArrayList(Category.values()));
    private final TextField amountField = new TextField();
    private final ComboBox<String> paymentBox = new ComboBox<>(FXCollections.observableArrayList(Expense.PAYMENT_METHODS));
    private final TextArea descriptionArea = new TextArea();
    private final CheckBox recurringCheck = new CheckBox("Recurring every month");

    // Filter controls
    private final TextField searchField = new TextField();
    private final ComboBox<String> categoryFilter = new ComboBox<>();
    private final ComboBox<String> monthFilter = new ComboBox<>();
    private final Label summaryLabel = new Label();

    public ExpensesTab(ExpenseService service, Runnable onDataChanged, Consumer<String> status) {
        this.service = service;
        this.onDataChanged = onDataChanged;
        this.status = status;

        root.setLeft(buildForm());
        root.setCenter(buildTablePanel());
        reload();
    }

    public Parent getRoot() {
        return root;
    }

    /** Reloads all rows from the database (SELECT) and re-applies the filters. */
    public void reload() {
        try {
            masterData.setAll(service.getAllExpenses());
            refreshMonthFilter();
            applyFilters();
        } catch (DataAccessException ex) {
            Dialogs.showError("Database error", ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ layout

    private Node buildForm() {
        formTitle.getStyleClass().add("section-title");

        // Input validation directly in the controls
        datePicker.setEditable(false);
        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisable(empty || item.isAfter(LocalDate.now()));   // future dates cannot be picked
            }
        });
        categoryBox.setPromptText("Select category");
        amountField.setPromptText("e.g. 250 or 99.50");
        // only digits with up to 2 decimal places can be typed
        amountField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().matches("\\d{0,7}(\\.\\d{0,2})?") ? change : null));
        paymentBox.setValue("UPI");
        descriptionArea.setPromptText("What was it for? (optional)");
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setWrapText(true);
        for (Control c : List.<Control>of(datePicker, categoryBox, amountField, paymentBox, descriptionArea)) {
            c.setMaxWidth(Double.MAX_VALUE);
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);
        ColumnConstraints labelColumn = new ColumnConstraints();
        labelColumn.setMinWidth(105);
        ColumnConstraints fieldColumn = new ColumnConstraints();
        fieldColumn.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().add(labelColumn);
        grid.getColumnConstraints().add(fieldColumn);

        grid.addRow(0, new Label("Date *"), datePicker);
        grid.addRow(1, new Label("Category *"), categoryBox);
        grid.addRow(2, new Label("Amount (Rs.) *"), amountField);
        grid.addRow(3, new Label("Payment *"), paymentBox);
        grid.addRow(4, new Label("Description"), descriptionArea);
        grid.add(recurringCheck, 1, 5);

        Button addBtn = new Button("Add");
        addBtn.getStyleClass().add("primary");
        Button updateBtn = new Button("Update");
        Button deleteBtn = new Button("Delete");
        deleteBtn.getStyleClass().add("danger");
        Button clearBtn = new Button("Clear");

        // Update/Delete only make sense when a row is selected
        updateBtn.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        deleteBtn.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        // Event handlers
        addBtn.setOnAction(event -> handleAdd());
        updateBtn.setOnAction(event -> handleUpdate());
        deleteBtn.setOnAction(event -> handleDelete());
        clearBtn.setOnAction(event -> clearForm());

        HBox buttons = new HBox(8, addBtn, updateBtn, deleteBtn, clearBtn);
        Label hint = new Label("Tip: click a row in the table to edit or delete it.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);

        VBox panel = new VBox(14, formTitle, grid, buttons, hint);
        panel.getStyleClass().add("card");
        panel.setPrefWidth(370);
        BorderPane.setMargin(panel, new Insets(12, 6, 12, 12));
        return panel;
    }

    private Node buildTablePanel() {
        searchField.setPromptText("Search description, category or payment...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.textProperty().addListener((obs, oldText, newText) -> applyFilters());

        categoryFilter.getItems().add(ALL_CATEGORIES);
        for (Category c : Category.values()) {
            categoryFilter.getItems().add(c.toString());
        }
        categoryFilter.setValue(ALL_CATEGORIES);
        categoryFilter.valueProperty().addListener((obs, oldValue, newValue) -> applyFilters());
        monthFilter.valueProperty().addListener((obs, oldValue, newValue) -> applyFilters());

        Button resetBtn = new Button("Reset filters");
        resetBtn.setOnAction(event -> {
            searchField.clear();
            categoryFilter.setValue(ALL_CATEGORIES);
            monthFilter.setValue(ALL_MONTHS);
        });

        HBox filters = new HBox(10, searchField, categoryFilter, monthFilter, resetBtn);
        filters.setAlignment(Pos.CENTER_LEFT);

        buildColumns();
        SortedList<Expense> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sortedData);
        table.setPlaceholder(new Label("No expenses to show. Add one, or use File > Reload sample dataset."));
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, selected) -> {
            if (selected != null) {
                fillForm(selected);
            }
        });

        Label title = new Label("All Expenses");
        title.getStyleClass().add("section-title");
        summaryLabel.getStyleClass().add("summary-label");

        VBox panel = new VBox(10, title, filters, table, summaryLabel);
        VBox.setVgrow(table, Priority.ALWAYS);
        panel.getStyleClass().add("card");
        BorderPane.setMargin(panel, new Insets(12, 12, 12, 6));
        return panel;
    }

    @SuppressWarnings("deprecation")
    private void buildColumns() {
        TableColumn<Expense, Number> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getId()));
        idCol.setPrefWidth(55);

        TableColumn<Expense, LocalDate> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDate()));
        dateCol.setCellFactory(col -> new TableCell<Expense, LocalDate>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(Formats.DISPLAY_DATE));
            }
        });
        dateCol.setPrefWidth(110);

        TableColumn<Expense, String> categoryCol = new TableColumn<>("Category");
        categoryCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory().toString()));
        categoryCol.setPrefWidth(130);

        TableColumn<Expense, Number> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getAmount()));
        amountCol.setCellFactory(col -> new TableCell<Expense, Number>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : Formats.money(item.doubleValue()));
            }
        });
        amountCol.setStyle("-fx-alignment: CENTER-RIGHT;");
        amountCol.setPrefWidth(115);

        TableColumn<Expense, String> paymentCol = new TableColumn<>("Payment");
        paymentCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPaymentMethod()));
        paymentCol.setPrefWidth(100);

        TableColumn<Expense, String> recurringCol = new TableColumn<>("Recurring");
        recurringCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isRecurring() ? "Yes" : ""));
        recurringCol.setStyle("-fx-alignment: CENTER;");
        recurringCol.setPrefWidth(80);

        TableColumn<Expense, String> descriptionCol = new TableColumn<>("Description");
        descriptionCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));
        descriptionCol.setPrefWidth(240);

        table.getColumns().setAll(List.<TableColumn<Expense, ?>>of(
                idCol, dateCol, categoryCol, amountCol, paymentCol, recurringCol, descriptionCol));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    // ------------------------------------------------------------------ event handlers

    private void handleAdd() {
        try {
            Expense saved = service.addExpense(readForm());
            afterChange("Expense #" + saved.getId() + " added (" + Formats.money(saved.getAmount()) + ")");
        } catch (InvalidExpenseException ex) {
            Dialogs.showWarning("Please check the form", ex.getMessage());
        } catch (DataAccessException ex) {
            Dialogs.showError("Database error", ex.getMessage());
        }
    }

    private void handleUpdate() {
        Expense selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.showWarning("Nothing selected", "Select an expense in the table first.");
            return;
        }
        try {
            Expense edited = readForm();
            edited.setId(selected.getId());
            service.updateExpense(edited);
            afterChange("Expense #" + edited.getId() + " updated");
        } catch (InvalidExpenseException ex) {
            Dialogs.showWarning("Please check the form", ex.getMessage());
        } catch (DataAccessException ex) {
            Dialogs.showError("Database error", ex.getMessage());
        }
    }

    private void handleDelete() {
        Expense selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        boolean sure = Dialogs.confirm("Delete expense",
                "Delete expense #" + selected.getId() + "?\n\n"
                + selected.getDate().format(Formats.DISPLAY_DATE) + "  |  " + selected.getCategory()
                + "  |  " + Formats.money(selected.getAmount())
                + "\n\nThis cannot be undone.");
        if (!sure) {
            return;
        }
        try {
            if (service.deleteExpense(selected.getId())) {
                afterChange("Expense #" + selected.getId() + " deleted");
            } else {
                Dialogs.showWarning("Not found", "That expense was already deleted.");
                reload();
            }
        } catch (DataAccessException ex) {
            Dialogs.showError("Database error", ex.getMessage());
        }
    }

    private void afterChange(String message) {
        reload();
        clearForm();
        status.accept(message);
        onDataChanged.run();
    }

    // ------------------------------------------------------------------ form helpers

    private Expense readForm() throws InvalidExpenseException {
        Expense e = new Expense();
        e.setDate(datePicker.getValue());
        e.setCategory(categoryBox.getValue());
        e.setAmount(ExpenseValidator.parseAmount(amountField.getText()));
        e.setPaymentMethod(paymentBox.getValue());
        e.setDescription(descriptionArea.getText() == null ? "" : descriptionArea.getText().trim());
        e.setRecurring(recurringCheck.isSelected());
        return e;
    }

    private void fillForm(Expense e) {
        formTitle.setText("Edit Expense #" + e.getId());
        datePicker.setValue(e.getDate());
        categoryBox.setValue(e.getCategory());
        amountField.setText(String.format(Locale.US, "%.2f", e.getAmount()));
        paymentBox.setValue(e.getPaymentMethod());
        descriptionArea.setText(e.getDescription() == null ? "" : e.getDescription());
        recurringCheck.setSelected(e.isRecurring());
    }

    private void clearForm() {
        table.getSelectionModel().clearSelection();
        formTitle.setText("Add New Expense");
        datePicker.setValue(LocalDate.now());
        categoryBox.setValue(null);
        amountField.clear();
        paymentBox.setValue("UPI");
        descriptionArea.clear();
        recurringCheck.setSelected(false);
    }

    // ------------------------------------------------------------------ filtering

    private void refreshMonthFilter() {
        String previous = monthFilter.getValue();
        TreeSet<String> months = new TreeSet<>(Comparator.reverseOrder());   // newest month first
        for (Expense e : masterData) {
            months.add(YearMonth.from(e.getDate()).toString());
        }
        List<String> items = new ArrayList<>();
        items.add(ALL_MONTHS);
        items.addAll(months);
        monthFilter.getItems().setAll(items);
        monthFilter.setValue(items.contains(previous) ? previous : ALL_MONTHS);
    }

    private void applyFilters() {
        String text = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String category = categoryFilter.getValue();
        String month = monthFilter.getValue();

        filteredData.setPredicate(e -> {
            boolean textOk = text.isEmpty()
                    || (e.getDescription() != null && e.getDescription().toLowerCase(Locale.ROOT).contains(text))
                    || e.getCategory().toString().toLowerCase(Locale.ROOT).contains(text)
                    || (e.getPaymentMethod() != null && e.getPaymentMethod().toLowerCase(Locale.ROOT).contains(text));
            boolean categoryOk = category == null || ALL_CATEGORIES.equals(category)
                    || e.getCategory().toString().equals(category);
            boolean monthOk = month == null || ALL_MONTHS.equals(month)
                    || YearMonth.from(e.getDate()).toString().equals(month);
            return textOk && categoryOk && monthOk;
        });
        updateSummary();
    }

    private void updateSummary() {
        double total = filteredData.stream().mapToDouble(Expense::getAmount).sum();
        summaryLabel.setText("Showing " + filteredData.size() + " of " + masterData.size()
                + " expenses   |   Total: " + Formats.money(total));
    }
}
