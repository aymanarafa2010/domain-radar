package com.domainradar.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Background check of the watch list; notifies once when a watched name gets registered. */
public class AlertWorker extends Worker {

    public static final String CHANNEL = "watch_alerts";
    private static final String WORK = "watch-check";

    public AlertWorker(@NonNull Context c, @NonNull WorkerParameters p) {
        super(c, p);
    }

    public static void schedule(Context c) {
        Constraints cons = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(AlertWorker.class, 6, TimeUnit.HOURS)
                .setConstraints(cons)
                .build();
        WorkManager.getInstance(c).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            return check();
        } catch (Throwable t) {
            android.util.Log.e("DomainRadar", "alert check failed", t);
            return Result.success();
        }
    }

    private Result check() {
        Context ctx = getApplicationContext();
        Store store = new Store(ctx);
        List<String> watch = store.list(Store.WATCH);
        if (watch.isEmpty()) return Result.success();
        SharedPreferences flags = ctx.getSharedPreferences("domain_tools", Context.MODE_PRIVATE);
        int sent = 0;
        for (String d : watch) {
            Rdap.R r = Rdap.check(d);
            if (!r.taken()) continue;
            if (flags.getBoolean("alerted_" + d, false)) continue;
            notifyRegistered(ctx, d, r);
            flags.edit().putBoolean("alerted_" + d, true).apply();
            if (++sent >= 3) break;
        }
        return Result.success();
    }

    private static void notifyRegistered(Context ctx, String domain, Rdap.R r) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "تنبيهات الدومينات",
                    NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(ch);
        }
        Intent i = new Intent(ctx, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) piFlags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(ctx, domain.hashCode(), i, piFlags);

        String extra = r.expires == null ? "" : " — ينتهي " + Ui.shortDate(r.expires);
        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("تم تسجيل اسم من قائمتك")
                .setContentText(domain + extra)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(domain + extra))
                .setContentIntent(pi)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(ctx).notify(domain.hashCode(), b.build());
        } catch (SecurityException ignored) {
            // notification permission not granted yet
        }
    }
}
