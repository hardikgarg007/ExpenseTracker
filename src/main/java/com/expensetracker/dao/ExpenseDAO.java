package com.expensetracker.dao;

import com.expensetracker.model.Category;
import com.expensetracker.model.Expense;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DAO (Data Access Object) interface.
 * The rest of the application only talks to this interface, never to SQL directly.
 * To switch databases you write another implementation; the UI and services stay the same.
 */
public interface ExpenseDAO {

    /** INSERT one expense. Returns the same object with its generated id set. */
    Expense add(Expense expense);

    /** UPDATE an existing expense. Returns false if no row has that id. */
    boolean update(Expense expense);

    /** DELETE by id. Returns false if no row has that id. */
    boolean delete(int id);

    Optional<Expense> findById(int id);

    List<Expense> findAll();

    List<Expense> findByMonth(YearMonth month);

    /** Category -> total amount for one month, highest first (SQL GROUP BY). */
    Map<Category, Double> getCategoryTotals(YearMonth month);

    /** Month -> total amount, oldest month first. */
    Map<YearMonth, Double> getMonthlyTotals();

    /** Inserts many expenses in ONE transaction (all or nothing). Returns how many were inserted. */
    int addAll(List<Expense> expenses);

    /** Deletes everything and inserts the given list, in ONE transaction. */
    void replaceAll(List<Expense> expenses);

    int count();
}
