package com.domainradar.app;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

/** The one "this needs the full version" card used on every gated screen. */
public class Lock {

    public static MaterialCardView card(Context c, String title, String body) {
        MaterialCardView card = new MaterialCardView(c);
        card.setCardBackgroundColor(ContextCompat.getColor(c, R.color.surface));
        card.setStrokeColor(ContextCompat.getColor(c, R.color.outline));
        card.setStrokeWidth(Ui.dp(c, 1));
        card.setRadius(Ui.dp(c, 16));
        card.setCardElevation(Ui.dp(c, 2));
        card.setUseCompatPadding(false);
        int ph = Ui.dp(c, 16);
        int pv = Ui.dp(c, 14);
        card.setContentPadding(ph, pv, ph, pv);

        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = new ImageView(c);
        icon.setImageResource(R.drawable.ic_lock);
        icon.setColorFilter(ContextCompat.getColor(c, R.color.score));
        head.addView(icon, new LinearLayout.LayoutParams(Ui.dp(c, 18), Ui.dp(c, 18)));

        TextView t = new TextView(c);
        t.setText(title);
        t.setTextSize(15);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(ContextCompat.getColor(c, R.color.text));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.setMarginStart(Ui.dp(c, 8));
        head.addView(t, tlp);
        box.addView(head);

        TextView b = new TextView(c);
        b.setText(body);
        b.setTextSize(13);
        b.setTextColor(ContextCompat.getColor(c, R.color.muted));
        b.setLineSpacing(Ui.dp(c, 1), 1f);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(c, 8);
        box.addView(b, blp);

        MaterialButton go = new MaterialButton(c);
        go.setText("افتح النسخة الكاملة");
        go.setAllCaps(false);
        go.setTextSize(13);
        go.setTypeface(null, Typeface.BOLD);
        go.setCornerRadius(Ui.dp(c, 12));
        go.setInsetTop(0);
        go.setInsetBottom(0);
        go.setMinimumHeight(Ui.dp(c, 42));
        go.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(c, R.color.accent)));
        go.setTextColor(ContextCompat.getColor(c, R.color.on_accent));
        go.setOnClickListener(v -> open(v.getContext()));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 42));
        glp.topMargin = Ui.dp(c, 12);
        box.addView(go, glp);

        card.addView(box);
        return card;
    }

    /** Opens the subscription screen from anywhere inside the app. */
    public static void open(Context c) {
        try {
            Activity a = activity(c);
            if (a instanceof MainActivity) {
                ((MainActivity) a).openPlan();
            } else {
                Ui.toast(c, "افتح شاشة الاشتراك من زر التاج فوق");
            }
        } catch (Throwable t) {
            Ui.toast(c, "تعذر فتح شاشة الاشتراك");
        }
    }

    private static Activity activity(Context c) {
        Context x = c;
        while (x instanceof ContextWrapper) {
            if (x instanceof Activity) return (Activity) x;
            x = ((ContextWrapper) x).getBaseContext();
        }
        return null;
    }
}
