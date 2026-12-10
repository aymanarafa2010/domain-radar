package com.domainradar.app;

import java.util.HashMap;
import java.util.Map;

/** In-memory Kv: one map is one app install's storage. */
public class FakeKv implements Kv {

    private final Map<String, Object> map = new HashMap<>();

    @Override
    public String getString(String key, String fallback) {
        Object v = map.get(key);
        return v instanceof String ? (String) v : fallback;
    }

    @Override
    public long getLong(String key, long fallback) {
        Object v = map.get(key);
        return v instanceof Long ? (Long) v : fallback;
    }

    @Override
    public int getInt(String key, int fallback) {
        Object v = map.get(key);
        return v instanceof Integer ? (Integer) v : fallback;
    }

    @Override
    public void putString(String key, String value) {
        map.put(key, value);
    }

    @Override
    public void putLong(String key, long value) {
        map.put(key, value);
    }

    @Override
    public void putInt(String key, int value) {
        map.put(key, value);
    }

    @Override
    public void remove(String key) {
        map.remove(key);
    }

    public void clear() {
        map.clear();
    }
}
