package com.larrymwanamwale.ledger.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import com.larrymwanamwale.ledger.model.ItemEntry;
import com.larrymwanamwale.ledger.model.MonthRecord;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.List;

public class ReportExporter {

    private static final DecimalFormat DF = new DecimalFormat("0.00");

    public static byte[] generateCsv(MonthRecord record, String monthLabel, String userName) {
        StringBuilder sb = new StringBuilder();
        sb.append("Ledger Monthly Statement, ").append(escape(monthLabel)).append("\n");
        if (userName != null && !userName.trim().isEmpty()) {
            sb.append("User, ").append(escape(userName.trim())).append("\n");
        }
        sb.append("\n");
        if (record == null) {
            sb.append("No data\n");
            return sb.toString().getBytes();
        }
        sb.append("Section,Name,Amount\n");
        appendListCsv(sb, "Bills", record.getBills());
        appendListCsv(sb, "Lifestyle", record.getLifestyle());
        sb.append("Debt,,").append(DF.format(record.getDebt())).append("\n");
        sb.append("Savings,,").append(DF.format(record.getSavings())).append("\n\n");
        double bills = sum(record.getBills());
        double lifestyle = sum(record.getLifestyle());
        double totalExpenses = bills + lifestyle + record.getDebt() + record.getSavings();
        double remaining = record.getIncome() - totalExpenses;
        sb.append("Income,,").append(DF.format(record.getIncome())).append("\n");
        sb.append("Total Expenses,,").append(DF.format(totalExpenses)).append("\n");
        sb.append("Remaining,,").append(DF.format(remaining)).append("\n");
        return sb.toString().getBytes();
    }

    private static void appendListCsv(StringBuilder sb, String section, List<ItemEntry> list) {
        if (list == null) return;
        for (ItemEntry e : list) {
            String name = e.getName() == null ? "" : e.getName();
            sb.append(section).append(',')
              .append(escape(name)).append(',')
              .append(DF.format(e.getAmount()))
              .append('\n');
        }
    }

    private static String escape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"")) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    public static byte[] generatePdf(Context context, MonthRecord record, String monthLabel, String userName) throws IOException {
        PdfDocument pdf = new PdfDocument();
        Paint titlePaint = new Paint();
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        titlePaint.setTextSize(18);
        Paint textPaint = new Paint();
        textPaint.setTextSize(12);

        int pageWidth = 595; // A4 width in points at 72 PPI
        int pageHeight = 842; // A4 height
        int margin = 32;
        int y = margin + 20;

        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create();
        PdfDocument.Page page = pdf.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        canvas.drawText("Ledger Monthly Statement - " + (monthLabel == null ? "" : monthLabel), margin, y, titlePaint);
        y += 24;
        if (userName != null && !userName.trim().isEmpty()) {
            canvas.drawText("User: " + userName.trim(), margin, y, textPaint);
            y += 18;
        }

        if (record == null) {
            canvas.drawText("No data", margin, y, textPaint);
            pdf.finishPage(page);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            pdf.writeTo(baos);
            pdf.close();
            return baos.toByteArray();
        }

        y = drawSection(canvas, textPaint, margin, y, pageWidth - margin, "Income", "", record.getIncome());

        y += 10;
        canvas.drawText("Bills:", margin, y, titlePaint);
        y += 18;
        y = drawItems(canvas, textPaint, margin, y, record.getBills());

        y += 10;
        canvas.drawText("Lifestyle:", margin, y, titlePaint);
        y += 18;
        y = drawItems(canvas, textPaint, margin, y, record.getLifestyle());

        y += 10;
        y = drawSection(canvas, textPaint, margin, y, pageWidth - margin, "Debt", "", record.getDebt());
        y = drawSection(canvas, textPaint, margin, y, pageWidth - margin, "Savings", "", record.getSavings());

        double bills = sum(record.getBills());
        double lifestyle = sum(record.getLifestyle());
        double totalExpenses = bills + lifestyle + record.getDebt() + record.getSavings();
        double remaining = record.getIncome() - totalExpenses;

        y += 16;
        canvas.drawText("Summary:", margin, y, titlePaint);
        y += 18;
        canvas.drawText("Total Expenses: K" + DF.format(totalExpenses), margin, y, textPaint);
        y += 16;
        canvas.drawText("Remaining: K" + DF.format(remaining), margin, y, textPaint);

        pdf.finishPage(page);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        pdf.writeTo(baos);
        pdf.close();
        return baos.toByteArray();
    }

    private static int drawSection(Canvas canvas, Paint textPaint, int x, int y, int right, String section, String name, double amount) {
        canvas.drawText(section + (name.isEmpty() ? "" : (" - " + name)) + ": K" + DF.format(amount), x, y, textPaint);
        return y + 16;
    }

    private static int drawItems(Canvas canvas, Paint textPaint, int x, int y, List<ItemEntry> items) {
        if (items == null) return y;
        for (ItemEntry e : items) {
            String name = e.getName() == null ? "" : e.getName();
            canvas.drawText("• " + name + " — K" + DF.format(e.getAmount()), x, y, textPaint);
            y += 16;
        }
        return y;
    }

    private static double sum(List<ItemEntry> items) {
        if (items == null) return 0.0;
        double s = 0.0;
        for (ItemEntry e : items) s += e.getAmount();
        return s;
    }
}
