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
public class DropsFragment extends Fragment {

    private static final String FEED =
            "https://api.namedry.com/api/drops?min_score=90&available=true&limit=60&sort=best";

    private final List<DomainItem> items = new ArrayList<>();
    private DomainAdapter adapter;
    private SwipeRefreshLayout refresh;
    private TextView empty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        refresh = v.findViewById(R.id.refresh);
        empty = v.findViewById(R.id.empty);
        RecyclerView rv = v.findViewById(R.id.list);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new DomainAdapter(items, item -> Detail.show(requireContext(), item.name, item.meta));
        rv.setAdapter(adapter);
        refresh.setOnRefreshListener(this::load);
        load();
    }

    private void load() {
        if (refresh == null) return;
        refresh.setRefreshing(true);
        empty.setVisibility(View.GONE);
        Ui.io(() -> {
            final List<DomainItem> out = new ArrayList<>();
            String err = null;
            try {
                Net.Resp r = Net.get(FEED, 20000);
                if (r.code == 200) {
                    JSONArray arr = new JSONObject(r.body).optJSONArray("domains");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.getJSONObject(i);
                            String name = o.optString("domain");
                            StringBuilder meta = new StringBuilder();
                            meta.append("درجة الاسم: ").append(o.optInt("score"));
                            if (!o.isNull("brand_score")) meta.append(" · براند: ").append(o.optInt("brand_score"));
                            String note = o.optString("brand_note", "");
                            if (!note.isEmpty()) meta.append("\n").append(note);
                            String date = o.optString("list_date", "");
                            if (!date.isEmpty()) meta.append("\nتاريخ السقوط: ").append(Ui.shortDate(date));
                            out.add(new DomainItem(name, meta.toString()));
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
                if (!isAdded() || refresh == null) return;
                items.clear();
                items.addAll(out);
                adapter.notifyDataSetChanged();
                refresh.setRefreshing(false);
                if (items.isEmpty()) {
                    empty.setText(ferr == null ? "لا توجد أسماء في القائمة الآن" : "تعذر التحميل: " + ferr);
                    empty.setVisibility(View.VISIBLE);
                }
            });
        });
    }
}
