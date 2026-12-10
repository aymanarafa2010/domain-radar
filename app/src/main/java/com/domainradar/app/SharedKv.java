package com.domainradar.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Kv on top of SharedPreferences. */
public class SharedKv implements Kv {

    private final SharedPreferences sp;

    public SharedKv(Context c, String file) {
        sp = c.getSharedPreferences(file, Context.MODE_PRIVATE);
    }

    @Override
    public String getString(String key, String fallback) {
        return sp.getString(key, fallback);
    }

    @Override
    public long getLong(String key, long fallback) {
        return sp.getLong(key, fallback);
    }

    @Override
    public int getInt(String key, int fallback) {
        return sp.getInt(key, fallback);
    }

    @Override
    public void putString(String key, String value) {
        sp.edit().putString(key, value).apply();
    }

    @Override
    public void putLong(String key, long value) {
        sp.edit().putLong(key, value).apply();
    }

    @Override
    public void putInt(String key, int value) {
        sp.edit().putInt(key, value).apply();
    }

    @Override
    public void remove(String key) {
        sp.edit().remove(key).apply();
    }
}
