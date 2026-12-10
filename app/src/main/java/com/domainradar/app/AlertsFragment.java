package com.domainradar.app;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Section 6: watch list with a background check and a notification when a name gets registered. */
public class AlertsFragment extends Fragment {

    private final List<Row> items = new ArrayList<>();
    private RowAdapter adapter;
    private EditText input;
    private TextView status;
    private View empty;
    private TextView emptyTitle;
    private TextView emptySub;
    private Store store;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_alerts, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        store = new Store(requireContext());
        input = v.findViewById(R.id.input);
        status = v.findViewById(R.id.status);
        empty = v.findViewById(R.id.empty);
        emptyTitle = v.findViewById(R.id.emptyTitle);
        emptySub = v.findViewById(R.id.emptySub);
        v.findViewById(R.id.go).setOnClickListener(x -> addWatch());

        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RowAdapter(items, row -> Detail.show(requireContext(), row.name, row.meta));
        adapter.setOnLongClick(this::confirmRemove);
        list.setAdapter(adapter);

        AlertWorker.schedule(requireContext());
        render();
        checkAll();
    }

    private void addWatch() {
        String t = input.getText().toString().trim();
        if (t.isEmpty()) {
            Ui.toast(requireContext(), "اكتب اسم الدومين");
            return;
        }
        if (store.add(Store.WATCH, t)) {
            String d = Rdap.normalize(t);
            requireContext().getSharedPreferences("domain_tools", Context.MODE_PRIVATE)
                    .edit().remove("alerted_" + d).apply();
            input.setText("");
            render();
            checkAll();
        } else {
            Ui.toast(requireContext(), "الاسم موجود بالفعل أو غير صالح");
        }
    }

    private void confirmRemove(final Row row) {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("إيقاف المتابعة؟")
                .setMessage(row.name)
                .setPositiveButton("حذف", (d, w) -> {
                    store.remove(Store.WATCH, row.name);
                    render();
                    checkAll();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void render() {
        items.clear();
        for (String d : store.list(Store.WATCH)) items.add(new Row(d, "لم يُفحص بعد"));
        adapter.notifyDataSetChanged();
        boolean none = items.isEmpty();
        empty.setVisibility(none ? View.VISIBLE : View.GONE);
        if (none) {
            emptyTitle.setText("مفيش أسماء مراقبة");
            emptySub.setText("أضف اسم عشان يوصلك تنبيه أول ما يتم تسجيله.");
        }
    }

    private void checkAll() {
        final List<String> domains = store.list(Store.WATCH);
        if (domains.isEmpty()) return;
        status.setText("جارٍ فحص " + domains.size() + " اسم...");
        Ui.io(() -> {
            final List<Row> fresh = new ArrayList<>();
            int registered = 0;
            for (String d : domains) {
                Rdap.R r = Rdap.check(d);
                Row row = new Row(d);
                if (r.taken()) {
                    registered++;
                    row.pill = "تم تسجيله";
                    row.tag = Pills.BAD;
                    row.meta = r.expires == null ? "اتسجل" : "اتسجل · ينتهي " + Ui.shortDate(r.expires);
                } else if (r.available()) {
                    row.pill = "لا يزال متاحاً";
                    row.tag = Pills.OK;
                    row.meta = "آخر فحص " + Ui.stamp();
                } else {
                    row.pill = "تعذر الفحص";
                    row.tag = Pills.AMBER;
                    row.meta = r.error == null ? "" : r.error;
                }
                fresh.add(row);
            }
            final int reg = registered;
            Ui.main(() -> {
                if (!isAdded()) return;
                items.clear();
                items.addAll(fresh);
                adapter.notifyDataSetChanged();
                status.setText(reg == 0
                        ? "لا جديد: " + domains.size() + " اسم تحت المراقبة"
                        : "تنبيه: " + reg + " اسم من " + domains.size() + " تم تسجيله");
            });
        });
    }
}
