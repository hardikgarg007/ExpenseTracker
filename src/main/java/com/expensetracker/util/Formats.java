package com.expensetracker.util;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Small helper for consistent formatting of money, dates and percentages. */
public final class Formats {

    public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    public static final DateTimeFormatter MONTH_LONG = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    public static final DateTimeFormatter MONTH_SHORT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);

    private Formats() {
    }

    /** 12345.5 -> "Rs. 12,345.50" */
    public static String money(double amount) {
        return String.format(Locale.US, "Rs. %,.2f", amount);
    }

    /** 34.567 -> "34.6%" */
    public static String percent(double value) {
        return String.format(Locale.US, "%.1f%%", value);
    }
}
