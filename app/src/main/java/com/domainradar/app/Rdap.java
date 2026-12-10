package com.domainradar.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Registry availability + expiry checks through RDAP (public, no key, no account). */
public class Rdap {

    public static final int AVAILABLE = 0, TAKEN = 1, UNKNOWN = 2;

    /** TLDs checked when looking for the same name on other extensions. */
    private static final String[] OTHER_TLDS = {"net", "org", "io", "ai", "xyz", "de", "uk", "si"};

    public static class R {
        public String domain = "";
        public int state = UNKNOWN;
        public int code = 0;
        public String expires;
        public String registrar;
        public String error;

        public boolean available() { return state == AVAILABLE; }
        public boolean taken() { return state == TAKEN; }

        public String label() {
            if (state == AVAILABLE) return "متاح للتسجيل";
            if (state == TAKEN) return "محجوز";
            return "تعذر التحقق";
        }
    }

    public static class Multi {
        public final List<String> taken = new ArrayList<>();
        public int checked = 0;

        public String summary() {
            if (checked == 0) return "تعذر الفحص";
            if (taken.isEmpty()) return "مفيش أي امتداد آخر مسجل بنفس الاسم";
            StringBuilder sb = new StringBuilder();
            for (String t : taken) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(".").append(t);
            }
            return sb + "  (" + taken.size() + " من " + checked + ")";
        }
    }

    public static String normalize(String raw) {
        String d = raw == null ? "" : raw.trim().toLowerCase();
        if (d.startsWith("http://")) d = d.substring(7);
        if (d.startsWith("https://")) d = d.substring(8);
        int slash = d.indexOf('/');
        if (slash > 0) d = d.substring(0, slash);
        if (d.startsWith("www.")) d = d.substring(4);
        return d;
    }

    private static String server(String tld) {
        switch (tld) {
            case "com": return "https://rdap.verisign.com/com/v1/domain/";
            case "net": return "https://rdap.verisign.com/net/v1/domain/";
            case "org": return "https://rdap.publicinterestregistry.org/rdap/domain/";
            case "io":
            case "ai": return "https://rdap.identitydigital.services/rdap/domain/";
            case "xyz":
            case "help":
            case "art":
            case "design":
            case "wiki":
            case "space":
            case "site":
            case "online":
            case "tech":
            case "store":
            case "website": return "https://rdap.centralnic.com/" + tld + "/domain/";
            case "de": return "https://rdap.denic.de/domain/";
            case "si": return "https://rdap.register.si/domain/";
            case "uk": return "https://rdap.nominet.uk/uk/domain/";
            default: return "https://rdap.org/domain/";
        }
    }

    public static R check(String raw) {
        R r = new R();
        String d = normalize(raw);
        r.domain = d;
        if (d.isEmpty() || !d.contains(".")) {
            r.state = UNKNOWN;
            r.error = "اسم غير صالح";
            return r;
        }
        int dot = d.lastIndexOf('.');
        String url = server(d.substring(dot + 1)) + d;
        try {
            Net.Resp resp = Net.get(url, 12000);
            r.code = resp.code;
            if (resp.code == 200) {
                r.state = TAKEN;
                parse(resp.body, r);
            } else if (resp.code == 404) {
                r.state = AVAILABLE;
            } else {
                r.state = UNKNOWN;
                r.error = "HTTP " + resp.code;
            }
        } catch (Exception e) {
            r.state = UNKNOWN;
            r.error = e.getClass().getSimpleName();
        }
        return r;
    }

    /** Which other extensions already have this name registered (a buyer signal, not a buyer check). */
    public static Multi otherTlds(String raw) {
        final Multi m = new Multi();
        String d = normalize(raw);
        int dot = d.lastIndexOf('.');
        if (dot <= 0) return m;
        final String label = d.substring(0, dot);
        ExecutorService pool = Executors.newFixedThreadPool(6);
        final CountDownLatch latch = new CountDownLatch(OTHER_TLDS.length);
        for (final String tld : OTHER_TLDS) {
            pool.execute(() -> {
                try {
                    R r = check(label + "." + tld);
                    if (r.state != UNKNOWN) {
                        synchronized (m) {
                            m.checked++;
                            if (r.taken()) m.taken.add(tld);
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    latch.countDown();
                }
            });
        }
        try {
            latch.await(20, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        pool.shutdownNow();
        return m;
    }

    private static void parse(String body, R r) {
        try {
            JSONObject o = new JSONObject(body);
            JSONArray ev = o.optJSONArray("events");
            if (ev != null) {
                for (int i = 0; i < ev.length(); i++) {
                    JSONObject e = ev.getJSONObject(i);
                    if ("expiration".equals(e.optString("eventAction"))) {
                        r.expires = e.optString("eventDate", null);
                    }
                }
            }
            JSONArray ents = o.optJSONArray("entities");
            if (ents != null) {
                for (int i = 0; i < ents.length(); i++) {
                    JSONObject e = ents.getJSONObject(i);
                    JSONArray roles = e.optJSONArray("roles");
                    if (roles == null || !roles.toString().contains("registrar")) continue;
                    JSONArray va = e.optJSONArray("vcardArray");
                    if (va == null || va.length() < 2) continue;
                    JSONArray props = va.getJSONArray(1);
                    for (int j = 0; j < props.length(); j++) {
                        JSONArray p = props.getJSONArray(j);
                        if ("fn".equals(p.optString(0))) r.registrar = p.optString(3, null);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }
}
