package com.domainradar.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Section 1: the daily dropped-domain feed from Namedry (public API, no account). */
public class DropsFragment extends SafeFragment {

    private static final String FEED =
            "https://api.namedry.com/api/drops?min_score=85&available=true&limit=60&sort=best";

    private final List<Row> all = new ArrayList<>();
    private final List<Row> shown = new ArrayList<>();
    private RowAdapter adapter;
    private SwipeRefreshLayout refresh;
    private View skeleton;
    private View empty;
    private TextView emptyTitle;
    private TextView emptySub;
    private View chipAll;
    private View chip95;
    private View chip90;
    private int minScore = 0;
    private android.widget.LinearLayout gate;
    private android.view.View chips;

    @Override
    protected View buildView(@NonNull LayoutInflater inflater, ViewGroup container) {
        return inflater.inflate(R.layout.fragment_drops, container, false);
    }

    @Override
    protected void bind(@NonNull View v) {
        refresh = v.findViewById(R.id.refresh);
        skeleton = v.findViewById(R.id.skeleton);
        empty = v.findViewById(R.id.empty);
        emptyTitle = v.findViewById(R.id.emptyTitle);
        emptySub = v.findViewById(R.id.emptySub);
        gate = v.findViewById(R.id.gate);
        chips = v.findViewById(R.id.chipGroup);
        chipAll = v.findViewById(R.id.chipAll);
        chip95 = v.findViewById(R.id.chip95);
        chip90 = v.findViewById(R.id.chip90);

        RecyclerView list = v.findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new RowAdapter(shown, row -> Detail.show(requireContext(), row.name, row.meta));
        list.setAdapter(adapter);

        chipAll.setOnClickListener(x -> { minScore = 0; applyFilter(); });
        chip95.setOnClickListener(x -> { minScore = 95; applyFilter(); });
        chip90.setOnClickListener(x -> { minScore = 90; applyFilter(); });

        refresh.setOnRefreshListener(() -> {
            if (new Entitlement(requireContext()).canSeeDrops()) load();
            else refresh.setRefreshing(false);
        });
        applyGate();
    }

    @Override
    public void onResume() {
        super.onResume();
        try {
            boolean open = applyGate();
            if (open && all.isEmpty()) load();
        } catch (Throwable t) {
            Safe.attach(getView(), t);
        }
    }

    /** Shows either the feed or the lock card. Returns true when the feed is allowed. */
    private boolean applyGate() {
        boolean open = new Entitlement(requireContext()).canSeeDrops();
        if (gate == null) return open;
        gate.setVisibility(open ? android.view.View.GONE : android.view.View.VISIBLE);
        if (refresh != null) refresh.setVisibility(open ? android.view.View.VISIBLE : android.view.View.GONE);
        if (chips != null) chips.setVisibility(open ? android.view.View.VISIBLE : android.view.View.GONE);
        if (!open && gate.getChildCount() == 0) {
            gate.addView(Lock.card(requireContext(), "الاسقاطات في النسخة الكاملة",
                    "فييد الاسقاطات اليومي مع فلترة الدرجات ودرجة البراند بيفتح مع النسخة الكاملة. "
                            + "بيانات محفظتك وتنبيهاتك زي ما هي."));
        }
        return open;
    }

    private void load() {
        skeleton.setVisibility(View.VISIBLE);
        empty.setVisibility(View.GONE);
        Ui.io(() -> {
            final List<Row> out = new ArrayList<>();
            String err = null;
            try {
                Net.Resp r = Net.get(FEED, 20000);
                if (r.code == 200) {
                    JSONArray arr = new JSONObject(r.body).optJSONArray("domains");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.getJSONObject(i);
                            Row row = new Row(o.optString("domain"));
                            row.score = o.optInt("score");
                            StringBuilder meta = new StringBuilder("براند ").append(o.optInt("brand_score"));
                            String date = o.optString("list_date", "");
                            if (!date.isEmpty()) meta.append(" · سقوط ").append(Ui.shortDate(date));
                            row.meta = meta.toString();
                            row.note = o.optString("brand_note", "");
                            out.add(row);
                        }
                    }
                } else {
                    err = "HTTP " + r.code;
                }
            } catch (Exception e) {
                err = e.getClass().getSimpleName();
            }
            final String ferr = err;
            Ui.main(() -> {
                if (!isAdded()) return;
                skeleton.setVisibility(View.GONE);
                refresh.setRefreshing(false);
                all.clear();
                all.addAll(out);
                if (all.isEmpty()) {
                    emptyTitle.setText(ferr == null ? "مفيش أسماء في القائمة الآن" : "تعذر التحميل");
                    emptySub.setText(ferr == null
                            ? "جرّب تحديث بعد شوية."
                            : "مفيش اتصال بالسيرفر. اسحب لتحت للتحديث تاني.");
                    empty.setVisibility(View.VISIBLE);
                }
                applyFilter();
            });
        });
    }

    private void applyFilter() {
        shown.clear();
        for (Row r : all) {
            if (r.score >= minScore) shown.add(r);
        }
        adapter.notifyDataSetChanged();
        empty.setVisibility(shown.isEmpty() && skeleton.getVisibility() != View.VISIBLE ? View.VISIBLE : View.GONE);
    }
}
