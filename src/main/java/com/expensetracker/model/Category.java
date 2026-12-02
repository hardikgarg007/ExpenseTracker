package com.expensetracker.model;

import com.expensetracker.exception.InvalidExpenseException;

/**
 * Fixed set of expense categories.
 * Stored in the database using name() (e.g. "FOOD"), shown in the UI using toString() (e.g. "Food").
 */
public enum Category {
    FOOD("Food"),
    TRAVEL("Travel"),
    SHOPPING("Shopping"),
    BILLS("Bills & Utilities"),
    ENTERTAINMENT("Entertainment"),
    HEALTH("Health & Fitness"),
    EDUCATION("Education"),
    RENT("Rent"),
    OTHER("Other");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }

    /**
     * Converts text such as "FOOD", "food" or "Food" into a Category.
     *
     * @throws InvalidExpenseException if the text does not match any category
     */
    public static Category fromText(String text) throws InvalidExpenseException {
        if (text == null || text.isBlank()) {
            throw new InvalidExpenseException("Category is missing");
        }
        String value = text.trim();
        for (Category c : values()) {
            if (c.name().equalsIgnoreCase(value) || c.displayName.equalsIgnoreCase(value)) {
                return c;
            }
        }
        throw new InvalidExpenseException("Unknown category '" + value + "'");
    }

    /** Used when reading from the database: never fails, falls back to OTHER. */
    public static Category fromDatabase(String name) {
        try {
            return Category.valueOf(name);
        } catch (IllegalArgumentException | NullPointerException ex) {
            return OTHER;
        }
    }
}
