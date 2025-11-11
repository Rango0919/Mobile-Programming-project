package com.larrymwanamwale.ledger;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;
import java.util.Map;
import java.util.LinkedHashMap;

import com.larrymwanamwale.ledger.data.MonthRepository;
import com.larrymwanamwale.ledger.model.ItemEntry;
import com.larrymwanamwale.ledger.model.MonthRecord;

public class MainActivity extends AppCompatActivity {

    private EditText etIncome, etDebt, etSavings;
    private LinearLayout containerBills, containerLifestyle;
    private TextView tvBillsTotal, tvLifestyleTotal, tvTotalIncome, tvTotalExpenses, tvRemaining;
    private TextView tvDebtSummary, tvSavingsSummary;
    private TextView tvMonth;

    private final Calendar currentCal = Calendar.getInstance();
    private MonthRepository monthRepository;
    private final Set<String> seededMonths = new HashSet<>();
    private boolean suppressRecalc = false;
    private SwipeRefreshLayout swipeRefresh;
    private static final String PREFS = "ledger_prefs";
    private static final String KEY_THEME = "theme_mode"; // 0=Dynamic, 1=Light, 2=Dark

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        // Apply saved theme before inflating views to minimize flicker
        applySavedThemeMode();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        monthRepository = new MonthRepository(this);

        swipeRefresh = findViewById(R.id.swipeRefresh);
        if (swipeRefresh != null) {
            swipeRefresh.setColorSchemeResources(
                    android.R.color.holo_purple,
                    com.google.android.material.R.color.design_default_color_primary,
                    com.google.android.material.R.color.design_default_color_secondary
            );
            swipeRefresh.setOnRefreshListener(() -> ensureAuthThen(() -> {
                updateMonthLabel();
                loadMonth(getMonthKey(currentCal));
            }));
        }

