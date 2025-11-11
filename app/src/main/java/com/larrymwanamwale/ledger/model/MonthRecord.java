package com.larrymwanamwale.ledger.model;

import java.util.ArrayList;
import java.util.List;

public class MonthRecord {
    private String monthKey; // yyyy_MM
    private double income;
    private double debt;
    private double savings;
    private List<ItemEntry> bills = new ArrayList<>();
    private List<ItemEntry> lifestyle = new ArrayList<>();

    public String getMonthKey() { return monthKey; }
    public void setMonthKey(String monthKey) { this.monthKey = monthKey; }

    public double getIncome() { return income; }
    public void setIncome(double income) { this.income = income; }

    public double getDebt() { return debt; }
    public void setDebt(double debt) { this.debt = debt; }

    public double getSavings() { return savings; }
    public void setSavings(double savings) { this.savings = savings; }

    public List<ItemEntry> getBills() { return bills; }
    public void setBills(List<ItemEntry> bills) { this.bills = bills; }

    public List<ItemEntry> getLifestyle() { return lifestyle; }
    public void setLifestyle(List<ItemEntry> lifestyle) { this.lifestyle = lifestyle; }
}
