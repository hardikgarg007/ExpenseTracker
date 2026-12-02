package com.expensetracker.service;

import com.expensetracker.exception.InvalidExpenseException;
import com.expensetracker.model.Expense;

import java.time.LocalDate;

/** All input-validation rules in one place (used by the form AND by CSV import). */
public final class ExpenseValidator {

    public static final double MAX_AMOUNT = 1_000_000;   // Rs. 10 lakh
    public static final int MAX_DESCRIPTION_LENGTH = 200;

    private ExpenseValidator() {
    }

    /**
     * Converts text from the amount field / CSV into a number.
     * NumberFormatException (unchecked) is converted into our own checked exception.
     */
    public static double parseAmount(String text) throws InvalidExpenseException {
        if (text == null || text.isBlank()) {
            throw new InvalidExpenseException("Please enter an amount");
        }
        try {
            return Double.parseDouble(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            throw new InvalidExpenseException("Amount must be a number, e.g. 250 or 99.50 (got '" + text.trim() + "')", e);
        }
    }

    public static void validate(Expense e) throws InvalidExpenseException {
        if (e == null) {
            throw new InvalidExpenseException("No expense data");
        }
        if (e.getDate() == null) {
            throw new InvalidExpenseException("Please select a date");
        }
        if (e.getDate().isAfter(LocalDate.now())) {
            throw new InvalidExpenseException("Date cannot be in the future (" + e.getDate() + ")");
        }
        if (e.getCategory() == null) {
            throw new InvalidExpenseException("Please select a category");
        }
        if (Double.isNaN(e.getAmount()) || e.getAmount() <= 0) {
            throw new InvalidExpenseException("Amount must be greater than 0");
        }
        if (e.getAmount() > MAX_AMOUNT) {
            throw new InvalidExpenseException("Amount looks too large (maximum is Rs. 10,00,000)");
        }
        if (e.getPaymentMethod() == null || e.getPaymentMethod().isBlank()) {
            throw new InvalidExpenseException("Please select a payment method");
        }
        if (e.getDescription() != null && e.getDescription().length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidExpenseException("Description is too long (max " + MAX_DESCRIPTION_LENGTH + " characters)");
        }
    }
}
