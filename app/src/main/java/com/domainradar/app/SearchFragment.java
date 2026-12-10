package com.domainradar.app;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/** Section 2 + 3 in one screen: registry status, price, registrar links and the local score. */
public class SearchFragment extends SafeFragment {

    private EditText input;
    private TextView hint;
    private TextView domain;
    private TextView status;
    private TextView priceReg;
    private TextView priceRenew;
    private TextView score;
    private TextView scoreNote1;
    private TextView scoreNote2;
    private TextView buyer;
    private LinearLayout tldRow;
    private LinearLayout regButtons;
    private MaterialCardView resultCard;
    private android.widget.LinearLayout gate;

    @Override
    protected View buildView(@NonNull LayoutInflater inflater, ViewGroup container) {
        return inflater.inflate(R.layout.fragment_search, container, false);
    }

    @Override
    protected void bind(@NonNull View v) {
        input = v.findViewById(R.id.input);
        hint = v.findViewById(R.id.hint);
        domain = v.findViewById(R.id.domain);
        status = v.findViewById(R.id.status);
        priceReg = v.findViewById(R.id.priceReg);
        priceRenew = v.findViewById(R.id.priceRenew);
        score = v.findViewById(R.id.score);
        scoreNote1 = v.findViewById(R.id.scoreNote1);
        scoreNote2 = v.findViewById(R.id.scoreNote2);
        buyer = v.findViewById(R.id.buyer);
        tldRow = v.findViewById(R.id.tldRow);
        regButtons = v.findViewById(R.id.regButtons);
        resultCard = v.findViewById(R.id.resultCard);
        gate = v.findViewById(R.id.gate);
        v.findViewById(R.id.go).setOnClickListener(x -> run());
    }

