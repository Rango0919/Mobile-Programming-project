package com.larrymwanamwale.ledger.model;

public class Expense {
    private String category;
    private String description;
    private double amount;
    private String type; // "income" or "expense"
    private long timestamp;

    public Expense() {}

    public Expense(String category, String description, double amount, String type, long timestamp) {
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.type = type;
        this.timestamp = timestamp;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
