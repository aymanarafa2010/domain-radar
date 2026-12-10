package com.domainradar.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class DomainAdapter extends RecyclerView.Adapter<DomainAdapter.VH> {

    public interface OnClick {
        void onClick(DomainItem item);
    }

    public interface OnLongClick {
        void onLongClick(DomainItem item);
    }

    private final List<DomainItem> data;
    private final OnClick click;
    private OnLongClick longClick;

    public DomainAdapter(List<DomainItem> data, OnClick click) {
        this.data = data;
        this.click = click;
    }

    public void setOnLongClick(OnLongClick l) {
        this.longClick = l;
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView meta;

        VH(View v) {
            super(v);
            name = v.findViewById(R.id.name);
            meta = v.findViewById(R.id.meta);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_domain, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final DomainItem item = data.get(position);
        h.name.setText(item.name);
        h.meta.setText(item.meta);
        h.itemView.setOnClickListener(v -> {
            if (click != null) click.onClick(item);
        });
        h.itemView.setOnLongClickListener(v -> {
            if (longClick != null) {
                longClick.onLongClick(item);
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
