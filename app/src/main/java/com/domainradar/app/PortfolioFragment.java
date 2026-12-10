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
public class PortfolioFragment extends Fragment {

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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_portfolio, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        store = new Store(requireContext());
        input = v.findViewById(R.id.input);
        status = v.findViewById(R.id.status);
        statSoon = v.findViewById(R.id.statSoon);
        statAvg = v.findViewById(R.id.statAvg);
        empty = v.findViewById(R.id.empty);
        emptyTitle = v.findViewById(R.id.emptyTitle);
        emptySub = v.findViewById(R.id.emptySub);
        v.findViewById(R.id.go).setOnClickListener(x -> addDomain());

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
        if (none) {
            emptyTitle.setText("المحفظة فاضية");
            emptySub.setText("أضف أول دومين عشان تتابع تاريخ الانتهاء.");
        }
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
