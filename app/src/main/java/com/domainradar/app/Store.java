package com.domainradar.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/** Local lists kept on the phone: portfolio and watch list. */
public class Store {

    public static final String PORTFOLIO = "portfolio";
    public static final String WATCH = "watch";

    private final SharedPreferences sp;

    public Store(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("domain_tools", Context.MODE_PRIVATE);
    }

    public List<String> list(String key) {
        List<String> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(sp.getString(key, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.optString(i));
        } catch (Exception ignored) {
        }
        return out;
    }

    public void save(String key, List<String> items) {
        JSONArray a = new JSONArray();
        for (String s : items) a.put(s);
        sp.edit().putString(key, a.toString()).apply();
    }

    public boolean add(String key, String value) {
        String v = Rdap.normalize(value);
        if (v.isEmpty() || !v.contains(".")) return false;
        List<String> items = list(key);
        if (items.contains(v)) return false;
        items.add(0, v);
        save(key, items);
        return true;
    }

    public void remove(String key, String value) {
        List<String> items = list(key);
        items.remove(value);
        save(key, items);
    }
}
