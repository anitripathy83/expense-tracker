package com.expensetracker.ui.models;

import java.math.BigDecimal;

public class Expense {
    private Long id;
    private String title;
    private BigDecimal amount;
    private String category;
    private String date;  // "yyyy-MM-dd" string for simplicity
    private String description;

    public Expense() {}

    public Expense(String title, BigDecimal amount, String category, String date, String description) {
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.description = description;
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return title + " - $" + String.format("%.2f", amount);
    }
}
