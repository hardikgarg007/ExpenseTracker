# Viva Notes: Expense Tracker

## Explain the project in 30 seconds
"It's a desktop Expense Tracker built with JavaFX for the UI and JDBC with a SQLite database.
The user can add, edit, delete and search expenses. The Reports tab shows a monthly summary
with a pie chart by category and a bar chart by month. Data can be imported from and exported to CSV,
backed up using object serialization, and every action is logged. The code follows a layered
design: UI → Service → DAO → Database."

## What happens when I click "Add"?  (walk through the code)
1. `ExpensesTab.handleAdd()` is the event handler of the Add button.
2. `readForm()` reads the controls and builds an `Expense` object.
   `ExpenseValidator.parseAmount()` turns `NumberFormatException` into our own `InvalidExpenseException`.
3. `ExpenseService.addExpense()` validates the data (`ExpenseValidator.validate()`): no future date,
   amount > 0, category selected, and so on. Any problem throws `InvalidExpenseException`.
4. `ExpenseDAOImpl.add()` opens a `Connection`, fills the `PreparedStatement`
   `INSERT INTO expenses (...) VALUES (?, ?, ?, ?, ?, ?)`, runs `executeUpdate()` and reads the generated id.
5. Back in the UI, `afterChange()` reloads the table, clears the form, updates the status bar
   and refreshes the charts.
6. Any error is shown in an `Alert` dialog (WARNING for bad input, ERROR for database problems).

## Likely questions

**Q1. What is JDBC? What are the steps?**
JDBC is Java's standard API for talking to relational databases. The steps are:
(1) load the driver (`Class.forName("org.sqlite.JDBC")`), (2) get a `Connection` from `DriverManager`,
(3) create a `PreparedStatement`, (4) execute it (`executeQuery` / `executeUpdate`),
(5) process the `ResultSet`, (6) close everything (we use try-with-resources).
See `DBConnection` and `ExpenseDAOImpl`.

**Q2. JDBC architecture?**
Application → JDBC API (`java.sql`) → DriverManager → JDBC driver (sqlite-jdbc, a Type 4 pure-Java driver) → database.

**Q3. Statement vs PreparedStatement?**
`PreparedStatement` is precompiled and uses `?` placeholders. Values are sent separately from the SQL,
so it **prevents SQL injection**, and it's faster when the same query is run many times. We use it everywhere.

**Q4. What is the DAO pattern? Why use it?**
DAO (Data Access Object) keeps all SQL in one place (`ExpenseDAOImpl`) behind an interface (`ExpenseDAO`).
The UI and services don't know about SQL. Switching to MySQL means changing only the DAO / config,
and the service layer can be tested with a fake DAO.

**Q5. Where did you use transactions?**
In `addAll()` (CSV import) and `replaceAll()` (restore / sample data). We call `setAutoCommit(false)`,
insert all rows with `addBatch()` / `executeBatch()`, then `commit()`. If anything fails we call `rollback()`,
so either all rows are saved or none (atomicity).

**Q6. Why SQLite? Can it use MySQL?**
SQLite needs no server: the database is one file (`expense_tracker.db`), so the project runs on any machine.
Because the URL and driver are read from `db.properties`, switching to MySQL means changing that file,
adding the MySQL connector dependency and creating the table from `database/schema.sql`.

**Q7. Checked vs unchecked exception? Which custom exceptions did you make?**
Checked exceptions (subclasses of `Exception`) must be caught or declared: `InvalidExpenseException`
is used for bad user input, which is an expected, recoverable situation.
Unchecked exceptions (subclasses of `RuntimeException`) don't have to be declared:
`DataAccessException` wraps `SQLException` so the UI doesn't depend on JDBC.
We also use exception chaining (`new InvalidExpenseException(msg, cause)`), multi-catch
(`catch (IOException | DataAccessException ex)`) and try-with-resources.

**Q8. Which collections did you use and why?**
- `ArrayList`: lists of expenses returned by the DAO.
- `HashMap`: payment-method totals in `ReportService` (`merge()` for summing).
- `LinkedHashMap`: category totals, keeping the sorted order coming from SQL.
- `TreeMap`: month → total, automatically sorted by month for the bar chart.
- `TreeSet` with `Comparator.reverseOrder()`: list of months, newest first, for the filter.
- `ObservableList` → `FilteredList` → `SortedList`: JavaFX collections behind the table
  (live search and column sorting).
