package com.domainradar.app;

import android.app.Application;
import android.content.Intent;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Last line of defence: an uncaught error is written to a file and shown on screen with its exact
 * text, so the user can copy it instead of just seeing the app close.
 */
public class DomainRadarApp extends Application {

    public static final String CRASH_FILE = "last_crash.txt";

    @Override
    public void onCreate() {
        super.onCreate();
        Ui.APP = getApplicationContext();
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            final String text = Safe.describe(error);
            try {
                FileOutputStream out = new FileOutputStream(new File(getFilesDir(), CRASH_FILE));
                out.write(text.getBytes("UTF-8"));
                out.close();
            } catch (Throwable ignored) {
            }
            try {
                Intent i = new Intent(this, CrashActivity.class);
                i.putExtra(CrashActivity.EXTRA_ERROR, text);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                Thread.sleep(500);
            } catch (Throwable ignored) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, error);
            } else {
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(10);
            }
        });
    }
}
