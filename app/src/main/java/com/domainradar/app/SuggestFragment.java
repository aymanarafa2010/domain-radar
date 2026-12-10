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

import com.google.android.material.card.MaterialCardView;

/** Section 4: build candidate names from a keyword, then check them at the registry. */
public class SuggestFragment extends SafeFragment {

    private EditText input;
    private TextView status;
    private TextView caption;
    private LinearLayout results;
    private View footnote;
    private TextView footnoteText;
    private TextView go;

    @Override
    protected View buildView(@NonNull LayoutInflater inflater, ViewGroup container) {
        return inflater.inflate(R.layout.fragment_suggest, container, false);
    }

    @Override
    protected void bind(@NonNull View v) {
        input = v.findViewById(R.id.input);
        status = v.findViewById(R.id.status);
        caption = v.findViewById(R.id.caption);
        results = v.findViewById(R.id.results);
        footnote = v.findViewById(R.id.footnote);
        footnoteText = v.findViewById(R.id.footnoteText);
        go = v.findViewById(R.id.go);
        go.setOnClickListener(x -> run());
    }

    private void run() {
        String raw = input.getText().toString().trim().toLowerCase();
        if (raw.isEmpty()) {
            Ui.toast(requireContext(), "اكتب كلمة");
            return;
        }
        final String keyword = raw.replaceAll("[^a-z]", "");
        if (keyword.length() < 3) {
            Ui.toast(requireContext(), "كلمة قصيرة جداً");
            return;
        }

        results.removeAllViews();
        caption.setVisibility(View.GONE);
        footnote.setVisibility(View.GONE);
        go.setEnabled(false);
        status.setText("جارٍ تجهيز الأسماء من «" + keyword + "»...");

        Ui.io(() -> {
            final Suggest.Result res = Suggest.run(keyword, (done, total) ->
                    Ui.main(() -> {
                        if (!isAdded()) return;
                        status.setText("جارٍ الفحص: " + done + " من " + total);
                    }));
            Ui.main(() -> {
                if (!isAdded()) return;
                go.setEnabled(true);
                render(keyword, res);
            });
        });
    }

    private void render(String keyword, Suggest.Result res) {
        if (res.tried == 0) {
            status.setText("«" + keyword + "» قصيرة أو طويلة زيادة. جرّب كلمة من 3 لـ 14 حرف.");
            return;
        }

        if (res.available == 0) {
            status.setText("جرّبت " + res.tried + " اسم حوالين «" + keyword + "» — مفيش ولا واحد متاح");
            caption.setVisibility(View.GONE);
            footnote.setVisibility(View.VISIBLE);
            footnoteText.setText("من اللي اتجرب: " + join(res.samples)
                    + "\nجرّب كلمة أقصر، أو كلمة مختلفة، أو بص على قسم الاسقاطات.");
            return;
        }

        status.setText("جرّبت " + res.tried + " اسم · لقيت " + res.available + " متاح");
        caption.setText(res.available > res.items.size()
                ? "متاح الآن (" + res.items.size() + " من " + res.available + ") — الأقصر الأول"
                : "متاح الآن (" + res.items.size() + ") — الأقصر الأول");
        caption.setVisibility(View.VISIBLE);
        Entitlement ent = new Entitlement(requireContext());
        int limit = ent.suggestionLimit();
        int shown = 0;
        for (Suggest.Item it : res.items) {
            if (shown >= limit) break;
            results.addView(card(it));
            shown++;
        }
        ent.countSuggestions();
        if (shown < res.items.size()) {
            MaterialCardView lock = Lock.card(requireContext(),
                    "باقي " + (res.items.size() - shown) + " اسم في النسخة الكاملة",
                    "المجاني بيعرض أول " + Plan.FREE_SUGGESTIONS
                            + " أسماء من كل بحث. النسخة الكاملة بتعرض كل الأسماء المتاحة.");
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(requireContext(), 2);
            lock.setLayoutParams(lp);
            results.addView(lock);
        }

        footnote.setVisibility(View.VISIBLE);
        footnoteText.setText("الترتيب: الأقصر الأول، وبعدين اللي مفيش امتدادات تانية مسجلة. "
                + "علامة «شركة على .net» إشارة إن في شركة شغالة على نفس الاسم — راجعها قبل ما تشتري.");
    }

    private String join(java.util.List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (String n : names) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(n);
        }
        return sb.toString();
    }

    private View card(final Suggest.Item item) {
        MaterialCardView c = new MaterialCardView(requireContext());
        c.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface));
        c.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.outline));
        c.setStrokeWidth(Ui.dp(requireContext(), 1));
        c.setRadius(Ui.dp(requireContext(), 16));
        c.setCardElevation(Ui.dp(requireContext(), 2));
        c.setUseCompatPadding(false);
        int ph = Ui.dp(requireContext(), 16);
        int pv = Ui.dp(requireContext(), 12);
        c.setContentPadding(ph, pv, ph, pv);

        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView name = new TextView(requireContext());
        name.setText(item.name);
        name.setTextSize(16);
        name.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        name.setTextColor(ContextCompat.getColor(requireContext(), R.color.text));
        row.addView(name);

        row.addView(new View(requireContext()),
                new LinearLayout.LayoutParams(0, 1, 1f));

        TextView pill = new TextView(requireContext());
        pill.setText(item.price == null ? "متاح" : "$" + item.price);
        pill.setTextSize(11);
        pill.setTypeface(null, Typeface.BOLD);
        pill.setGravity(android.view.Gravity.CENTER);
        pill.setBackgroundResource(R.drawable.pill_ok);
        pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.accent));
        int p = Ui.dp(requireContext(), 9);
        pill.setPadding(p, 0, p, 0);
        row.addView(pill, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(requireContext(), 22)));
        box.addView(row);

        if (item.buyer != null && !item.buyer.isEmpty()) {
            TextView buyer = new TextView(requireContext());
            buyer.setText(item.buyer);
            buyer.setTextSize(12);
            buyer.setTextColor(ContextCompat.getColor(requireContext(), R.color.score));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(requireContext(), 6);
            box.addView(buyer, blp);
        }

        c.addView(box);
        c.setOnClickListener(x -> Detail.show(requireContext(), item.name, ""));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(requireContext(), 12);
        c.setLayoutParams(lp);
        return c;
    }
}
