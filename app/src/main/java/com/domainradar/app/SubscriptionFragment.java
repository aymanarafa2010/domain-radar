package com.domainradar.app;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;

/** Trial status, what the full version unlocks, and the license key box. */
public class SubscriptionFragment extends SafeFragment {

    private TextView pill;
    private TextView title;
    private TextView days;
    private TextView daysLabel;
    private TextView note;
    private TextView keyStatus;
    private LinearProgressIndicator bar;
    private LinearLayout features;
    private EditText key;

    private static final String[][] FEATURES = {
            {"اقتراحات كاملة", "كل الأسماء المتاحة، مش أول 3 بس"},
            {"اسقاطات اليوم", "الفييد كامل مع فلترة الدرجات"},
            {"إشارات المشتري", "مين معروض للبيع على نفس الاسم"},
            {"تصدير المحفظة", "ملف CSV يفتح على Excel وGoogle Sheets"}
    };

    @Override
    protected View buildView(@NonNull LayoutInflater inflater, ViewGroup container) {
        return inflater.inflate(R.layout.fragment_subscription, container, false);
    }

    @Override
    protected void bind(@NonNull View v) {
        pill = v.findViewById(R.id.planPill);
        title = v.findViewById(R.id.planTitle);
        days = v.findViewById(R.id.planDays);
        daysLabel = v.findViewById(R.id.planDaysLabel);
        note = v.findViewById(R.id.planNote);
        keyStatus = v.findViewById(R.id.planKeyStatus);
        bar = v.findViewById(R.id.planBar);
        features = v.findViewById(R.id.planFeatures);
        key = v.findViewById(R.id.planKey);
        v.findViewById(R.id.planActivate).setOnClickListener(x -> activate());
        ((TextView) v.findViewById(R.id.planPayAmount)).setText(Plan.PAY_AMOUNT);
        ((TextView) v.findViewById(R.id.planPayAmountNote)).setText(Plan.PAY_AMOUNT_NOTE);
        ((TextView) v.findViewById(R.id.planInstapay)).setText(Plan.INSTAPAY);
        ((TextView) v.findViewById(R.id.planInstapayIntl)).setText(Plan.INSTAPAY_INTL);
        ((TextView) v.findViewById(R.id.planPaypal)).setText(Plan.PAYPAL);
        v.findViewById(R.id.planCopyInstapay).setOnClickListener(x -> copy("InstaPay", Plan.INSTAPAY));
        v.findViewById(R.id.planCopyPaypal).setOnClickListener(x -> copy("PayPal", Plan.PAYPAL));
        ((TextView) v.findViewById(R.id.planFree)).setText("بعد التجربة، المجاني بيفضل فيه "
                + Plan.FREE_DOMAIN_CHECKS + " فحص دومين و" + Plan.FREE_SUGGESTIONS
                + " اقتراحات. بياناتك ومحفظتك بتفضل زي ما هي.");
        render();
    }

    @Override
    public void onResume() {
        super.onResume();
        try {
            render();
        } catch (Throwable t) {
            Safe.attach(getView(), t);
        }
    }

    private void activate() {
        Entitlement e = new Entitlement(requireContext());
        String typed = key.getText().toString();
        if (typed.trim().isEmpty()) {
            showKeyStatus("اكتب المفتاح الأول.", false);
            return;
        }
        if (e.activate(typed)) {
            key.setText("");
            showKeyStatus("تم التفعيل. النسخة الكاملة مفتوحة على الجهاز ده.", true);
            render();
        } else {
            String reason = e.lastReason();
            android.util.Log.w("DomainRadar", "license rejected: " + reason
                    + " input=" + License.mask(typed));
            showKeyStatus("المفتاح مش صح: " + why(reason)
                    + "\n(كود: " + reason + ")", false);
        }
    }

    /** The same codes License returns, in words the user can act on. */
    private String why(String reason) {
        if (reason == null) return "";
        if (License.EMPTY.equals(reason)) return "اكتب المفتاح الأول";
        if (License.LENGTH_WRONG.equals(reason)) return "المفتاح ناقص أو فيه حروف زيادة";
        if (License.PREFIX_WRONG.equals(reason)) return "المفتاح لازم يبدأ بـ DR";
        if (License.BAD_CHARS.equals(reason)) return "فيه حروف مش مسموحة في المفتاح";
        if (License.CHECKSUM_WRONG.equals(reason)) return "فيه حرف أو رقم غلط، راجع المفتاح";
        return "مش متطابق";
    }

