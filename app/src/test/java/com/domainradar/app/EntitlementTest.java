package com.domainradar.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

/** Trial, free tier and activation, run against the real Entitlement class. */
public class EntitlementTest {

    private static final long T0 = 1_800_000_000_000L; // a fixed start instant
    private static final String DEMO_KEY = "DR-RADR-2026-5GDO";

    private FakeKv kv;
    private FakeClock clock;
    private long installTime;

    @Before
    public void setUp() {
        kv = new FakeKv();
        clock = new FakeClock(T0);
        installTime = T0;
    }

    private Entitlement make() {
        return new Entitlement(kv, installTime, clock);
    }

    @Test
    public void freshInstallStartsTheTrial() {
        Entitlement e = make();
        assertEquals(T0, e.trialStart());
        assertEquals(Plan.TRIAL_DAYS, e.trialDaysLeft());
        assertEquals(Entitlement.TRIAL, e.state());
        assertTrue(e.full());
    }

    @Test
    public void trialRunsOutAfterFourteenDays() {
        Entitlement e = make();
        clock.advanceDays(13);
        assertEquals(1, e.trialDaysLeft());
        assertEquals(Entitlement.TRIAL, e.state());

        clock.advanceDays(1);
        assertEquals(0, e.trialDaysLeft());
        assertEquals(Entitlement.FREE, e.state());
        assertFalse(e.full());
    }

    @Test
    public void clearingAppDataKeepsTheTrialStart() {
        make().trialStart();
        clock.advanceDays(5);
        kv.clear(); // "clear app data": saved values gone, install time still known

        Entitlement after = make();
        assertEquals(T0, after.trialStart());
        assertEquals(Plan.TRIAL_DAYS - 5, after.trialDaysLeft());
    }

    @Test
    public void movingTheClockBackDoesNotExtendTheTrial() {
        Entitlement e = make();
        clock.advanceDays(13);
        assertEquals(1, e.trialDaysLeft()); // this read records the high-water clock

        clock.set(T0); // phone clock moved back a year
        assertEquals(1, e.trialDaysLeft());
    }

    @Test
    public void demoKeyActivatesPremiumAndSurvivesRestart() {
        Entitlement e = make();
        assertTrue(e.activate(DEMO_KEY));
        assertNull(e.lastReason());
        assertEquals(Entitlement.PREMIUM, e.state());
        assertTrue(e.premium());
        assertEquals(DEMO_KEY, e.license());

        // A new Entitlement over the same storage is a fresh app process after a restart.
        Entitlement afterRestart = make();
        assertEquals(Entitlement.PREMIUM, afterRestart.state());
        assertEquals(DEMO_KEY, afterRestart.license());

        // Premium does not expire with the trial.
        clock.advanceDays(400);
        assertEquals(Entitlement.PREMIUM, afterRestart.state());
        assertTrue(afterRestart.canSeeDrops());
        assertTrue(afterRestart.canSeeBuyers());
        assertTrue(afterRestart.canExport());
        assertEquals(Integer.MAX_VALUE, afterRestart.suggestionLimit());
    }

    @Test
    public void activationAcceptsMessyInput() {
        assertTrue(make().activate("  dr radr 2026 5gdo \u200F"));
        assertEquals(DEMO_KEY, make().license());
    }

    @Test
    public void badKeyIsRejectedWithAReason() {
        Entitlement e = make();
        assertFalse(e.activate("DR-RADR-2026-AAAA"));
        assertEquals(License.CHECKSUM_WRONG, e.lastReason());
        assertFalse(e.premium());
        assertEquals(Entitlement.TRIAL, e.state());
        assertEquals("", e.license());
    }

    @Test
    public void everyGeneratedKeyActivates() {
        String[] bodies = {"RADR", "2026", "0000", "9999", "ABCD", "ZZZZ"};
        for (String a : bodies) {
            for (String b : bodies) {
                FakeKv fresh = new FakeKv();
                Entitlement e = new Entitlement(fresh, T0, new FakeClock(T0));
                String key = License.make(a + b);
                assertTrue("should activate " + key, e.activate(key));
                assertEquals(Entitlement.PREMIUM, e.state());
            }
        }
    }

    @Test
    public void freeTierAllowsTwentyFiveChecks() {
        Entitlement e = make();
        clock.advanceDays(20); // trial over
        assertEquals(Entitlement.FREE, e.state());

        for (int i = 0; i < Plan.FREE_DOMAIN_CHECKS; i++) {
            assertTrue("check " + (i + 1) + " should be allowed", e.canCheck());
            e.countCheck();
        }
        assertFalse(e.canCheck());
        assertEquals(Plan.FREE_DOMAIN_CHECKS, e.checksUsed());
    }

    @Test
    public void freeTierLimitsSuggestions() {
        Entitlement e = make();
        clock.advanceDays(20);
        assertEquals(Plan.FREE_SUGGESTIONS, e.suggestionLimit());
        assertFalse(e.canSeeDrops());
        assertFalse(e.canSeeBuyers());
    }

    @Test
    public void exportIsFreeForEveryone() {
        Entitlement e = make();
        clock.advanceDays(20); // trial over, free tier
        assertEquals(Entitlement.FREE, e.state());
        assertTrue("CSV export is free on the free tier", e.canExport());
    }

    @Test
    public void monthlyPremiumExpires() {
        Entitlement e = make();
        e.premiumUntil(clock.now() + 30L * 86400000L);
        assertTrue(e.premium());
        clock.advanceDays(31);
        assertFalse(e.premium());
    }

    @Test
    public void trialDoesNotDependOnSavedValueBeingNewer() {
        // A saved value older than the install time wins, so a reinstall cannot buy more days.
        kv.putLong(Entitlement.K_TRIAL_START, T0 - 10L * 86400000L);
        Entitlement e = make();
        assertEquals(T0 - 10L * 86400000L, e.trialStart());
        assertEquals(4, e.trialDaysLeft());
    }

    @Test
    public void stateIsReadableWithoutAnySavedValues() {
        Entitlement e = new Entitlement(new FakeKv(), 0, new FakeClock(T0));
        assertNotNull(e);
        assertEquals(Entitlement.TRIAL, e.state());
    }

    @Test
    public void accountPremiumUnlocksAndSurvivesRestart() {
        Entitlement e = make();
        e.setAccountPremium(true);
        assertTrue(e.accountPremium());
        assertTrue(e.premium());
        assertEquals(Entitlement.PREMIUM, e.state());
        assertTrue(e.canSeeDrops());
        assertTrue(e.canExport());

        // A restart reads the same storage through a fresh object.
        Entitlement again = make();
        assertTrue(again.accountPremium());
        assertTrue(again.premium());
        assertEquals(Entitlement.PREMIUM, again.state());
    }

    @Test
    public void accountPremiumAloneLocksAfterSignOut() {
        FakeKv fresh = new FakeKv();
        Entitlement e = new Entitlement(fresh, installTime, clock);
        e.setAccountPremium(true);
        assertTrue(e.premium());
        e.setAccountPremium(false);
        assertFalse(e.accountPremium());
        assertFalse(e.premium());
    }

    @Test
    public void signOutKeepsTheManualKeyPremium() {
        Entitlement e = make();
        assertTrue(e.activate(DEMO_KEY));
        e.setAccountPremium(true);
        assertTrue(e.premium());
        e.setAccountPremium(false);
        assertFalse(e.accountPremium());
        assertTrue(e.premium()); // the key on this phone still stands
        assertEquals(Entitlement.PREMIUM, make().state());
    }
}
