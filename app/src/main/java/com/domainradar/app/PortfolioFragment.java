package com.domainradar.app;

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

/** Section 5: my portfolio with expiry and days left, read from the registry. */
public class PortfolioFragment extends Fragment {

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
        status.setText("اضغط على الاسم لعرض التفاصيل، واضغط مطولاً للحذف.");
        v.findViewById(R.id.go).setOnClickListener(x -> addDomain());

        Button checkAll = new Button(requireContext());
        checkAll.setText("افحص الانتهاء");
        checkAll.setAllCaps(false);
        checkAll.setOnClickListener(x -> checkAll());
        ((android.widget.LinearLayout) v.findViewById(R.id.actions)).addView(checkAll);

        RecyclerView rv = v.findViewById(R.id.list);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new DomainAdapter(items, item -> Detail.show(requireContext(), item.name, item.meta));
        adapter.setOnLongClick(this::confirmRemove);
        rv.setAdapter(adapter);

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

    private void confirmRemove(final DomainItem item) {
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("حذف من المحفظة؟")
                .setMessage(item.name)
                .setPositiveButton("حذف", (d, w) -> {
                    store.remove(Store.PORTFOLIO, item.name);
                    render();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void render() {
        items.clear();
        for (String d : store.list(Store.PORTFOLIO)) items.add(new DomainItem(d, "لم يُفحص بعد"));
        if (adapter != null) adapter.notifyDataSetChanged();
        if (items.isEmpty() && status != null) status.setText("المحفظة فاضية. أضف أول دومين.");
    }

    private void checkAll() {
        final List<String> domains = store.list(Store.PORTFOLIO);
        if (domains.isEmpty()) return;
        if (status != null) status.setText("جارٍ فحص " + domains.size() + " دومين...");
        Ui.io(() -> {
            final List<DomainItem> fresh = new ArrayList<>();
            for (String d : domains) {
                Rdap.R r = Rdap.check(d);
                String meta;
                if (r.available()) {
                    meta = "متاح الآن — يعني التسجيل انتهى! راجعه فوراً";
                } else if (r.taken()) {
                    long days = Ui.daysLeft(r.expires);
                    meta = "ينتهي: " + Ui.shortDate(r.expires);
                    if (days >= 0) meta += "  (باقي " + days + " يوم)";
                    if (r.registrar != null) meta += "\nالمسجل: " + r.registrar;
                } else {
                    meta = "تعذر التحقق (" + (r.error == null ? "?" : r.error) + ")";
                }
                fresh.add(new DomainItem(d, meta));
            }
            Ui.main(() -> {
                if (!isAdded()) return;
                items.clear();
                items.addAll(fresh);
                if (adapter != null) adapter.notifyDataSetChanged();
                if (status != null) status.setText(domains.size() + " دومين في المحفظة");
            });
        });
    }
}
