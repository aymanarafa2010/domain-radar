package com.domainradar.app;

import android.widget.TextView;

import androidx.core.content.ContextCompat;

/** Applies one of the three pill looks used across the app. */
public class Pills {

    public static final int NONE = 0, OK = 1, BAD = 2, AMBER = 3;

    public static void apply(TextView v, int kind) {
        switch (kind) {
            case OK:
                v.setBackgroundResource(R.drawable.pill_ok);
                v.setTextColor(ContextCompat.getColor(v.getContext(), R.color.accent));
                break;
            case BAD:
                v.setBackgroundResource(R.drawable.pill_bad);
                v.setTextColor(ContextCompat.getColor(v.getContext(), R.color.warn));
                break;
            case AMBER:
                v.setBackgroundResource(R.drawable.pill_amber);
                v.setTextColor(ContextCompat.getColor(v.getContext(), R.color.score));
                break;
            default:
                v.setBackground(null);
                v.setTextColor(ContextCompat.getColor(v.getContext(), R.color.muted));
                break;
        }
    }
}
