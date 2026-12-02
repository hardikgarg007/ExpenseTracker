# Expense Tracker: Java Mini Project (JavaFX + JDBC + SQLite)

A desktop application to record daily expenses, search and filter them, and see
monthly reports with charts. The data is stored in a SQLite database through JDBC,
using the DAO pattern.

---

## 1. How to run it in VS Code (about 5 minutes the first time)

**You need:**
1. **JDK 17 or newer.** Check by opening a terminal and running `java -version`.
   If it's missing, install *Eclipse Temurin JDK 21* (adoptium.net) and restart VS Code.
2. **The "Extension Pack for Java" extension in VS Code** (by Microsoft). VS Code will also
   suggest it when you open this folder.
3. **Internet the first time.** VS Code downloads JavaFX and the SQLite driver automatically from `pom.xml`.

**Steps:**
1. Unzip the project, then in VS Code use **File → Open Folder...** and pick the `ExpenseTracker` folder
   (the folder that contains `pom.xml`).
2. Wait until the status bar at the bottom shows **"Java: Ready"** (the first time takes 1–3 minutes
   while it downloads the libraries).
3. Press **F5**, or go to *Run and Debug* and pick **"Run Expense Tracker"**.
   You can also open `src/main/java/com/expensetracker/Launcher.java` and click **Run** above `main`.
4. The window opens, already filled with **139 sample expenses** (Aug–Nov 2026).

> Always run **`Launcher`**, not `MainApp`. Running `MainApp` directly gives
> "JavaFX runtime components are missing".

**Other ways to run it**
- With Maven installed: `mvn clean javafx:run` (or double-click `run.bat` on Windows).
- In IntelliJ: *Open* the folder, let Maven import, then run `Launcher`.

**To reset the data:** close the app and delete `expense_tracker.db`, or use *File → Reload sample dataset*.

---

## 2. Features

| Feature | Where |
|---|---|
| Add / update / delete expenses (CRUD) | *Expenses* tab, form on the left |
| Input validation (amount must be > 0, no future dates, category required, ...) | Form plus `ExpenseValidator` |
| Search, category filter, month filter, column sorting | *Expenses* tab, above the table |
| Running total of the visible rows | Below the table |
| Monthly report: total, count, daily average, top category | *Reports & Charts* tab |
| Pie chart (category-wise) and bar chart (month-wise) | *Reports & Charts* tab |
| Top 5 expenses of the month | *Reports & Charts* tab |
| Export the monthly report to a `.txt` file | *Reports & Charts → Export report* |
| Import expenses from CSV (bad rows skipped and reported) | *File → Import expenses from CSV* |
| Export all expenses to CSV | *File → Export all expenses to CSV* |
| Backup / restore using object serialization (`.ser`) | *File → Backup / Restore* |
| Logging to the console and `logs/app.log` | `java.util.logging` |

**Demo for the viva:** use *File → Import expenses from CSV* and pick `data/december_expenses_with_errors.csv`.
Four good rows are imported, and five bad rows (invalid date, unknown category, negative amount,
text instead of a number, future date) are skipped with a clear message. This shows the exception handling.

---

## 3. Project structure

```
ExpenseTracker/
├── pom.xml                         Maven build: JavaFX + sqlite-jdbc dependencies
├── run.bat                         Optional: run with Maven on Windows
├── .vscode/launch.json             "Run Expense Tracker" configuration (F5)
├── data/
│   ├── sample_expenses.csv         Sample dataset (139 rows)
│   └── december_expenses_with_errors.csv   For the import / error-handling demo
├── database/schema.sql             Table definition (SQLite + MySQL version)
└── src/main/
    ├── resources/
    │   ├── db.properties           Database URL/driver (configuration file)
    │   ├── sample_expenses.csv     Loaded automatically on first run
    │   └── styles.css              JavaFX CSS
    └── java/com/expensetracker/
        ├── Launcher.java           main(): start here
        ├── MainApp.java            JavaFX Application: init() / start() / stop()
        ├── model/                  Expense (Serializable), Category (enum)
        ├── exception/              InvalidExpenseException (checked), DataAccessException (unchecked)
        ├── db/DBConnection.java    JDBC connection + table creation
        ├── dao/                    ExpenseDAO (interface) + ExpenseDAOImpl (JDBC/SQL)
        ├── service/                ExpenseService, ExpenseValidator, CsvService,
        │                           BackupService, ReportService, DatasetLoader
        ├── ui/                     MainView, ExpensesTab, ReportsTab, Dialogs
        └── util/                   AppLogger, Formats
```

**Layers:** `UI (JavaFX)` → `Service (validation, logic)` → `DAO (JDBC/SQL)` → `SQLite database`

---

## 4. Syllabus coverage

| Unit | Where it is used |
|---|---|
| **1. Java foundations / OOP** | Packages, classes, interface (`ExpenseDAO`), enum (`Category`), encapsulation (private fields + getters/setters), static vs instance members, Maven build tool |
| **2. Exceptions, collections, generics** | Custom checked + unchecked exceptions, exception chaining, multi-catch, try-with-resources; `ArrayList`, `HashMap`, `LinkedHashMap`, `TreeMap`, `TreeSet`, `Comparator`, `Optional`, `LocalDate` / `YearMonth`, generics everywhere |
| **3. File handling, persistence, logging** | CSV read/write with character streams (`BufferedReader` / `BufferedWriter`), report export (`PrintWriter`), backup with byte streams and serialization (`ObjectOutputStream` / `ObjectInputStream`), `java.util.logging`, `db.properties` configuration file |
| **4. JDBC** | `DriverManager`, `Connection`, `PreparedStatement`, `ResultSet`, INSERT / UPDATE / DELETE / SELECT, `GROUP BY` reports, batch insert, transactions (`setAutoCommit(false)`, `commit`, `rollback`), DAO pattern |
| **5. JavaFX** | Lifecycle (`init` / `start` / `stop`), Stage / Scene / scene graph, `BorderPane`, `GridPane`, `HBox`, `VBox`; `Label`, `TextField`, `TextArea`, `ComboBox`, `CheckBox`, `DatePicker`, `Button`, `TableView`, `ListView`, `TabPane`, `MenuBar`; `PieChart`, `BarChart`; event handlers and listeners; `Alert` dialogs; `FileChooser`; CSS styling |

---

## 5. Troubleshooting

| Problem | Fix |
|---|---|
| "JavaFX runtime components are missing" | Run `Launcher`, not `MainApp` |
| Red errors in VS Code right after opening | Wait for "Java: Ready". If they're still there, open the Command Palette (Ctrl+Shift+P) and run **"Java: Clean Java Language Server Workspace"** |
| `release version 17 not supported` | Your JDK is older than 17. Install JDK 17 or 21 |
| `SLF4J: No SLF4J providers were found` | This is only a warning from the SQLite driver and can be ignored |
| You want MySQL instead of SQLite | Follow the comments in `src/main/resources/db.properties` |
