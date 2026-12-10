package com.domainradar.app;

/**
 * Every free/paid limit in one place. Change a number here and the whole app follows:
 * the trial length, what the free tier allows, and the price shown on the subscription screen.
 */
public final class Plan {

    /** Trial length in days, counted from the first launch this phone can prove. */
    public static final int TRIAL_DAYS = 14;

    /** Domain checks allowed once the trial is over. Lifetime, not monthly. */
    public static final int FREE_DOMAIN_CHECKS = 25;

    /** Suggestion results shown per run once the trial is over. */
    public static final int FREE_SUGGESTIONS = 3;

    /** Shown on the subscription screen. Change this one line to change the price everywhere. */
    public static final String PRICE = "$5";
    public static final String PRICE_UNIT = "النسخة الكاملة";

    /** The amount line and its note. No exchange rate is computed anywhere in the app. */
    public static final String PAY_AMOUNT = PRICE;
    public static final String PAY_AMOUNT_NOTE =
            "أو ما يعادلها بالجنيه المصري على InstaPay، والمبلغ بيتحدد وقت التحويل.";

    /** Where the money goes. Change these lines to change the payment details app-wide. */
    public static final String INSTAPAY = "01120777060";
    public static final String INSTAPAY_INTL = "+201120777060";
    public static final String PAYPAL = "paypal.me/Ayma10";

    private Plan() {
    }
}
