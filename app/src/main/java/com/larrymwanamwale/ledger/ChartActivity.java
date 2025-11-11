package com.larrymwanamwale.ledger;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import android.content.SharedPreferences;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.larrymwanamwale.ledger.data.MonthRepository;
import com.larrymwanamwale.ledger.model.ItemEntry;
import com.larrymwanamwale.ledger.model.MonthRecord;
import com.larrymwanamwale.ledger.util.ReportExporter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import java.io.OutputStream;

public class ChartActivity extends AppCompatActivity {
    private PieChart pieChart;
    private TextView tvMonthLabel;
    private final Calendar currentCal = Calendar.getInstance();
    private MonthRepository monthRepository;
    private ActivityResultLauncher<Intent> createDocLauncher;
    private String pendingMime = null;
    private String pendingExt = null;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        applySavedThemeMode();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chart);

        monthRepository = new MonthRepository(this);

        pieChart = findViewById(R.id.pieChart);
        tvMonthLabel = findViewById(R.id.tvMonthLabel);
        Button btnPrev = findViewById(R.id.btnPrev);
        Button btnNext = findViewById(R.id.btnNext);
        Button btnExportCsv = findViewById(R.id.btnExportCsv);
        Button btnExportPdf = findViewById(R.id.btnExportPdf);

        setupPieChart();

        // If MainActivity passed a specific month key (yyyy_MM), honor it
        String passedKey = getIntent() != null ? getIntent().getStringExtra("month_key") : null;
        if (passedKey != null) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM", Locale.getDefault());
                currentCal.setTime(sdf.parse(passedKey));
            } catch (Exception ignored) {}
        }

        ensureAuthThen(() -> {
            updateMonthLabel();
            refreshChart();
        });

        btnPrev.setOnClickListener(v -> {
            currentCal.add(Calendar.MONTH, -1);
            ensureAuthThen(() -> { updateMonthLabel(); refreshChart(); });
        });
        btnNext.setOnClickListener(v -> {
            currentCal.add(Calendar.MONTH, 1);
            ensureAuthThen(() -> { updateMonthLabel(); refreshChart(); });
        });

        createDocLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                Uri uri = result.getData().getData();
                if (uri != null && pendingMime != null && pendingExt != null) {
                    monthRepository.load(getMonthKey(), record -> {
                        try {
                            String monthLabel = getMonthLabel();
                            com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
                            String userName = (user != null && user.getDisplayName() != null) ? user.getDisplayName() : "User";
                            byte[] data;
                            if ("text/csv".equals(pendingMime)) {
                                data = ReportExporter.generateCsv(record, monthLabel, userName);
                            } else {
                                data = ReportExporter.generatePdf(this, record, monthLabel, userName);
                            }
                            OutputStream os = getContentResolver().openOutputStream(uri);
                            if (os != null) {
                                os.write(data);
                                os.flush();
                                os.close();
                                Toast.makeText(this, R.string.export_success, Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(this, R.string.export_failed, Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Toast.makeText(this, R.string.export_failed, Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
            pendingMime = null;
            pendingExt = null;
        });

        btnExportCsv.setOnClickListener(v -> {
            ensureAuthThen(() -> {
                pendingMime = "text/csv";
                pendingExt = ".csv";
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(pendingMime);
                intent.putExtra(Intent.EXTRA_TITLE, "Ledger_" + getMonthKey() + pendingExt);
                createDocLauncher.launch(intent);
            });
        });
        btnExportPdf.setOnClickListener(v -> {
            ensureAuthThen(() -> {
                pendingMime = "application/pdf";
                pendingExt = ".pdf";
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(pendingMime);
                intent.putExtra(Intent.EXTRA_TITLE, "Ledger_" + getMonthKey() + pendingExt);
                createDocLauncher.launch(intent);
            });
        });
    }

    private void updateMonthLabel() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        tvMonthLabel.setText(sdf.format(currentCal.getTime()));
    }

    private String getMonthKey() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM", Locale.getDefault());
        return sdf.format(currentCal.getTime());
    }

    private String getMonthLabel() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        return sdf.format(currentCal.getTime());
    }

    private void refreshChart() {
        updatePieChartWithBudget();
    }

    private void setupPieChart() {
        // Donut chart configuration
        pieChart.getDescription().setEnabled(false);
        pieChart.setNoDataText("No budget data for this month");
        
        // Center hole (makes it a donut chart)
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleRadius(58f);  // Larger hole for donut effect
        pieChart.setTransparentCircleRadius(61f);
        pieChart.setHoleColor(ContextCompat.getColor(this, R.color.ledger_card_surface));
        
        // Center text
        pieChart.setDrawCenterText(true);
        pieChart.setCenterText("Budget\nBreakdown");
        pieChart.setCenterTextSize(18f);
        pieChart.setCenterTextColor(ContextCompat.getColor(this, R.color.ledger_on_surface));
        
        // Entry labels on slices are disabled to avoid clutter; we show values outside
        pieChart.setDrawEntryLabels(false);
        
        // Legend
        pieChart.getLegend().setEnabled(true);
        pieChart.getLegend().setTextSize(12f);
        pieChart.getLegend().setFormSize(12f);
        pieChart.getLegend().setVerticalAlignment(com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.BOTTOM);
        pieChart.getLegend().setHorizontalAlignment(com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.CENTER);
        pieChart.getLegend().setOrientation(com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL);
        pieChart.getLegend().setDrawInside(false);
        
        // Rotation and interaction
        pieChart.setRotationEnabled(true);
        pieChart.setHighlightPerTapEnabled(true);
    }

    private void updatePieChartWithBudget() {
        monthRepository.load(getMonthKey(), record -> {
            if (record == null) {
                pieChart.clear();
                pieChart.setNoDataText("No budget data for this month");
                pieChart.invalidate();
                return;
            }

            List<PieEntry> entries = new ArrayList<>();
            
            // Calculate totals from bills and lifestyle
            double billsTotal = 0.0;
            if (record.getBills() != null) {
                for (ItemEntry item : record.getBills()) {
                    billsTotal += item.getAmount();
                }
            }
            
            double lifestyleTotal = 0.0;
            if (record.getLifestyle() != null) {
                for (ItemEntry item : record.getLifestyle()) {
                    lifestyleTotal += item.getAmount();
                }
            }
            
            double debt = record.getDebt();
            double savings = record.getSavings();
            
            // Calculate total budget
            double totalBudget = billsTotal + lifestyleTotal + debt + savings;
            
            // Update center text with total
            if (totalBudget > 0) {
                pieChart.setCenterText(String.format("Total\nK%.0f", totalBudget));
            } else {
                pieChart.setCenterText("Budget\nBreakdown");
            }
            
            // Add entries for non-zero categories
            if (billsTotal > 0) entries.add(new PieEntry((float) billsTotal, "Bills"));
            if (lifestyleTotal > 0) entries.add(new PieEntry((float) lifestyleTotal, "Lifestyle"));
            if (debt > 0) entries.add(new PieEntry((float) debt, "Debt"));
            if (savings > 0) entries.add(new PieEntry((float) savings, "Savings"));
            
            if (entries.isEmpty()) {
                pieChart.clear();
                pieChart.setNoDataText("No budget allocations yet");
                pieChart.invalidate();
                return;
            }

            PieDataSet dataSet = new PieDataSet(entries, "Budget Breakdown");
            
            // Set vibrant colors for donut chart
            List<Integer> colors = new ArrayList<>();
            colors.add(ContextCompat.getColor(this, R.color.pie_bills));
            colors.add(ContextCompat.getColor(this, R.color.pie_lifestyle));
            colors.add(ContextCompat.getColor(this, R.color.pie_debt));
            colors.add(ContextCompat.getColor(this, R.color.pie_savings));
            dataSet.setColors(colors);
            
            // Value text styling (outside with darker color for visibility)
            dataSet.setValueTextSize(14f);
            int onSurface = ContextCompat.getColor(this, R.color.ledger_on_surface);
            dataSet.setValueTextColor(onSurface);
            dataSet.setValueLineColor(onSurface);
            dataSet.setValueLinePart1OffsetPercentage(80f);
            dataSet.setValueLinePart1Length(0.3f);
            dataSet.setValueLinePart2Length(0.4f);
            dataSet.setYValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
            dataSet.setXValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
            dataSet.setSliceSpace(2f); // Space between slices
            dataSet.setSelectionShift(5f); // Pop out effect on tap
            
            PieData data = new PieData(dataSet);
            data.setValueFormatter(new com.github.mikephil.charting.formatter.PercentFormatter(pieChart));
            
            pieChart.setUsePercentValues(true);
            pieChart.setData(data);
            pieChart.setExtraOffsets(10, 10, 10, 20); // Add padding
            pieChart.invalidate();
            pieChart.animateY(1200, com.github.mikephil.charting.animation.Easing.EaseInOutQuad);
        });
    }

    private void ensureAuthThen(Runnable action) {
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            if (action != null) action.run();
            return;
        }
        Intent i = new Intent(ChartActivity.this, SignInActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }

    // Theme helper (copied from MainActivity for consistency)
    private void applySavedThemeMode() {
        SharedPreferences prefs = getSharedPreferences("ledger_prefs", MODE_PRIVATE);
        int saved = prefs.getInt("theme_mode", 0); // default Dynamic
        int nightMode;
        if (saved == 1) {
            nightMode = AppCompatDelegate.MODE_NIGHT_NO; // Light
        } else if (saved == 2) {
            nightMode = AppCompatDelegate.MODE_NIGHT_YES; // Dark
        } else {
            nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM; // Dynamic
        }
        AppCompatDelegate.setDefaultNightMode(nightMode);
    }
}
