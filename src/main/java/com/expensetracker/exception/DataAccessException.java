package com.expensetracker.exception;

/**
 * Custom UNCHECKED exception used by the DAO layer.
 * It wraps SQLException so that the UI does not depend on JDBC classes,
 * while still keeping the original SQLException as the cause.
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
