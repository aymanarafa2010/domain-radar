package com.domainradar.app;

/**
 * Every free/paid limit in one place. Change a number here and the whole app follows:
 * the trial length, what the free tier allows, and the price shown on the subscription screen.
 */
public final class Plan {

    /** Trial length in days, counted from the first launch this phone can prove. */
    public static final int TRIAL_DAYS = 14;

    /** Domain checks allowed once the trial is over. */
    public static final int FREE_DOMAIN_CHECKS = 25;

    /** Suggestion results shown per run once the trial is over. */
    public static final int FREE_SUGGESTIONS = 3;

    /** Shown on the subscription screen. The payment route is still being decided. */
    public static final String PRICE = "$5";
    public static final String PRICE_UNIT = "النسخة الكاملة";

    private Plan() {
    }
}
