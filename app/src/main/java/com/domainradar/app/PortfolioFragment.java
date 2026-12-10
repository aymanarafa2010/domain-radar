package com.domainradar.app;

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

/** Section 5: my portfolio with expiry and days left, read from the registry. */
public class PortfolioFragment extends SafeFragment {

    private final List<Row> items = new ArrayList<>();
    private RowAdapter adapter;
    private EditText input;
    private TextView status;
    private TextView statSoon;
    private TextView statAvg;
    private View empty;
    private TextView emptyTitle;
    private TextView emptySub;
    private Store store;
    private View export;

    @Override
    protected View buildView(@NonNull LayoutInflater inflater, ViewGroup container) {
        return inflater.inflate(R.layout.fragment_portfolio, container, false);
    }

    @Override
    protected void bind(@NonNull View v) {
        store = new Store(requireContext());
        input = v.findViewById(R.id.input);
        status = v.findViewById(R.id.status);
        statSoon = v.findViewById(R.id.statSoon);
        statAvg = v.findViewById(R.id.statAvg);
        empty = v.findViewById(R.id.empty);
        emptyTitle = v.findViewById(R.id.emptyTitle);
        emptySub = v.findViewById(R.id.emptySub);
        v.findViewById(R.id.go).setOnClickListener(x -> addDomain());
        export = v.findViewById(R.id.export);
        export.setOnClickListener(x -> doExport());

        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RowAdapter(items, row -> Detail.show(requireContext(), row.name, row.meta));
        adapter.setOnLongClick(this::confirmRemove);
        list.setAdapter(adapter);

        status.setText("اضغط على الاسم للتفاصيل، واضغط مطولاً للحذف.");
        render();
        checkAll();
    }

    private void addDomain() {
        String t = input.getText().toString().trim();
        if (t.isEmpty()) {
            Ui.toast(requireContext(), "اكتب اسم الدومين");
            return;
        }
        if (store.add(Store.PORTFOLIO, t)) {
            input.setText("");
            render();
            checkAll();
        } else {
            Ui.toast(requireContext(), "الاسم موجود بالفعل أو غير صالح");
        }
    }

    private void confirmRemove(final Row row) {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("حذف من المحفظة؟")
                .setMessage(row.name)
                .setPositiveButton("حذف", (d, w) -> {
                    store.remove(Store.PORTFOLIO, row.name);
                    render();
                    checkAll();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void render() {
        items.clear();
        for (String d : store.list(Store.PORTFOLIO)) items.add(new Row(d, "لم يُفحص بعد"));
        adapter.notifyDataSetChanged();
        boolean none = items.isEmpty();
        empty.setVisibility(none ? View.VISIBLE : View.GONE);
        if (export != null) {
            export.setVisibility(none ? View.GONE : View.VISIBLE);
            boolean open = new Entitlement(requireContext()).canExport();
            ((android.widget.TextView) export).setText(open ? "تصدير المحفظة CSV"
                    : "تصدير المحفظة — النسخة الكاملة");
        }
        if (none) {
            emptyTitle.setText("المحفظة فاضية");
            emptySub.setText("أضف أول دومين عشان تتابع تاريخ الانتهاء.");
        }
    }

    private void doExport() {
        try {
            Entitlement ent = new Entitlement(requireContext());
            if (!ent.canExport()) {
                Ui.toast(requireContext(), "التصدير في النسخة الكاملة");
                Lock.open(requireContext());
                return;
            }
            if (items.isEmpty()) {
                Ui.toast(requireContext(), "المحفظة فاضية");
                return;
            }
            StringBuilder sb = new StringBuilder("domain,status,details\n");
            for (Row r : items) {
                sb.append(q(r.name)).append(',').append(q(r.pill)).append(',')
                        .append(q(r.meta)).append('\n');
            }
            java.io.File f = Export.csv(requireContext(), "domain-radar-portfolio.csv", sb.toString());
            if (f == null) {
                Ui.toast(requireContext(), "تعذر تجهيز الملف");
                return;
            }
            Export.share(requireContext(), f, "تصدير المحفظة");
        } catch (Throwable t) {
            Ui.toast(requireContext(), "تعذر التصدير: " + Safe.describe(t).split("\n")[0]);
        }
    }

    private String q(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private void checkAll() {
        final List<String> domains = store.list(Store.PORTFOLIO);
        if (domains.isEmpty()) return;
        status.setText("جارٍ فحص " + domains.size() + " دومين...");
        Ui.io(() -> {
            final List<Row> fresh = new ArrayList<>();
            long soonest = Long.MAX_VALUE;
            long sum = 0;
            int counted = 0;
            for (String d : domains) {
                Rdap.R r = Rdap.check(d);
                Row row = new Row(d);
                if (r.available()) {
                    row.pill = "متاح الآن";
                    row.meta = "التسجيل انتهى — راجعه فوراً";
                    row.tag = Pills.BAD;
                } else if (r.taken()) {
                    long days = Ui.daysLeft(r.expires);
                    row.meta = "ينتهي " + Ui.shortDate(r.expires);
                    if (days >= 0) {
                        row.pill = "باقي " + days + " يوم";
                        row.tag = days < 7 ? Pills.BAD : (days < 30 ? Pills.AMBER : Pills.OK);
                        soonest = Math.min(soonest, days);
                        sum += days;
                        counted++;
                    } else {
                        row.pill = "—";
                        row.tag = Pills.NONE;
                    }
                } else {
                    row.meta = "تعذر التحقق";
                    row.pill = "—";
                    row.tag = Pills.NONE;
                }
                fresh.add(row);
            }
            final long fSoonest = soonest;
            final long fAvg = counted == 0 ? -1 : sum / counted;
            Ui.main(() -> {
                if (!isAdded()) return;
                items.clear();
                items.addAll(fresh);
                adapter.notifyDataSetChanged();
                statSoon.setText(fSoonest == Long.MAX_VALUE ? "—" : fSoonest + " يوم");
                statAvg.setText(fAvg < 0 ? "—" : fAvg + " يوم");
                status.setText(domains.size() + " دومين في المحفظة");
            });
        });
    }
}
