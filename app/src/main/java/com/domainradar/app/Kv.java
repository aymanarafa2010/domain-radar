package com.domainradar.app;

/** The small slice of key/value storage the entitlement layer needs, so it can be tested off-device. */
public interface Kv {
    String getString(String key, String fallback);

    long getLong(String key, long fallback);

    int getInt(String key, int fallback);

    void putString(String key, String value);

    void putLong(String key, long value);

    void putInt(String key, int value);

    void remove(String key);
}
