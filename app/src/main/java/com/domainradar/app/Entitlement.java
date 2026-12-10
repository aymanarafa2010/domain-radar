package com.domainradar.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;

import java.security.MessageDigest;

/**
 * Trial and premium state, kept on the phone.
 *
 * The trial start is the earliest of two sources: the value saved here and the package's own
 * first install time. So clearing the app data does not restart the trial, because the install
 * time survives it. A full uninstall and reinstall does reset it; nothing local can prevent
 * that, and a server check or a license check is what closes that hole later.
 *
 * The clock can be moved backwards on a phone. To keep that from extending the trial, every
 * read remembers the latest wall clock it has seen and never counts as earlier than that.
 */
public class Entitlement {

    public static final int TRIAL = 0;
    public static final int FREE = 1;
    public static final int PREMIUM = 2;

    private static final String FILE = "entitlement";
    private static final String K_TRIAL_START = "trial_start";
    private static final String K_LAST_SEEN = "last_seen";
    private static final String K_CHECKS = "checks_used";
    private static final String K_SUGGESTIONS = "suggestions_used";
    private static final String K_LICENSE = "license";
    private static final String K_PREMIUM_UNTIL = "premium_until";

    private static final long DAY = 86400000L;
    private static final long LIFETIME = -1L;

    private final Context ctx;
    private final SharedPreferences sp;

    public Entitlement(Context c) {
        ctx = c.getApplicationContext();
        sp = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Earliest first launch this phone can prove. Writing it back makes later reads cheap. */
    public long trialStart() {
        long stored = sp.getLong(K_TRIAL_START, 0);
        long installed = installTime();
        long start;
        if (stored == 0 && installed == 0) {
            start = System.currentTimeMillis();
        } else if (stored == 0) {
            start = installed;
        } else if (installed == 0) {
            start = stored;
        } else {
            start = Math.min(stored, installed);
        }
        if (stored != start) sp.edit().putLong(K_TRIAL_START, start).apply();
        return start;
    }

    private long installTime() {
        try {
            PackageInfo p = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return p.firstInstallTime;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Wall clock that never runs backwards while the app is installed. */
    public long now() {
        long now = System.currentTimeMillis();
        long seen = sp.getLong(K_LAST_SEEN, 0);
        if (now > seen) {
            sp.edit().putLong(K_LAST_SEEN, now).apply();
            return now;
        }
        return seen;
    }

    public long trialEnd() {
        return trialStart() + Plan.TRIAL_DAYS * DAY;
    }

    public int trialDaysLeft() {
        long left = trialEnd() - now();
        if (left <= 0) return 0;
        int days = (int) Math.ceil(left / (double) DAY);
        return Math.min(days, Plan.TRIAL_DAYS);
    }

    /** Which trial day it is, 1..TRIAL_DAYS, for the progress bar. */
    public int trialDay() {
        int used = (int) Math.floor((now() - trialStart()) / (double) DAY) + 1;
        if (used < 1) used = 1;
        return Math.min(used, Plan.TRIAL_DAYS);
    }

    public boolean premium() {
        long until = sp.getLong(K_PREMIUM_UNTIL, 0);
        if (until == LIFETIME) return true;
        return until > 0 && now() < until;
    }

    public int state() {
        if (premium()) return PREMIUM;
        return trialDaysLeft() > 0 ? TRIAL : FREE;
    }

    /** True while everything is unlocked: the trial counts as unlocked. */
    public boolean full() {
        return state() != FREE;
    }

    // ---- free tier limits -------------------------------------------------

    public int checksUsed() {
        return sp.getInt(K_CHECKS, 0);
    }

    public boolean canCheck() {
        return full() || checksUsed() < Plan.FREE_DOMAIN_CHECKS;
    }

    public void countCheck() {
        if (full()) return;
        sp.edit().putInt(K_CHECKS, checksUsed() + 1).apply();
    }

    public int suggestionsUsed() {
        return sp.getInt(K_SUGGESTIONS, 0);
    }

    public void countSuggestions() {
        sp.edit().putInt(K_SUGGESTIONS, suggestionsUsed() + 1).apply();
    }

    /** How many suggestion cards to show; unlimited while the trial or premium is active. */
    public int suggestionLimit() {
        return full() ? Integer.MAX_VALUE : Plan.FREE_SUGGESTIONS;
    }

    public boolean canSeeDrops() {
        return full();
    }

    public boolean canSeeBuyers() {
        return full();
    }

    public boolean canExport() {
        return full();
    }

    // ---- license keys -----------------------------------------------------

    public String license() {
        return sp.getString(K_LICENSE, "");
    }

    /**
     * Checks a key of the shape DR-AAAA-BBBB-CCCC where CCCC is a checksum of the first two
     * groups, so a mistyped key is rejected instead of silently failing. A valid key unlocks the
     * full version on this phone.
     *
     * This is a local check: it stops typos and casual sharing, not a determined user who reads
     * the code. When the payment route is chosen, either Google Play Billing or a server that
     * verifies the key, this is the one method to change: set premiumUntil(...) instead.
     */
    public boolean activate(String raw) {
        String key = raw == null ? "" : raw.trim().toUpperCase(java.util.Locale.US).replace(" ", "");
        if (!key.matches("DR-[A-Z2-7]{4}-[A-Z2-7]{4}-[A-Z2-7]{4}")) return false;
        String[] p = key.split("-");
        String expect = checksum(p[1] + p[2]);
        if (!expect.equals(p[3])) return false;
        sp.edit().putString(K_LICENSE, key).putLong(K_PREMIUM_UNTIL, LIFETIME).apply();
        return true;
    }

    /** For a future monthly plan: pass the end of the paid period. 0 or negative clears it. */
    public void premiumUntil(long ms) {
        sp.edit().putLong(K_PREMIUM_UNTIL, ms > 0 ? ms : 0).apply();
    }

    public void clearPremium() {
        sp.edit().remove(K_PREMIUM_UNTIL).remove(K_LICENSE).apply();
    }

    /** Four characters of the key checksum, base32 so the key stays readable. */
    public static String checksum(String body) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(("domainradar-v1:" + body).getBytes("UTF-8"));
            String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
            StringBuilder sb = new StringBuilder();
            int bits = 0;
            int buffer = 0;
            for (byte b : h) {
                buffer = (buffer << 8) | (b & 0xFF);
                bits += 8;
                while (bits >= 5 && sb.length() < 4) {
                    sb.append(alphabet.charAt((buffer >> (bits - 5)) & 31));
                    bits -= 5;
                }
                if (sb.length() >= 4) break;
            }
            return sb.toString();
        } catch (Exception e) {
            return "AAAA";
        }
    }
}
