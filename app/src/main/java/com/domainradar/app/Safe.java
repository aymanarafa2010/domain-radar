package com.domainradar.app;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/** Turns a failure into something the user can read and send, instead of a silent crash. */
public class Safe {

    /** Short, readable description: type, message and the first few frames. */
    public static String describe(Throwable t) {
        if (t == null) return "خطأ غير معروف";
        StringBuilder sb = new StringBuilder();
        sb.append(t.getClass().getName());
        if (t.getMessage() != null) sb.append(": ").append(t.getMessage());
        StackTraceElement[] st = t.getStackTrace();
        for (int i = 0; i < Math.min(8, st.length); i++) {
            sb.append("\n  at ").append(st[i].toString());
        }
        Throwable cause = t.getCause();
        if (cause != null && cause != t) {
            sb.append("\nCaused by: ").append(cause.getClass().getName());
            if (cause.getMessage() != null) sb.append(": ").append(cause.getMessage());
        }
        return sb.toString();
    }

    private static TextView errorText(Context c, Throwable t) {
        TextView tv = new TextView(c);
        tv.setText("حصل خطأ في الشاشة دي:\n\n" + describe(t));
        tv.setTextSize(12);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextColor(ContextCompat.getColor(c, R.color.text));
        tv.setBackgroundColor(ContextCompat.getColor(c, R.color.surface));
        int p = Ui.dp(c, 14);
        tv.setPadding(p, p, p, p);
        tv.setTextDirection(View.TEXT_DIRECTION_LTR);
        return tv;
    }

    /** Standalone view shown when a screen could not be built at all. */
    public static View errorView(Context c, Throwable t) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(ContextCompat.getColor(c, R.color.bg));
        int p = Ui.dp(c, 16);
        box.setPadding(p, p, p, p);

        TextView title = new TextView(c);
        title.setText("الشاشة دي مش قادرة تفتح");
        title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(c, R.color.warn));
        title.setGravity(Gravity.START);
        box.addView(title);

        TextView hint = new TextView(c);
        hint.setText("انسخ النص ده وابعتهولنا.");
        hint.setTextSize(13);
        hint.setTextColor(ContextCompat.getColor(c, R.color.muted));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(c, 6);
        box.addView(hint, hlp);

        ScrollView sv = new ScrollView(c);
        sv.addView(errorText(c, t));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.topMargin = Ui.dp(c, 12);
        box.addView(sv, slp);
        return box;
    }

    /** Adds the error under an existing screen so the rest of the app keeps working. */
    public static void attach(View root, Throwable t) {
        if (!(root instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) root;
        try {
            g.addView(errorText(root.getContext(), t));
        } catch (Throwable ignored) {
        }
    }
}
