package com.domainradar.app;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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

    private final List<DomainItem> items = new ArrayList<>();
    private DomainAdapter adapter;
    private EditText input;
    private TextView status;
    private Store store;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_rows, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        store = new Store(requireContext());
        input = v.findViewById(R.id.input);
        status = v.findViewById(R.id.status);
        status.setText("التطبيق يفحص القائمة في الخلفية كل 6 ساعات ويبلغك. اضغط مطولاً للحذف.");
        v.findViewById(R.id.go).setOnClickListener(x -> addWatch());

        Button checkAll = new Button(requireContext());
        checkAll.setText("افحص الآن");
        checkAll.setAllCaps(false);
        checkAll.setOnClickListener(x -> checkAll());
        ((android.widget.LinearLayout) v.findViewById(R.id.actions)).addView(checkAll);

        RecyclerView rv = v.findViewById(R.id.list);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new DomainAdapter(items, item -> Detail.show(requireContext(), item.name, item.meta));
        adapter.setOnLongClick(this::confirmRemove);
        rv.setAdapter(adapter);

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

    private void confirmRemove(final DomainItem item) {
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("إيقاف المتابعة؟")
                .setMessage(item.name)
                .setPositiveButton("حذف", (d, w) -> {
                    store.remove(Store.WATCH, item.name);
                    render();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void render() {
        items.clear();
        for (String d : store.list(Store.WATCH)) items.add(new DomainItem(d, "لم يُفحص بعد"));
        if (adapter != null) adapter.notifyDataSetChanged();
        if (items.isEmpty() && status != null) status.setText("مفيش أسماء مراقبة. أضف اسم.");
    }

    private void checkAll() {
        final List<String> domains = store.list(Store.WATCH);
        if (domains.isEmpty()) return;
        if (status != null) status.setText("جارٍ فحص " + domains.size() + " اسم...");
        Ui.io(() -> {
            final List<DomainItem> fresh = new ArrayList<>();
            int registered = 0;
            for (String d : domains) {
                Rdap.R r = Rdap.check(d);
                String meta;
                if (r.taken()) {
                    registered++;
                    meta = "تم تسجيله ⚠️";
                    if (r.expires != null) meta += "  —  ينتهي: " + Ui.shortDate(r.expires);
                    if (r.registrar != null) meta += "\nالمسجل: " + r.registrar;
                } else if (r.available()) {
                    meta = "لا يزال متاحاً";
                } else {
                    meta = "تعذر التحقق (" + (r.error == null ? "?" : r.error) + ")";
                }
                fresh.add(new DomainItem(d, meta));
            }
            final int reg = registered;
            Ui.main(() -> {
                if (!isAdded()) return;
                items.clear();
                items.addAll(fresh);
                if (adapter != null) adapter.notifyDataSetChanged();
                if (status != null) {
                    status.setText(reg == 0
                            ? "لا جديد: " + domains.size() + " اسم تحت المراقبة"
                            : "تنبيه: " + reg + " اسم من " + domains.size() + " تم تسجيله");
                }
            });
        });
    }
}
