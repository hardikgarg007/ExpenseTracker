package com.expensetracker.dao;

import com.expensetracker.db.DBConnection;
import com.expensetracker.exception.DataAccessException;
import com.expensetracker.model.Category;
import com.expensetracker.model.Expense;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * JDBC implementation of ExpenseDAO.
 * - Every query uses PreparedStatement (parameters with ?) which prevents SQL injection.
 * - Every Connection/Statement/ResultSet is closed automatically with try-with-resources.
 * - Bulk operations (addAll, replaceAll) use a manual transaction: commit or rollback.
 */
public class ExpenseDAOImpl implements ExpenseDAO {

    private static final Logger LOG = Logger.getLogger(ExpenseDAOImpl.class.getName());

    private static final String INSERT =
            "INSERT INTO expenses (expense_date, category, amount, payment_method, description, recurring) "
            + "VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE =
            "UPDATE expenses SET expense_date = ?, category = ?, amount = ?, payment_method = ?, "
            + "description = ?, recurring = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM expenses WHERE id = ?";
    private static final String DELETE_ALL = "DELETE FROM expenses";
    private static final String SELECT_ALL = "SELECT * FROM expenses ORDER BY expense_date DESC, id DESC";
    private static final String SELECT_BY_ID = "SELECT * FROM expenses WHERE id = ?";
    private static final String SELECT_BETWEEN =
            "SELECT * FROM expenses WHERE expense_date BETWEEN ? AND ? ORDER BY expense_date DESC, id DESC";
    private static final String CATEGORY_TOTALS =
            "SELECT category, SUM(amount) AS total FROM expenses WHERE expense_date BETWEEN ? AND ? "
            + "GROUP BY category ORDER BY total DESC";
    private static final String MONTHLY_TOTALS =
            "SELECT substr(expense_date, 1, 7) AS month, SUM(amount) AS total FROM expenses "
            + "GROUP BY month ORDER BY month";
    private static final String COUNT = "SELECT COUNT(*) FROM expenses";

    // ------------------------------------------------------------------ CREATE

    @Override
    public Expense add(Expense expense) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, expense);
            ps.executeUpdate();
            expense.setId(fetchGeneratedId(con, ps));
            LOG.info("Inserted expense id=" + expense.getId());
            return expense;
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the expense: " + e.getMessage(), e);
        }
    }

    @Override
    public int addAll(List<Expense> expenses) {
        if (expenses.isEmpty()) {
            return 0;
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);              // start transaction
            try {
                int inserted = insertBatch(con, expenses);
                con.commit();                      // all rows saved together
                LOG.info("Transaction committed: inserted " + inserted + " expenses");
                return inserted;
            } catch (SQLException e) {
                con.rollback();                    // nothing is saved if any row fails
                LOG.warning("Transaction rolled back: " + e.getMessage());
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Import failed, no records were saved (transaction rolled back): "
                    + e.getMessage(), e);
        }
    }

    @Override
    public void replaceAll(List<Expense> expenses) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (Statement st = con.createStatement()) {
                st.executeUpdate(DELETE_ALL);
                int inserted = insertBatch(con, expenses);
                con.commit();
                LOG.info("Transaction committed: replaced all data with " + inserted + " expenses");
            } catch (SQLException e) {
                con.rollback();
                LOG.warning("Transaction rolled back: " + e.getMessage());
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not replace the data (old data kept): " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ READ

    @Override
    public Optional<Expense> findById(int id) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read expense " + id + ": " + e.getMessage(), e);
        }
    }

    @Override
    public List<Expense> findAll() {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            List<Expense> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load expenses: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Expense> findByMonth(YearMonth month) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_BETWEEN)) {
            ps.setString(1, month.atDay(1).toString());
            ps.setString(2, month.atEndOfMonth().toString());
            try (ResultSet rs = ps.executeQuery()) {
                List<Expense> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load expenses for " + month + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Map<Category, Double> getCategoryTotals(YearMonth month) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(CATEGORY_TOTALS)) {
            ps.setString(1, month.atDay(1).toString());
            ps.setString(2, month.atEndOfMonth().toString());
            try (ResultSet rs = ps.executeQuery()) {
                Map<Category, Double> totals = new LinkedHashMap<>();   // keeps SQL order (highest first)
                while (rs.next()) {
                    totals.merge(Category.fromDatabase(rs.getString("category")), rs.getDouble("total"), Double::sum);
                }
                return totals;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not calculate category totals: " + e.getMessage(), e);
        }
    }

    @Override
    public Map<YearMonth, Double> getMonthlyTotals() {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(MONTHLY_TOTALS);
             ResultSet rs = ps.executeQuery()) {
            Map<YearMonth, Double> totals = new TreeMap<>();            // sorted by month
            while (rs.next()) {
                totals.put(YearMonth.parse(rs.getString("month")), rs.getDouble("total"));
            }
            return totals;
        } catch (SQLException e) {
            throw new DataAccessException("Could not calculate monthly totals: " + e.getMessage(), e);
        }
    }

    @Override
    public int count() {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(COUNT);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DataAccessException("Could not count expenses: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ UPDATE / DELETE

    @Override
    public boolean update(Expense expense) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE)) {
            bind(ps, expense);
            ps.setInt(7, expense.getId());
            int rows = ps.executeUpdate();
            LOG.info("Updated expense id=" + expense.getId() + " (rows affected: " + rows + ")");
            return rows == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the expense: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean delete(int id) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            LOG.info("Deleted expense id=" + id + " (rows affected: " + rows + ")");
            return rows == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete the expense: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Copies Expense fields into the 6 "?" placeholders of INSERT/UPDATE. */
    private void bind(PreparedStatement ps, Expense e) throws SQLException {
        ps.setString(1, e.getDate().toString());
        ps.setString(2, e.getCategory().name());
        ps.setDouble(3, e.getAmount());
        ps.setString(4, e.getPaymentMethod());
        ps.setString(5, e.getDescription());
        ps.setInt(6, e.isRecurring() ? 1 : 0);
    }

    /** Converts the current ResultSet row into an Expense object. */
    private Expense mapRow(ResultSet rs) throws SQLException {
        return new Expense(
                rs.getInt("id"),
                LocalDate.parse(rs.getString("expense_date")),
                Category.fromDatabase(rs.getString("category")),
                rs.getDouble("amount"),
                rs.getString("payment_method"),
                rs.getString("description"),
                rs.getInt("recurring") == 1);
    }

    private int insertBatch(Connection con, List<Expense> expenses) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            for (Expense e : expenses) {
                bind(ps, e);
                ps.addBatch();
            }
            return ps.executeBatch().length;
        }
    }

    /** Reads the auto-generated id after an INSERT. */
    private int fetchGeneratedId(Connection con, PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys != null && keys.next()) {
                return keys.getInt(1);
            }
        } catch (SQLException notSupported) {
            LOG.log(Level.FINE, "getGeneratedKeys not supported, using last_insert_rowid()", notSupported);
        }
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
