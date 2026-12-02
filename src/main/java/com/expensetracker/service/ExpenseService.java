package com.expensetracker.service;

import com.expensetracker.dao.ExpenseDAO;
import com.expensetracker.exception.InvalidExpenseException;
import com.expensetracker.model.Category;
import com.expensetracker.model.Expense;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Service (business logic) layer: validates data, then calls the DAO.
 * The UI calls this class; it never calls the DAO directly.
 */
public class ExpenseService {

    private static final Logger LOG = Logger.getLogger(ExpenseService.class.getName());

    private final ExpenseDAO dao;

    /** The DAO is passed in (dependency injection), so it can be swapped or mocked. */
    public ExpenseService(ExpenseDAO dao) {
        this.dao = dao;
    }

    public Expense addExpense(Expense expense) throws InvalidExpenseException {
        clean(expense);
        ExpenseValidator.validate(expense);
        return dao.add(expense);
    }

    public void updateExpense(Expense expense) throws InvalidExpenseException {
        if (expense.getId() <= 0) {
            throw new InvalidExpenseException("Select an expense to update first");
        }
        clean(expense);
        ExpenseValidator.validate(expense);
        if (!dao.update(expense)) {
            throw new InvalidExpenseException("Expense #" + expense.getId() + " no longer exists");
        }
    }

    public boolean deleteExpense(int id) {
        return dao.delete(id);
    }

    public Optional<Expense> findById(int id) {
        return dao.findById(id);
    }

    public List<Expense> getAllExpenses() {
        return dao.findAll();
    }

    public List<Expense> getExpensesForMonth(YearMonth month) {
        return dao.findByMonth(month);
    }

    public Map<Category, Double> getCategoryTotals(YearMonth month) {
        return dao.getCategoryTotals(month);
    }

    public Map<YearMonth, Double> getMonthlyTotals() {
        return dao.getMonthlyTotals();
    }

    public int countExpenses() {
        return dao.count();
    }

    /** Adds many expenses in one transaction. Every expense is validated first. */
    public int importExpenses(List<Expense> expenses) throws InvalidExpenseException {
        for (Expense e : expenses) {
            clean(e);
            ExpenseValidator.validate(e);
        }
        int saved = dao.addAll(expenses);
        LOG.info("Imported " + saved + " expenses");
        return saved;
    }

    /** Replaces ALL data (used by "Reload sample dataset" and "Restore backup"). */
    public void replaceAll(List<Expense> expenses) throws InvalidExpenseException {
        for (Expense e : expenses) {
            clean(e);
            ExpenseValidator.validate(e);
        }
        dao.replaceAll(expenses);
        LOG.info("Replaced all data with " + expenses.size() + " expenses");
    }

    /** Trims text fields and removes line breaks so the data stays CSV-friendly. */
    private void clean(Expense e) {
        if (e == null) {
            return;
        }
        if (e.getDescription() != null) {
            e.setDescription(e.getDescription().replaceAll("\\s*\\R\\s*", " ").trim());
        }
        if (e.getPaymentMethod() != null) {
            e.setPaymentMethod(e.getPaymentMethod().trim());
        }
    }
}
