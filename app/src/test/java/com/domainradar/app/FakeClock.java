package com.domainradar.app;

/** A clock the test moves by hand. */
public class FakeClock implements Clock {

    private long now;

    public FakeClock(long start) {
        this.now = start;
    }

    @Override
    public long now() {
        return now;
    }

    public void set(long value) {
        now = value;
    }

    public void advanceDays(int days) {
        now += days * 86400000L;
    }
}
