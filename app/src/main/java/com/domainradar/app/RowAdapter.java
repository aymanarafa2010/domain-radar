package com.domainradar.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class RowAdapter extends RecyclerView.Adapter<RowAdapter.VH> {

    public interface OnClick {
        void onClick(Row row);
    }

    public interface OnLongClick {
        void onLongClick(Row row);
    }

    private final List<Row> data;
    private final OnClick click;
    private OnLongClick longClick;

    public RowAdapter(List<Row> data, OnClick click) {
        this.data = data;
        this.click = click;
    }

    public void setOnLongClick(OnLongClick l) {
        this.longClick = l;
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView pill;
        final TextView meta;
        final TextView note;
        final TextView chip;

        VH(View v) {
            super(v);
            name = v.findViewById(R.id.name);
            pill = v.findViewById(R.id.pill);
            meta = v.findViewById(R.id.meta);
            note = v.findViewById(R.id.note);
            chip = v.findViewById(R.id.chip);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final Row row = data.get(position);
        h.name.setText(row.name);

        if (row.score >= 0) {
            h.pill.setVisibility(View.VISIBLE);
            h.pill.setText(String.valueOf(row.score));
            Pills.apply(h.pill, Pills.AMBER);
        } else if (row.pill != null && !row.pill.isEmpty()) {
            h.pill.setVisibility(View.VISIBLE);
            h.pill.setText(row.pill);
            Pills.apply(h.pill, row.tag instanceof Integer ? (Integer) row.tag : Pills.OK);
        } else {
            h.pill.setVisibility(View.GONE);
        }

        h.meta.setText(row.meta);
        h.meta.setVisibility(row.meta == null || row.meta.isEmpty() ? View.GONE : View.VISIBLE);

        h.note.setText(row.note);
        h.note.setVisibility(row.note == null || row.note.isEmpty() ? View.GONE : View.VISIBLE);

        h.chip.setText(row.chip);
        h.chip.setVisibility(row.chip == null || row.chip.isEmpty() ? View.GONE : View.VISIBLE);

        h.itemView.setOnClickListener(v -> {
            if (click != null) click.onClick(row);
        });
        h.itemView.setOnLongClickListener(v -> {
            if (longClick != null) {
                longClick.onLongClick(row);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }
}