    private void showKeyStatus(String text, boolean ok) {
        keyStatus.setText(text);
        keyStatus.setTextColor(ContextCompat.getColor(requireContext(),
                ok ? R.color.accent : R.color.warn));
        keyStatus.setVisibility(View.VISIBLE);
    }

    /** Puts the number or the link on the clipboard, so paying is one tap away. */
    private void copy(String label, String value) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText(label, value));
            Ui.toast(requireContext(), "اتنسخ: " + value);
        } catch (Throwable t) {
            Ui.toast(requireContext(), "مش قادر أنسخ، اكتبه بإيدك.");
        }
    }

    private void render() {
        Entitlement e = new Entitlement(requireContext());
        int state = e.state();

        if (state == Entitlement.PREMIUM) {
            pill.setText("مفعّل");
            Pills.apply(pill, Pills.OK);
            title.setText("النسخة الكاملة");
            days.setText("∞");
            daysLabel.setText("كل حاجة مفتوحة على الجهاز ده");
            bar.setMax(Plan.TRIAL_DAYS);
            bar.setProgress(Plan.TRIAL_DAYS);
            if (e.accountPremium()) {
                note.setText("مفعّلة على حسابك، وبتتفتح على أي جهاز تدخل بيه.");
            } else {
                note.setText(e.license().isEmpty()
                        ? "مفعّلة على الجهاز ده."
                        : "مفعّلة بالمفتاح " + e.license());
            }
        } else if (state == Entitlement.TRIAL) {
            pill.setText("تجربة");
            Pills.apply(pill, Pills.AMBER);
            title.setText("التجربة المجانية");
            days.setText(String.valueOf(e.trialDaysLeft()));
            daysLabel.setText("يوم باقي من " + Plan.TRIAL_DAYS);
            bar.setMax(Plan.TRIAL_DAYS);
            bar.setProgress(e.trialDay());
            note.setText("التجربة بتبدأ من أول تشغيل على الجهاز، وبتتقفل لوحدها بعد "
                    + Plan.TRIAL_DAYS + " يوم. كل حاجة مفتوحة دلوقتي.");
        } else {
            pill.setText("انتهت");
            Pills.apply(pill, Pills.BAD);
            title.setText("التجربة خلصت");
            days.setText("0");
            daysLabel.setText("يوم باقي — النسخة الكاملة مقفولة");
            bar.setMax(Plan.TRIAL_DAYS);
            bar.setProgress(0);
            note.setText("محفظتك وبياناتك زي ما هي. اللي مقفول هو الميزات المدفوعة بس.");
        }

        features.removeAllViews();
        boolean open = e.full();
        for (String[] f : FEATURES) {
            features.addView(featureRow(f[0], f[1], open));
        }
    }

    private View featureRow(String name, String sub, boolean open) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        int pad = Ui.dp(requireContext(), 12);
        row.setPadding(pad, pad, pad, pad);
        row.setBackgroundResource(R.drawable.bg_input);

        ImageView icon = new ImageView(requireContext());
        icon.setImageResource(open ? R.drawable.ic_check : R.drawable.ic_lock);
        icon.setColorFilter(ContextCompat.getColor(requireContext(),
                open ? R.color.accent : R.color.dim));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                Ui.dp(requireContext(), 18), Ui.dp(requireContext(), 18));
        ilp.topMargin = Ui.dp(requireContext(), 1);
        row.addView(icon, ilp);

        LinearLayout texts = new LinearLayout(requireContext());
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginStart(Ui.dp(requireContext(), 10));

        TextView n = new TextView(requireContext());
        n.setText(name);
        n.setTextSize(14);
        n.setTypeface(null, Typeface.BOLD);
        n.setTextColor(ContextCompat.getColor(requireContext(), R.color.text));
        texts.addView(n);

        TextView s = new TextView(requireContext());
        s.setText(sub);
        s.setTextSize(12);
        s.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(requireContext(), 2);
        texts.addView(s, slp);

        row.addView(texts, tlp);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(requireContext(), 8);
        row.setLayoutParams(lp);
        return row;
    }
}
