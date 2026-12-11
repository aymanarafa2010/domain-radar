package com.domainradar.app;

import android.content.Context;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * One file that carries the phone's lists and license, so a reinstall keeps everything.
 *
 * This exists because a new signing key cannot install over an old one: the only way across is an
 * uninstall, and an uninstall wipes the app's storage. The file is plain JSON the user saves
 * wherever they keep files.
 */
public class Backup {

    static final String MARK = "domain-radar-backup";

    public static String json(Context c) {
        JSONObject o = new JSONObject();
        try {
            o.put("app", MARK);
            o.put("version", 1);
            o.put("portfolio", new JSONArray(new Store(c).list(Store.PORTFOLIO)));
            o.put("watch", new JSONArray(new Store(c).list(Store.WATCH)));
            o.put("license", new Entitlement(c).license());
        } catch (Throwable ignored) {
        }
        return o.toString();
    }

    /** Merges a backup in without duplicating anything. Returns entries added, or -1 for a bad file. */
    public static int restore(Context c, String text) {
        try {
            JSONObject o = new JSONObject(text);
            if (!MARK.equals(o.optString("app"))) return -1;
            Store store = new Store(c);
            int added = merge(store, Store.PORTFOLIO, o.optJSONArray("portfolio"));
            added += merge(store, Store.WATCH, o.optJSONArray("watch"));
            String license = o.optString("license", "");
            Entitlement e = new Entitlement(c);
            if (!license.isEmpty() && e.license().isEmpty()) e.activate(license);
            return added;
        } catch (Throwable t) {
            return -1;
        }
    }

    private static int merge(Store store, String key, JSONArray items) {
        if (items == null) return 0;
        LinkedHashSet<String> all = new LinkedHashSet<>(store.list(key));
        int before = all.size();
        for (int i = 0; i < items.length(); i++) {
            String v = items.optString(i, "").trim();
            if (!v.isEmpty()) all.add(v);
        }
        List<String> out = new ArrayList<>(all);
        store.save(key, out);
        return all.size() - before;
    }

    public static void write(Context c, Uri uri, String text) throws Exception {
        OutputStream out = c.getContentResolver().openOutputStream(uri);
        if (out == null) throw new Exception("no stream");
        try {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        } finally {
            out.close();
        }
    }

    public static String read(Context c, Uri uri) throws Exception {
        InputStream in = c.getContentResolver().openInputStream(uri);
        if (in == null) throw new Exception("no stream");
        try {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) buf.write(b, 0, n);
            return buf.toString("UTF-8");
        } finally {
            in.close();
        }
    }
}
