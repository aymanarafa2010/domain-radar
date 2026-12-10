package com.domainradar.app;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Live registration and renewal prices from the public Porkbun pricing API (no key). */
public class Prices {

    private static final Map<String, String> REG = new HashMap<>();
    private static final Map<String, String> RENEW = new HashMap<>();
    private static long loadedAt = 0L;

    public static synchronized void load() {
        if (!REG.isEmpty() && System.currentTimeMillis() - loadedAt < 6L * 3600L * 1000L) return;
        try {
            Net.Resp r = Net.get("https://api.porkbun.com/api/json/v3/pricing/get", 20000);
            if (r.code != 200) return;
            JSONObject o = new JSONObject(r.body);
            JSONObject p = o.optJSONObject("pricing");
            if (p == null) return;
            Iterator<String> it = p.keys();
            while (it.hasNext()) {
                String tld = it.next();
                JSONObject v = p.optJSONObject(tld);
                if (v == null) continue;
                REG.put(tld, v.optString("registration", ""));
                RENEW.put(tld, v.optString("renewal", ""));
            }
            loadedAt = System.currentTimeMillis();
        } catch (Exception ignored) {
        }
    }

    public static String tld(String domain) {
        int i = domain.lastIndexOf('.');
        return i < 0 ? "" : domain.substring(i + 1);
    }

    /** First-year registration price, or null when unknown. */
    public static String price(String domain) {
        String p = REG.get(tld(domain));
        return (p == null || p.isEmpty()) ? null : p;
    }

    /** Renewal price, or null when unknown. */
    public static String renewal(String domain) {
        String p = RENEW.get(tld(domain));
        return (p == null || p.isEmpty()) ? null : p;
    }

    /** One-line price summary: "التسجيل $11.81 · التجديد $11.81". */
    public static String summary(String domain) {
        String reg = price(domain);
        String ren = renewal(domain);
        if (reg == null) return "";
        StringBuilder sb = new StringBuilder("سعر Porkbun: التسجيل $").append(reg);
        if (ren != null && !ren.equals(reg)) sb.append(" · التجديد $").append(ren);
        return sb.toString();
    }
}
