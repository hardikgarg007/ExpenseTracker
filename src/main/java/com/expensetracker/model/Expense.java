package com.expensetracker.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * Model (entity) class: one row of the "expenses" table.
 * Implements Serializable so a list of expenses can be saved to a backup file
 * using ObjectOutputStream (see BackupService).
 */
public class Expense implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Payment methods offered in the UI drop-down. */
    public static final List<String> PAYMENT_METHODS =
            List.of("UPI", "Cash", "Debit Card", "Credit Card", "Net Banking");

    private int id;                 // 0 means "not saved in the database yet"
    private LocalDate date;
    private Category category;
    private double amount;
    private String paymentMethod;
    private String description;
    private boolean recurring;      // e.g. monthly subscriptions, recharges

    public Expense() {
    }

    public Expense(LocalDate date, Category category, double amount,
                   String paymentMethod, String description, boolean recurring) {
        this.date = date;
        this.category = category;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.description = description;
        this.recurring = recurring;
    }

    public Expense(int id, LocalDate date, Category category, double amount,
                   String paymentMethod, String description, boolean recurring) {
        this(date, category, amount, paymentMethod, description, recurring);
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isRecurring() {
        return recurring;
    }

    public void setRecurring(boolean recurring) {
        this.recurring = recurring;
    }

    @Override
    public String toString() {
        return "Expense{id=" + id + ", date=" + date + ", category=" + category
                + ", amount=" + amount + ", payment='" + paymentMethod + "'"
                + ", description='" + description + "', recurring=" + recurring + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Expense)) return false;
        Expense other = (Expense) o;
        return id > 0 && id == other.id;
    }

    @Override
    public int hashCode() {
        return id > 0 ? Integer.hashCode(id) : System.identityHashCode(this);
    }
}
