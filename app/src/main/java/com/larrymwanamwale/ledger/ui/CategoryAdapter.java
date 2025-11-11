package com.larrymwanamwale.ledger.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.larrymwanamwale.ledger.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {
    private final List<Map.Entry<String, Double>> items = new ArrayList<>();

    public void setData(Map<String, Double> data) {
        items.clear();
        items.addAll(data.entrySet());
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Map.Entry<String, Double> entry = items.get(position);
        holder.tvName.setText(entry.getKey());
        holder.tvAmount.setText(formatAmount(entry.getValue()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String formatAmount(double value) {
        return String.format("K%.2f", value);
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName;
        TextView tvAmount;
        VH(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvCategoryName);
            tvAmount = itemView.findViewById(R.id.tvCategoryAmount);
        }
    }
}
