package com.domainradar.app;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Section 4: build candidate names from a keyword, then check them at the registry. */
public class SuggestFragment extends Fragment {

    private static final String[] SUFFIX = {"ly", "hub", "base", "lab", "forge", "nest", "peak",
            "mint", "zone", "wise", "pro", "now", "app", "kit", "bay", "loop"};

    private EditText input;
    private TextView status;
    private TextView caption;
    private LinearLayout results;
    private View footnote;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_suggest, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        input = v.findViewById(R.id.input);
        status = v.findViewById(R.id.status);
        caption = v.findViewById(R.id.caption);
        results = v.findViewById(R.id.results);
        footnote = v.findViewById(R.id.footnote);
        v.findViewById(R.id.go).setOnClickListener(x -> run());
    }

    private void run() {
        String raw = input.getText().toString().trim().toLowerCase();
        if (raw.isEmpty()) {
            Ui.toast(requireContext(), "اكتب كلمة");
            return;
        }
        final String keyword = raw.replaceAll("[^a-z0-9]", "");
        if (keyword.length() < 3) {
            Ui.toast(requireContext(), "كلمة قصيرة جداً");
            return;
        }
        Set<String> candidates = new LinkedHashSet<>();
        for (String s : SUFFIX) {
            String c = keyword + s;
            if (c.endsWith("si")) continue;
            candidates.add(c + ".com");
        }
        final List<String> list = new ArrayList<>(candidates);
        final int total = Math.min(list.size(), 16);
        results.removeAllViews();
        caption.setVisibility(View.GONE);
        footnote.setVisibility(View.GONE);
        status.setText("جارٍ فحص " + total + " اسم في السجل...");

        Ui.io(() -> {
            Prices.load();
            final List<Row> found = new ArrayList<>();
            for (int i = 0; i < total; i++) {
                Rdap.R r = Rdap.check(list.get(i));
                if (r.available()) {
                    Row row = new Row(r.domain);
                    String p = Prices.price(r.domain);
                    row.pill = p == null ? "متاح" : "$" + p;
                    found.add(row);
                }
            }
            Ui.main(() -> {
                if (!isAdded()) return;
                if (found.isEmpty()) {
                    status.setText("لا يوجد اسم متاح من هذه التركيبة الآن. جرّب كلمة أخرى.");
                    return;
                }
                status.setText("الكلمة: " + keyword);
                caption.setText("متاح الآن (" + found.size() + ")");
                caption.setVisibility(View.VISIBLE);
                for (Row row : found) results.addView(card(row));
                footnote.setVisibility(View.VISIBLE);
            });
        });
    }

    private View card(final Row row) {
        com.google.android.material.card.MaterialCardView c =
                new com.google.android.material.card.MaterialCardView(requireContext());
        c.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface));
        c.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.outline));
        c.setStrokeWidth(Ui.dp(requireContext(), 1));
        c.setRadius(Ui.dp(requireContext(), 16));
        c.setCardElevation(Ui.dp(requireContext(), 2));
        c.setUseCompatPadding(false);
        int ph = Ui.dp(requireContext(), 16);
        int pv = Ui.dp(requireContext(), 12);
        c.setContentPadding(ph, pv, ph, pv);

        LinearLayout rowLayout = new LinearLayout(requireContext());
        rowLayout.setOrientation(LinearLayout.HORIZONTAL);
        rowLayout.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView name = new TextView(requireContext());
        name.setText(row.name);
        name.setTextSize(16);
        name.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        name.setTextColor(ContextCompat.getColor(requireContext(), R.color.text));
        rowLayout.addView(name);

        View spacer = new View(requireContext());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, 1, 1f);
        rowLayout.addView(spacer, slp);

        TextView pill = new TextView(requireContext());
        pill.setText(row.pill);
        pill.setTextSize(11);
        pill.setTypeface(null, Typeface.BOLD);
        pill.setGravity(android.view.Gravity.CENTER);
        pill.setBackgroundResource(R.drawable.pill_ok);
        pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.accent));
        int p = Ui.dp(requireContext(), 9);
        pill.setPadding(p, 0, p, 0);
        rowLayout.addView(pill, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(requireContext(), 22)));

        c.addView(rowLayout);
        c.setOnClickListener(x -> Detail.show(requireContext(), row.name, ""));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(requireContext(), 12);
        c.setLayoutParams(lp);
        return c;
    }
}
