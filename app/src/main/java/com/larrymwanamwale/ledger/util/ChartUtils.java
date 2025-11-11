package com.larrymwanamwale.ledger.util;

import android.graphics.Color;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;

import java.util.ArrayList;
import java.util.List;

public class ChartUtils {
    public static void setupPieChart(PieChart pieChart) {
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setUsePercentValues(false);
        pieChart.setEntryLabelColor(Color.DKGRAY);
        pieChart.setCenterText("Spending");
        pieChart.setCenterTextSize(14f);
        Legend l = pieChart.getLegend();
        l.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        l.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        l.setDrawInside(false);
        l.setWordWrapEnabled(true);
    }

    public static void setPieData(PieChart pieChart, List<PieEntry> entries) {
        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setSliceSpace(2f);
        dataSet.setSelectionShift(6f);
        dataSet.setColors(getDefaultColors());
        PieData data = new PieData(dataSet);
        data.setValueTextSize(12f);
        data.setValueTextColor(Color.WHITE);
        pieChart.setData(data);
        pieChart.invalidate();
        pieChart.animateY(500);
    }

    private static List<Integer> getDefaultColors() {
        List<Integer> colors = new ArrayList<>();
        colors.add(Color.parseColor("#EF5350")); // red
        colors.add(Color.parseColor("#AB47BC")); // purple
        colors.add(Color.parseColor("#42A5F5")); // blue
        colors.add(Color.parseColor("#26A69A")); // teal
        colors.add(Color.parseColor("#66BB6A")); // green
        colors.add(Color.parseColor("#FFCA28")); // amber
        colors.add(Color.parseColor("#8D6E63")); // brown
        colors.add(Color.parseColor("#78909C")); // blue grey
        return colors;
    }
}
