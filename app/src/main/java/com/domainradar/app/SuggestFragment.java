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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Section 4: build candidate names from a keyword, then check them at the registry. */
public class SuggestFragment extends Fragment {

    private static final String[] SUFFIX = {"ly", "hub", "base", "lab", "forge", "nest", "peak",
            "mint", "zone", "wise", "pro", "now", "app", "kit", "bay", "loop"};

    private EditText input;
    private TextView result;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_input, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        input = v.findViewById(R.id.input);
        result = v.findViewById(R.id.result);
        ((TextView) v.findViewById(R.id.sub)).setText(
                "اكتب كلمة أو كلمتين (مثال: solar). التطبيق يبني أسماء .com ويفحصها في السجل — المتاح فقط يظهر.");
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
        result.setText("جارٍ بناء الأسماء وفحص " + Math.min(list.size(), 16) + " اسم في السجل...");
        Ui.io(() -> {
            Prices.load();
            final List<String> available = new ArrayList<>();
            for (int i = 0; i < Math.min(list.size(), 16); i++) {
                Rdap.R r = Rdap.check(list.get(i));
                if (r.available()) available.add(r.domain);
            }
            Ui.main(() -> {
                if (!isAdded()) return;
                if (available.isEmpty()) {
                    result.setText("لا يوجد اسم متاح من هذه التركيبة الآن.\nجرّب كلمة أخرى.");
                    return;
                }
                StringBuilder sb = new StringBuilder("متاح الآن (" + available.size() + "):\n\n");
                for (String d : available) {
                    String p = Prices.price(d);
                    sb.append("• ").append(d);
                    if (p != null) sb.append("  —  $").append(p);
                    sb.append("\n");
                }
                sb.append("\nاضغط على الاسم من قسم «التسجيل» لرابط الشراء.\n");
                sb.append("تنبيه: هذه أسماء مقترحة، وليست مفحوصة من ناحية وجود شركة تشتريها.");
                result.setText(sb.toString());
            });
        });
    }
}
