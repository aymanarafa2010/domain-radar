package com.domainradar.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** Section 2: availability check, live price and a direct registration link for any name. */
public class RegisterFragment extends Fragment {

    private EditText input;
    private TextView result;
    private LinearLayout actions;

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
        actions = v.findViewById(R.id.actions);
        ((TextView) v.findViewById(R.id.sub)).setText(
                "اكتب الاسم مع الامتداد (مثال: myname.com) — الفحص من سجل النطاقات مباشرة");
        v.findViewById(R.id.go).setOnClickListener(x -> check());
        result.setText("جاهز. اضغط افحص.");
    }

    private void check() {
        final String raw = input.getText().toString().trim();
        if (raw.isEmpty()) {
            Ui.toast(requireContext(), "اكتب اسم الدومين");
            return;
        }
        final String domain = Rdap.normalize(raw.contains(".") ? raw : raw + ".com");
        result.setText("جارٍ الفحص...");
        actions.removeAllViews();
        Ui.io(() -> {
            Prices.load();
            final Rdap.R r = Rdap.check(domain);
            final String priceText = Prices.summary(domain);
            Ui.main(() -> {
                if (!isAdded()) return;
                StringBuilder sb = new StringBuilder();
                sb.append(domain).append("\n\n");
                sb.append("الحالة: ").append(r.label());
                if (r.taken() && r.expires != null) sb.append("\nينتهي: ").append(Ui.shortDate(r.expires));
                if (r.taken() && r.registrar != null) sb.append("\nالمسجل: ").append(r.registrar);
                if (r.state == Rdap.UNKNOWN) sb.append("\nتعذر التحقق (").append(r.error).append(") — جرّب مرة أخرى");
                if (r.available()) {
                    sb.append("\n\n").append(priceText.isEmpty() ? "السعر غير متوفر لهذا الامتداد" : priceText);
                    sb.append("\n\nالتسجيل سنة أولى. التجديد غالباً أغلى — بص على سعر التجديد قبل ما تشتري.");
                }
                result.setText(sb.toString());

                for (final Registrars.Reg reg : Registrars.ALL) {
                    Button b = new Button(requireContext());
                    b.setText(reg.name);
                    b.setAllCaps(false);
                    b.setOnClickListener(x -> Ui.open(requireContext(), reg.url(domain)));
                    actions.addView(b);
                }
            });
        });
    }
}
