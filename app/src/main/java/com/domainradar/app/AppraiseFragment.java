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

/** Section 3: local scoring of a name against the filter rules, plus the other-extension signal. */
public class AppraiseFragment extends Fragment {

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
                "تقييم محلي شفاف لقواعدك (طول، كلمات، امتداد، شرطة، أرقام، علامات تجارية). ليس تقييماً سوقياً بأسعار.");
        v.findViewById(R.id.go).setOnClickListener(x -> run());
    }

    private void run() {
        String raw = input.getText().toString().trim();
        if (raw.isEmpty()) {
            Ui.toast(requireContext(), "اكتب الاسم");
            return;
        }
        final String domain = Rdap.normalize(raw.contains(".") ? raw : raw + ".com");
        Appraisal.Result r = Appraisal.score(domain);
        StringBuilder sb = new StringBuilder();
        sb.append(domain).append("\n\n");
        sb.append("الدرجة: ").append(r.score).append("/100\n\n");
        for (String n : r.notes) sb.append("• ").append(n).append("\n");
        if (r.trademark) sb.append("\nخطر: الاسم يحتوي علامة تجارية — استبعده.");
        sb.append("\n\nالدرجة للمقارنة بين الأسماء، وليست سعراً. القرار النهائي يحتاج فحص المشترين.");
        result.setText(sb.toString());

        Ui.io(() -> {
            final Rdap.Multi multi = Rdap.otherTlds(domain);
            final java.util.List<Buyers.Site> sites = Buyers.find(domain, multi.taken, 3);
            final Rdap.R reg = Rdap.check(domain);
            Ui.main(() -> {
                if (!isAdded()) return;
                StringBuilder extra = new StringBuilder("\n\n");
                extra.append("الحالة في السجل: ").append(reg.label()).append("\n");
                extra.append("امتدادات أخرى بنفس الاسم: ").append(multi.summary());
                if (!sites.isEmpty()) {
                    extra.append("\n\nإشارات المشتري:\n");
                    for (Buyers.Site s : sites) {
                        extra.append("• .").append(s.tld).append(" — ");
                        if (s.parked) {
                            extra.append("معروض للبيع (مش شركة تشغيل)");
                        } else if (s.title == null || s.title.isEmpty()) {
                            extra.append("موقع شغّال بدون عنوان واضح");
                        } else {
                            extra.append(s.title);
                        }
                        extra.append("\n");
                    }
                    extra.append("\nالقرار يحتاج تتأكد من حجم الشركة بنفسك.");
                }
                result.append(extra.toString());
            });
        });
    }
}