    private void run() {
        String raw = input.getText().toString().trim();
        if (raw.isEmpty()) {
            Ui.toast(requireContext(), "اكتب اسم الدومين");
            return;
        }
        final Entitlement ent = new Entitlement(requireContext());
        if (!ent.canCheck()) {
            showLock();
            return;
        }
        gate.setVisibility(android.view.View.GONE);
        final String d = Rdap.normalize(raw.contains(".") ? raw : raw + ".com");
        hint.setText("جارٍ الفحص...");
        resultCard.setVisibility(View.GONE);

        Ui.io(() -> {
            Prices.load();
            final Rdap.R reg = Rdap.check(d);
            final Rdap.Multi multi = Rdap.otherTlds(d);
            final List<Buyers.Site> sites = Buyers.find(d, multi.taken, 3);
            final Appraisal.Result appraisal = Appraisal.score(d);
            final String regPrice = Prices.price(d);
            final String renewPrice = Prices.renewal(d);

            Ui.main(() -> {
                if (!isAdded()) return;
                hint.setText("الحالة من سجل النطاقات مباشرة، والسعر من Porkbun، والتقييم محلي.");
                domain.setText(d);
                status.setText(reg.label());
                Pills.apply(status, reg.available() ? Pills.OK : (reg.taken() ? Pills.BAD : Pills.AMBER));

                priceReg.setText(regPrice == null ? "—" : "$" + regPrice);
                priceRenew.setText(renewPrice == null ? "—" : "$" + renewPrice);

                score.setText(String.valueOf(appraisal.score));
                StringBuilder a = new StringBuilder();
                StringBuilder b = new StringBuilder();
                int i = 0;
                for (String n : appraisal.notes) {
                    if (i < 2) {
                        if (a.length() > 0) a.append(" · ");
                        a.append(n);
                    } else if (i < 4) {
                        if (b.length() > 0) b.append(" · ");
                        b.append(n);
                    }
                    i++;
                }
                scoreNote1.setText(a.toString());
                scoreNote2.setText(b.toString());

                tldRow.removeAllViews();
                if (multi.taken.isEmpty()) {
                    TextView none = new TextView(requireContext());
                    none.setText(multi.checked == 0 ? "تعذر الفحص" : "مفيش أي امتداد آخر مسجل");
                    none.setTextSize(13);
                    none.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted));
                    tldRow.addView(none);
                } else {
                    for (String t : multi.taken) tldRow.addView(pill("." + t));
                    TextView count = new TextView(requireContext());
                    count.setText("  " + multi.taken.size() + " من " + multi.checked);
                    count.setTextSize(13);
                    count.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted));
                    tldRow.addView(count);
                }

                if (!ent.full()) {
                    buyer.setText("إشارات المشتري في النسخة الكاملة — اضغط للتفعيل.");
                    buyer.setTextColor(ContextCompat.getColor(requireContext(), R.color.score));
                    buyer.setVisibility(View.VISIBLE);
                    buyer.setOnClickListener(x -> Lock.open(requireContext()));
                } else if (sites.isEmpty()) {
                    buyer.setVisibility(View.GONE);
                } else {
                    StringBuilder sb = new StringBuilder("إشارات المشتري: ");
                    for (Buyers.Site s : sites) {
                        sb.append(".").append(s.tld).append(" — ");
                        sb.append(s.parked ? "معروض للبيع" : (s.title.isEmpty() ? "موقع شغّال" : s.title));
                        sb.append("  ");
                    }
                    buyer.setText(sb.toString().trim());
                    buyer.setVisibility(View.VISIBLE);
                }

                regButtons.removeAllViews();
                for (int k = 0; k < Registrars.ALL.length; k++) {
                    final Registrars.Reg r = Registrars.ALL[k];
                    MaterialButton btn = new MaterialButton(requireContext());
                    btn.setText(r.name);
                    btn.setAllCaps(false);
                    btn.setTextSize(13);
                    btn.setTypeface(null, Typeface.BOLD);
                    btn.setCornerRadius(Ui.dp(requireContext(), 12));
                    btn.setInsetTop(0);
                    btn.setInsetBottom(0);
                    btn.setMinimumHeight(Ui.dp(requireContext(), 44));
                    if (k == 0) {
                        btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                                ContextCompat.getColor(requireContext(), R.color.accent)));
                        btn.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_accent));
                    } else {
                        btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                                android.graphics.Color.TRANSPARENT));
                        btn.setStrokeWidth(Ui.dp(requireContext(), 1));
                        btn.setStrokeColor(android.content.res.ColorStateList.valueOf(
                                ContextCompat.getColor(requireContext(), R.color.outline)));
                        btn.setTextColor(ContextCompat.getColor(requireContext(), R.color.text));
                    }
                    btn.setOnClickListener(x -> Ui.open(requireContext(), r.url(d)));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                            Ui.dp(requireContext(), 44), 1f);
                    if (k > 0) lp.setMarginStart(Ui.dp(requireContext(), 8));
                    regButtons.addView(btn, lp);
                }

                resultCard.setVisibility(View.VISIBLE);
                ent.countCheck();
            });
        });
    }

    private void showLock() {
        try {
            gate.removeAllViews();
            gate.addView(Lock.card(requireContext(), "الفحص المجاني خلص",
                    "المجاني فيه " + Plan.FREE_DOMAIN_CHECKS + " فحص. النسخة الكاملة بتفتح فحص من غير حد، "
                            + "مع التقييم وإشارات المشتري."));
            gate.setVisibility(android.view.View.VISIBLE);
            resultCard.setVisibility(android.view.View.GONE);
            hint.setText("افتح النسخة الكاملة وتقدر تفحص أي عدد.");
        } catch (Throwable t) {
            Ui.toast(requireContext(), "الفحص المجاني خلص");
        }
    }

    private TextView pill(String text) {
        TextView t = new TextView(requireContext());
        t.setText(text);
        t.setTextSize(11);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundResource(R.drawable.pill_ok);
        t.setTextColor(ContextCompat.getColor(requireContext(), R.color.accent));
        int h = Ui.dp(requireContext(), 22);
        int p = Ui.dp(requireContext(), 9);
        t.setPadding(p, 0, p, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, h);
        lp.setMarginEnd(Ui.dp(requireContext(), 8));
        t.setLayoutParams(lp);
        return t;
    }
}
