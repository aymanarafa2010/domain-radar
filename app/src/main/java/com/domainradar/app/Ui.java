package com.domainradar.app;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Ui {

    private static final ExecutorService POOL = Executors.newFixedThreadPool(6);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Application context, set once at startup so background failures can be reported. */
    public static Context APP;

    /** Runs work off the main thread; a failure is reported on screen instead of crashing. */
    public static void io(Runnable r) {
        POOL.execute(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                android.util.Log.e("DomainRadar", "background task failed", t);
                final String shortMsg = Safe.describe(t).split("\n")[0];
                MAIN.post(() -> {
                    if (APP != null) Toast.makeText(APP, "خطأ: " + shortMsg, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    public static void main(Runnable r) {
        MAIN.post(r);
    }

    public static void toast(Context c, String msg) {
        if (c == null) return;
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    public static void open(Context c, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            toast(c, "لا يمكن فتح الرابط");
        }
    }

    public static int dp(Context c, int value) {
        return (int) (value * c.getResources().getDisplayMetrics().density);
    }

    /** Local time "yyyy-MM-dd HH:mm" for "last checked" lines. */
    public static String stamp() {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US);
        return f.format(new java.util.Date());
    }

    /** "2027-01-09T12:00:00Z" -> "2027-01-09" */
    public static String shortDate(String iso) {
        if (iso == null) return "";
        int t = iso.indexOf('T');
        return t > 0 ? iso.substring(0, t) : iso;
    }

    /** Days between now and an ISO instant, or -1 when it cannot be parsed. */
    public static long daysLeft(String iso) {
        if (iso == null) return -1;
        try {
            String s = iso.endsWith("Z") ? iso.substring(0, iso.length() - 1) : iso;
            int dot = s.indexOf('.');
            if (dot > 0) s = s.substring(0, dot);
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            java.util.Date d = f.parse(s);
            if (d == null) return -1;
            return (d.getTime() - System.currentTimeMillis()) / 86400000L;
        } catch (Exception e) {
            return -1;
        }
    }
}