        // Toolbar and theme menu
        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.inflateMenu(R.menu.main_menu);
            toolbar.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.action_theme_dynamic) {
                    setThemeMode(0);
                    return true;
                } else if (id == R.id.action_theme_light) {
                    setThemeMode(1);
                    return true;
                } else if (id == R.id.action_theme_dark) {
                    setThemeMode(2);
                    return true;
                }
                return false;
            });
        }

        etIncome = findViewById(R.id.etIncome);
        etDebt = findViewById(R.id.etDebt);
        etSavings = findViewById(R.id.etSavings);
        containerBills = findViewById(R.id.containerBills);
        containerLifestyle = findViewById(R.id.containerLifestyle);
        tvBillsTotal = findViewById(R.id.tvBillsTotal);
        tvLifestyleTotal = findViewById(R.id.tvLifestyleTotal);
        tvTotalIncome = findViewById(R.id.tvTotalIncome);
        tvTotalExpenses = findViewById(R.id.tvTotalExpenses);
        tvRemaining = findViewById(R.id.tvRemaining);
        tvDebtSummary = findViewById(R.id.tvDebtSummary);
        tvSavingsSummary = findViewById(R.id.tvSavingsSummary);
        Button btnAddBill = findViewById(R.id.btnAddBill);
        Button btnAddLifestyle = findViewById(R.id.btnAddLifestyle);
        tvMonth = findViewById(R.id.tvMonth);
        ImageButton btnPrevMonth = findViewById(R.id.btnPrevMonth);
        ImageButton btnNextMonth = findViewById(R.id.btnNextMonth);
        Button btnOpenChart = findViewById(R.id.btnOpenChart);
        Button btnLogout = findViewById(R.id.btnLogout);

        // Ensure an authenticated (anonymous) user exists, then init UI/data
        ensureAuthThen(() -> {
            updateMonthLabel();
            loadMonth(getMonthKey(currentCal));
            loadAndShowCurrentUserName();
        });

        // Removed default seeding here to avoid duplicates; now seeded inside loadMonth() only when no record exists
        btnAddBill.setOnClickListener(v -> addRow(containerBills, ""));
        btnAddLifestyle.setOnClickListener(v -> addRow(containerLifestyle, ""));

        btnPrevMonth.setOnClickListener(v -> {
            currentCal.add(Calendar.MONTH, -1);
            updateMonthLabel();
            loadMonth(getMonthKey(currentCal));
        });
        btnNextMonth.setOnClickListener(v -> {
            currentCal.add(Calendar.MONTH, 1);
            updateMonthLabel();
            loadMonth(getMonthKey(currentCal));
        });
        btnOpenChart.setOnClickListener(v -> {
            // Navigate immediately so the button feels responsive
            Intent intent = new Intent(MainActivity.this, ChartActivity.class);
            intent.putExtra("month_key", getMonthKey(currentCal));
            startActivity(intent);
            // Attempt to save in background (requires auth)
            ensureAuthThen(this::saveCurrentMonth);
        });

        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent i = new Intent(MainActivity.this, SignInActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });

        addWatcher(etIncome);
        addWatcher(etDebt);
        addWatcher(etSavings);

        recalc();

    }

    private void ensureAuthThen(Runnable action) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            if (action != null) action.run();
            return;
        }
        Intent i = new Intent(MainActivity.this, SignInActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    private void addWatcher(EditText et) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable[] pending = new Runnable[1];
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (pending[0] != null) handler.removeCallbacks(pending[0]);
            }
            @Override public void afterTextChanged(Editable s) {
                if (suppressRecalc) return;
                pending[0] = () -> recalc();
                handler.postDelayed(pending[0], 150);
            }
        });
    }

    private double parseAmount(EditText et) {
        String t = et.getText() == null ? "" : et.getText().toString().trim().replace(",", "");
        if (t.isEmpty()) return 0.0;
        try { return Double.parseDouble(t); } catch (Exception e) { return 0.0; }
    }

    private double sumContainer(LinearLayout container) {
        double sum = 0.0;
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            EditText etAmount = child.findViewById(R.id.etAmount);
            if (etAmount != null) sum += parseAmount(etAmount);
        }
        return sum;
    }

    private void recalc() {
        double income = parseAmount(etIncome);
        double bills = sumContainer(containerBills);
        double lifestyle = sumContainer(containerLifestyle);
        double debt = parseAmount(etDebt);
        double savings = parseAmount(etSavings);

        double totalExpenses = bills + lifestyle + debt + savings;
        double remaining = income - totalExpenses;

        boolean hasIncome = income > 0.0;
        if (hasIncome) {
            double billsPct = (bills / income) * 100.0;
            double lifestylePct = (lifestyle / income) * 100.0;
            double debtPct = (debt / income) * 100.0;
            double savingsPct = (savings / income) * 100.0;
            double expensesPct = (totalExpenses / income) * 100.0;

            tvBillsTotal.setText(getString(R.string.total_with_percent_format, bills, billsPct));
            tvLifestyleTotal.setText(getString(R.string.total_with_percent_format, lifestyle, lifestylePct));
            tvTotalExpenses.setText(getString(R.string.total_expenses_with_percent_format, totalExpenses, expensesPct));
            if (tvDebtSummary != null) tvDebtSummary.setText(getString(R.string.debt_summary_format, debt, debtPct));
            if (tvSavingsSummary != null) tvSavingsSummary.setText(getString(R.string.savings_summary_format, savings, savingsPct));
        } else {
            tvBillsTotal.setText(getString(R.string.total_format, bills));
            tvLifestyleTotal.setText(getString(R.string.total_format, lifestyle));
            tvTotalExpenses.setText(getString(R.string.total_expenses_format, totalExpenses));
            if (tvDebtSummary != null) tvDebtSummary.setText(getString(R.string.debt_summary_format, debt, 0.0));
            if (tvSavingsSummary != null) tvSavingsSummary.setText(getString(R.string.savings_summary_format, savings, 0.0));
        }

        tvTotalIncome.setText(getString(R.string.total_income_format, income));
        tvRemaining.setText(getString(R.string.remaining_format, remaining));

    }

    private void updateMonthLabel() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        if (tvMonth != null) tvMonth.setText(sdf.format(currentCal.getTime()));
    }

    private String getMonthKey(Calendar cal) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM", Locale.getDefault());
        return sdf.format(cal.getTime());
    }

    private void loadAndShowCurrentUserName() {
        TextView tv = findViewById(R.id.tvWelcomeName);
        if (tv == null) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            tv.setText("");
            return;
        }
        String dn = user.getDisplayName();
        if (dn != null && !dn.trim().isEmpty()) {
            tv.setText(dn);
            return;
        }
        FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid())
                .get()
                .addOnSuccessListener((DocumentSnapshot doc) -> {
                    String name = doc != null ? doc.getString("displayName") : null;
                    tv.setText(name != null && !name.trim().isEmpty() ? name : getString(R.string.guest));
                })
                .addOnFailureListener(e -> tv.setText(getString(R.string.guest)));
    }


    private void saveCurrentMonth() {
        MonthRecord record = new MonthRecord();
        String key = getMonthKey(currentCal);
        record.setMonthKey(key);
        record.setIncome(parseAmount(etIncome));
        record.setDebt(parseAmount(etDebt));
        record.setSavings(parseAmount(etSavings));
        record.setBills(collectContainer(containerBills));
        record.setLifestyle(collectContainer(containerLifestyle));
        monthRepository.save(record);
    }

    private void loadMonth(String monthKey) {
        // Clear existing rows
        containerBills.removeAllViews();
        containerLifestyle.removeAllViews();

        monthRepository.load(monthKey, record -> {
            if (record == null) {
                suppressRecalc = true;
                try {
                    etIncome.setText("");
                    etDebt.setText("");
                    etSavings.setText("");
                    // Seed sensible defaults only once per session for this month
                    if (!seededMonths.contains(monthKey)) {
                        addRow(containerBills, "Rent");
                        addRow(containerBills, "Internet");
                        addRow(containerBills, "Utilities");
                        addRow(containerBills, "Tuition fees");
                        addRow(containerLifestyle, "Groceries");
                        addRow(containerLifestyle, "Entertainment");
                        addRow(containerLifestyle, "Dining");
                        seededMonths.add(monthKey);
                    }
                } finally {
                    suppressRecalc = false;
                }
                recalc();
                // Persist the seeded defaults so future visits show them
                saveCurrentMonth();
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                return;
            }
            suppressRecalc = true;
            boolean shouldSeedFallback;
            try {
                shouldSeedFallback = (record.getBills() == null || record.getBills().isEmpty())
                        && (record.getLifestyle() == null || record.getLifestyle().isEmpty())
                        && record.getIncome() == 0.0 && record.getDebt() == 0.0 && record.getSavings() == 0.0
                        && !seededMonths.contains(monthKey);

                etIncome.setText(record.getIncome() == 0 ? "" : String.valueOf(record.getIncome()));
                etDebt.setText(record.getDebt() == 0 ? "" : String.valueOf(record.getDebt()));
                etSavings.setText(record.getSavings() == 0 ? "" : String.valueOf(record.getSavings()));
                if (shouldSeedFallback) {
                    addRow(containerBills, "Rent");
                    addRow(containerBills, "Internet");
                    addRow(containerBills, "Utilities");
                    addRow(containerBills, "Tuition fees");
                    addRow(containerLifestyle, "Groceries");
                    addRow(containerLifestyle, "Entertainment");
                    addRow(containerLifestyle, "Dining");
                    seededMonths.add(monthKey);
                }
                // Deduplicate by name (case-insensitive): combine amounts for identical names to avoid duplicates
                if (record.getBills() != null) {
                    Map<String, Double> uniqueBills = new LinkedHashMap<>();
                    Map<String, String> displayBills = new LinkedHashMap<>();
                    for (ItemEntry e : record.getBills()) {
                        String raw = e.getName() == null ? "" : e.getName().trim();
                        String key = raw.toLowerCase(Locale.getDefault());
                        double amt = e.getAmount();
                        if (!displayBills.containsKey(key)) displayBills.put(key, raw);
                        Double prev = uniqueBills.get(key);
                        if (prev == null) prev = 0.0;
                        uniqueBills.put(key, prev + amt);
                    }
                    for (Map.Entry<String, Double> en : uniqueBills.entrySet()) {
                        String display = displayBills.containsKey(en.getKey()) ? displayBills.get(en.getKey()) : en.getKey();
                        View row = addRow(containerBills, display);
                        EditText etAmount = row.findViewById(R.id.etAmount);
                        Double boxedVal = en.getValue();
                        double val = boxedVal == null ? 0.0 : boxedVal;
                        etAmount.setText(val == 0 ? "" : String.valueOf(val));
                    }
                }
                if (record.getLifestyle() != null) {
                    Map<String, Double> uniqueLife = new LinkedHashMap<>();
                    Map<String, String> displayLife = new LinkedHashMap<>();
                    for (ItemEntry e : record.getLifestyle()) {
                        String raw = e.getName() == null ? "" : e.getName().trim();
                        String key = raw.toLowerCase(Locale.getDefault());
                        double amt = e.getAmount();
                        if (!displayLife.containsKey(key)) displayLife.put(key, raw);
                        Double prev = uniqueLife.get(key);
                        if (prev == null) prev = 0.0;
                        uniqueLife.put(key, prev + amt);
                    }
                    for (Map.Entry<String, Double> en : uniqueLife.entrySet()) {
                        String display = displayLife.containsKey(en.getKey()) ? displayLife.get(en.getKey()) : en.getKey();
                        View row = addRow(containerLifestyle, display);
                        EditText etAmount = row.findViewById(R.id.etAmount);
                        Double boxedVal = en.getValue();
                        double val = boxedVal == null ? 0.0 : boxedVal;
                        etAmount.setText(val == 0 ? "" : String.valueOf(val));
                    }
                }
            } finally {
                suppressRecalc = false;
            }
            recalc();
            // If we just seeded fallback rows for an empty month, persist them
            if (shouldSeedFallback) {
                saveCurrentMonth();
            }
            if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
        });
    }

    private List<ItemEntry> collectContainer(LinearLayout container) {
        List<ItemEntry> list = new ArrayList<>();
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            EditText etName = child.findViewById(R.id.etName);
            EditText etAmount = child.findViewById(R.id.etAmount);
            String name = etName.getText() == null ? "" : etName.getText().toString().trim();
            double amt = parseAmount(etAmount);
            if (!name.isEmpty() || amt != 0.0) {
                list.add(new ItemEntry(name, amt));
            }
        }
        return list;
    }

    // Modified to return the created row so loader can set amount
    private View addRow(LinearLayout container, String defaultName) {
        View row = LayoutInflater.from(this).inflate(R.layout.row_name_amount, container, false);
        EditText etName = row.findViewById(R.id.etName);
        EditText etAmount = row.findViewById(R.id.etAmount);
        ImageButton btnDelete = row.findViewById(R.id.btnDelete);
        if (defaultName != null && !defaultName.isEmpty()) {
            etName.setText(defaultName);
        }
        addWatcher(etAmount);
        btnDelete.setOnClickListener(v -> {
            container.removeView(row);
            recalc();
        });
        container.addView(row);
        return row;
    }

    // Theme helpers
    private void applySavedThemeMode() {
        int saved = getSavedThemeMode();
        int nightMode;
        if (saved == 1) {
            nightMode = AppCompatDelegate.MODE_NIGHT_NO; // Light
        } else if (saved == 2) {
            nightMode = AppCompatDelegate.MODE_NIGHT_YES; // Dark
        } else {
            nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM; // Dynamic (follow system)
        }
        AppCompatDelegate.setDefaultNightMode(nightMode);
    }

    private int getSavedThemeMode() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        return prefs.getInt(KEY_THEME, 0); // default Dynamic
    }

    private void setThemeMode(int mode) {
        // mode: 0=Dynamic, 1=Light, 2=Dark
        int current = getSavedThemeMode();
        if (current == mode) return;
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        prefs.edit().putInt(KEY_THEME, mode).apply();
        int nightMode;
        if (mode == 1) {
            nightMode = AppCompatDelegate.MODE_NIGHT_NO;
        } else if (mode == 2) {
            nightMode = AppCompatDelegate.MODE_NIGHT_YES;
        } else {
            nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
        AppCompatDelegate.setDefaultNightMode(nightMode);
        recreate();
    }
}
