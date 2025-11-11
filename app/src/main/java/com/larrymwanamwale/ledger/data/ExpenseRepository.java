package com.larrymwanamwale.ledger.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.larrymwanamwale.ledger.model.Expense;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ExpenseRepository {
    private static final String PREFS_NAME = "prefs_transactions";
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();
    private final Context context;

    public ExpenseRepository(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String monthKey(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM", Locale.getDefault());
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String userPrefix = (user != null) ? (user.getUid() + ":") : "anon:";
        return userPrefix + "tx_" + sdf.format(new Date(timestamp));
    }

    public List<Expense> getExpensesForMonth(long timestamp) {
        String key = monthKey(timestamp);
        String json = prefs.getString(key, "");
        if (json == null || json.isEmpty()) return new ArrayList<>();
        Type listType = new TypeToken<List<Expense>>(){}.getType();
        try {
            List<Expense> list = gson.fromJson(json, listType);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public void addExpense(Expense e) {
        String key = monthKey(e.getTimestamp());
        List<Expense> list = getExpensesForMonth(e.getTimestamp());
        list.add(e);
        String json = gson.toJson(list);
        prefs.edit().putString(key, json).apply();
    }

    public Map<String, Double> getCategoryTotals(long timestamp) {
        List<Expense> list = getExpensesForMonth(timestamp);
        Map<String, Double> totals = new HashMap<>();
        for (Expense e : list) {
            if (!"expense".equalsIgnoreCase(e.getType())) continue; // only expenses in chart
            String cat = e.getCategory() == null ? "Uncategorized" : e.getCategory();
            double prev = totals.containsKey(cat) ? totals.get(cat) : 0.0;
            totals.put(cat, prev + e.getAmount());
        }
        return totals;
    }

    public double getTotalIncome(long timestamp) {
        double sum = 0.0;
        for (Expense e : getExpensesForMonth(timestamp)) {
            if ("income".equalsIgnoreCase(e.getType())) sum += e.getAmount();
        }
        return sum;
    }

    public double getTotalExpenses(long timestamp) {
        double sum = 0.0;
        for (Expense e : getExpensesForMonth(timestamp)) {
            if ("expense".equalsIgnoreCase(e.getType())) sum += e.getAmount();
        }
        return sum;
    }
}