- `Comparator.comparingDouble(Expense::getAmount).reversed()`: top 5 expenses.
- `Optional<Expense> findById()`: avoids returning null.

**Q9. Where are generics used?**
`List<Expense>`, `Map<Category, Double>`, `TableView<Expense>`, `TableColumn<Expense, LocalDate>`,
`ComboBox<YearMonth>`, `Optional<Expense>`. Generics give compile-time type safety and remove casts.

**Q10. Byte streams vs character streams?**
Byte streams (`InputStream` / `OutputStream`) handle raw bytes; we use them for the serialized backup.
Character streams (`Reader` / `Writer`) handle text with an encoding (UTF-8); we use them for CSV files and the report.

**Q11. What is serialization? What is serialVersionUID?**
Serialization converts an object into bytes (`ObjectOutputStream.writeObject`) so it can be saved to a file.
Deserialization rebuilds it (`ObjectInputStream.readObject`). The class must implement `Serializable`.
`serialVersionUID` is a version number; if it doesn't match when reading, deserialization fails
with `InvalidClassException`.

**Q12. How is logging done?**
With `java.util.logging`. `AppLogger.setup()` adds a `FileHandler` writing to `logs/app.log`.
Each class has `private static final Logger LOG = Logger.getLogger(X.class.getName());`.
Levels used: INFO (normal actions), WARNING (bad CSV rows, rollbacks), SEVERE (startup failure).

**Q13. JavaFX application lifecycle?**
`launch()` → constructor → `init()` (runs on a background launcher thread; we prepare the database there
and must not create UI) → `start(Stage)` (runs on the JavaFX Application Thread; we build the UI) →
the app runs → `stop()` (when the window is closed; we log it).

**Q14. Stage, Scene, scene graph?**
`Stage` is the window. `Scene` is the content inside the window. The scene graph is the tree of `Node`s:
`BorderPane` (root) → `MenuBar`, `TabPane`, status bar → `VBox` / `GridPane` → controls.

**Q15. Why is there a separate Launcher class?**
When JavaFX is on the classpath (not the module path), starting a class that extends `Application`
directly fails with "JavaFX runtime components are missing". Starting from a plain class that calls
`Application.launch(MainApp.class)` avoids that.

**Q16. How does event handling work?**
Buttons use `setOnAction(event -> handleAdd())`, which is a lambda implementing `EventHandler<ActionEvent>`.
Listeners such as `searchField.textProperty().addListener(...)` run whenever the text changes,
and that re-filters the table. `updateBtn.disableProperty().bind(...isNull())` is a binding:
Update stays disabled while no row is selected.

**Q17. How is input validated?**
At two levels: (1) the controls themselves: a `TextFormatter` only allows numbers with up to 2 decimals
in the amount field, and the `DatePicker` disables future dates; (2) `ExpenseValidator` in the service layer,
which is also used for CSV rows. Errors are shown with `Alert` dialogs.

**Q18. Swing vs JavaFX?**
JavaFX is the newer toolkit: it supports CSS styling, FXML, built-in charts, properties and bindings,
and hardware-accelerated graphics. Swing is older and still maintained, but new desktop apps use JavaFX.
Since Java 11, JavaFX ships separately as OpenJFX, which is why we add it as a Maven dependency.

**Q19. What is Maven doing here?**
`pom.xml` declares dependencies (JavaFX, sqlite-jdbc), and Maven downloads them automatically.
It also sets the Java version (17) and the main class for `mvn javafx:run`.

**Q20. How are the charts filled?**
The bar chart uses `SELECT substr(expense_date,1,7) AS month, SUM(amount) ... GROUP BY month`.
The pie chart uses `SELECT category, SUM(amount) ... WHERE expense_date BETWEEN ? AND ? GROUP BY category`.
Each result row becomes a `PieChart.Data` slice or an `XYChart.Data` bar.

## Possible future improvements (if asked)
Monthly budgets with alerts, user login, multiple currencies, a recurring-expense auto-generator,
and exporting reports as PDF.
