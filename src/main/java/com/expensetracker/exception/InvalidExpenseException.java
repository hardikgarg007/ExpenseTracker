package com.expensetracker.exception;

/**
 * Custom CHECKED exception: thrown when user input or a CSV row is not a valid expense
 * (empty amount, negative amount, future date, unknown category, ...).
 * Being checked, the compiler forces callers to handle it (try/catch or throws).
 */
public class InvalidExpenseException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidExpenseException(String message) {
        super(message);
    }

    /** Exception chaining: keeps the original cause (e.g. NumberFormatException). */
    public InvalidExpenseException(String message, Throwable cause) {
        super(message, cause);
    }
}
