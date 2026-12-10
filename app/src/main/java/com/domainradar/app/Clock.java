package com.domainradar.app;

/** Wall clock, injected so the trial math can be tested without waiting 14 days. */
public interface Clock {
    long now();

    Clock SYSTEM = new Clock() {
        @Override
        public long now() {
            return System.currentTimeMillis();
        }
    };
}
