package com.domainradar.app;

import android.content.Context;
import android.content.pm.PackageInfo;

/**
 * Trial and premium state.
 *
 * The trial start is the earliest of two sources: the value saved on the phone and the package's
 * own first install time. So clearing the app data does not restart the trial, because the install
 * time survives it. A full uninstall and reinstall does reset it; nothing local can prevent that,
 * and a server check or a store receipt is what closes that hole later.
 *
 * The clock can be moved backwards on a phone. To keep that from extending the trial, every read
 * remembers the latest wall clock it has seen and never counts as earlier than that.
 *
 * Storage and time come in through Kv and Clock so the whole state machine runs in unit tests.
 */
public class Entitlement {

    public static final int TRIAL = 0;
    public static final int FREE = 1;
    public static final int PREMIUM = 2;

    static final String FILE = "entitlement";
    static final String K_TRIAL_START = "trial_start";
    static final String K_LAST_SEEN = "last_seen";
    static final String K_CHECKS = "checks_used";
    static final String K_SUGGESTIONS = "suggestions_used";
    static final String K_LICENSE = "license";
    static final String K_PREMIUM_UNTIL = "premium_until";
    static final String K_ACCOUNT = "account_premium";

    private static final long DAY = 86400000L;
    private static final long LIFETIME = -1L;

    private final Kv kv;
    private final Clock clock;
    private final long installTimeOverride;
    private final Context ctx;

    /** Why the last activate() call was rejected, or null when it was accepted. */
    private String lastReason;

    public Entitlement(Context c) {
        Context app = c.getApplicationContext();
        this.kv = new SharedKv(app, FILE);
        this.clock = Clock.SYSTEM;
        this.installTimeOverride = 0;
        this.ctx = app;
    }

    /** For tests: any storage, any clock, and a known first install time. */
    public Entitlement(Kv kv, long installTime, Clock clock) {
        this.kv = kv;
        this.clock = clock == null ? Clock.SYSTEM : clock;
        this.installTimeOverride = installTime;
        this.ctx = null;
    }

    /** Earliest first launch this phone can prove. */
    public long trialStart() {
        long stored = kv.getLong(K_TRIAL_START, 0);
        long installed = installTime();
        long start;
        if (stored == 0 && installed == 0) {
            start = clock.now();
        } else if (stored == 0) {
            start = installed;
        } else if (installed == 0) {
            start = stored;
        } else {
            start = Math.min(stored, installed);
        }
        if (stored != start) kv.putLong(K_TRIAL_START, start);
        return start;
    }

    private long installTime() {
        if (installTimeOverride != 0) return installTimeOverride;
        if (ctx == null) return 0;
        try {
            PackageInfo p = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return p.firstInstallTime;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Wall clock that never runs backwards while the app is installed. */
    public long now() {
        long now = clock.now();
        long seen = kv.getLong(K_LAST_SEEN, 0);
        if (now > seen) {
            kv.putLong(K_LAST_SEEN, now);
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
        if (accountPremium()) return true;
        long until = kv.getLong(K_PREMIUM_UNTIL, 0);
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
        return kv.getInt(K_CHECKS, 0);
    }

    public boolean canCheck() {
        return full() || checksUsed() < Plan.FREE_DOMAIN_CHECKS;
    }

    public void countCheck() {
        if (full()) return;
        kv.putInt(K_CHECKS, checksUsed() + 1);
    }

    public int suggestionsUsed() {
        return kv.getInt(K_SUGGESTIONS, 0);
    }

    public void countSuggestions() {
        kv.putInt(K_SUGGESTIONS, suggestionsUsed() + 1);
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

    /** CSV export is free for everyone: it is the feature that brings people in. */
    public boolean canExport() {
        return true;
    }

    // ---- license keys -----------------------------------------------------

    public String license() {
        return kv.getString(K_LICENSE, "");
    }

    /** Why the last activation failed, or null when the last one succeeded. */
    public String lastReason() {
        return lastReason;
    }

    /**
     * Validates the key through License and, when it is good, unlocks the full version on this
     * phone. License handles the normalisation, so lowercase, missing dashes, Arabic-Indic digits
     * and stray marks are all fine.
     *
     * This is a local check: it stops typos and casual sharing, not someone who reads the code.
     * When the payment route is chosen, either Google Play Billing or a server that verifies the
     * key, this is the method to change: call premiumUntil(...) instead.
     */
    public boolean activate(String raw) {
        lastReason = License.reason(raw);
        if (lastReason != null) return false;
        String key = License.format(License.normalize(raw));
        kv.putString(K_LICENSE, key);
        kv.putLong(K_PREMIUM_UNTIL, LIFETIME);
        return true;
    }

    /** For a future monthly plan: pass the end of the paid period. 0 or negative clears it. */
    public void premiumUntil(long ms) {
        kv.putLong(K_PREMIUM_UNTIL, ms > 0 ? ms : 0);
    }

    /**
     * The premium state that came from the signed in account, cached on the phone so the app
     * still unlocks with no network. It is cleared on sign out, and the manual key is separate.
     */
    public void setAccountPremium(boolean on) {
        kv.putLong(K_ACCOUNT, on ? 1 : 0);
    }

    public boolean accountPremium() {
        return kv.getLong(K_ACCOUNT, 0) == 1;
    }

    public void clearPremium() {
        kv.remove(K_PREMIUM_UNTIL);
        kv.remove(K_LICENSE);
    }
}
