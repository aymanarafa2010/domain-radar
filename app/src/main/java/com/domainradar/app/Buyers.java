package com.domainradar.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Buyer evidence: when the same name is registered on another extension, look at what is
 * actually running there. A live site with a company name is a real signal; a parked page is not.
 */
public class Buyers {

    private static final Pattern TITLE = Pattern.compile("<title[^>]*>(.*?)</title>",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern SITE_NAME = Pattern.compile(
            "<meta[^>]+property=[\"']og:site_name[\"'][^>]+content=[\"']([^\"']+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONTENT_NAME = Pattern.compile(
            "<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+property=[\"']og:site_name[\"']", Pattern.CASE_INSENSITIVE);

    private static final String[] PARKED_MARKERS = {
            "domain for sale", "buy this domain", "this domain is for sale", "parked domain",
            "hugedomains", "sedo.com", "afternic", "dan.com", "domainmarket", "make an offer",
            "inquire about this domain", "domain is parked", "this domain may be for sale"
    };

    public static class Site {
        public String tld = "";
        public String url = "";
        public String title = "";
        public boolean parked;
    }

    public static List<Site> find(String domain, List<String> takenTlds, int max) {
        List<Site> out = new ArrayList<>();
        String d = Rdap.normalize(domain);
        int dot = d.lastIndexOf('.');
        if (dot <= 0 || takenTlds == null || takenTlds.isEmpty()) return out;
        final String label = d.substring(0, dot);
        final List<Site> results = Collections.synchronizedList(new ArrayList<Site>());
        ExecutorService pool = Executors.newFixedThreadPool(4);
        int n = Math.min(max, takenTlds.size());
        for (int i = 0; i < n; i++) {
            final String tld = takenTlds.get(i);
            pool.execute(() -> {
                Site s = fetch(label + "." + tld, tld);
                if (s != null) results.add(s);
            });
        }
        pool.shutdown();
        try {
            pool.awaitTermination(15, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        out.addAll(results);
        return out;
    }

    private static Site fetch(String host, String tld) {
        String url = "https://" + host;
        try {
            Net.Resp r = Net.get(url, 9000);
            if (r.code < 200 || r.code >= 400 || r.body == null || r.body.isEmpty()) return null;
            Site s = new Site();
            s.tld = tld;
            s.url = url;
            s.title = title(r.body);
            s.parked = looksParked(r.body, s.title);
            return s;
        } catch (Exception e) {
            return null;
        }
    }

    private static String title(String html) {
        try {
            String site = null;
            Matcher m2 = SITE_NAME.matcher(html);
            if (m2.find()) site = m2.group(1);
            if (site == null) {
                Matcher m3 = CONTENT_NAME.matcher(html);
                if (m3.find()) site = m3.group(1);
            }
            if (site != null && !site.trim().isEmpty()) return clean(site);
            Matcher m = TITLE.matcher(html);
            if (m.find()) return clean(m.group(1));
        } catch (Exception ignored) {
        }
        return "";
    }

    private static String clean(String s) {
        String t = s.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").trim();
        t = t.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">");
        if (t.length() > 90) t = t.substring(0, 90) + "…";
        return t;
    }

    private static boolean looksParked(String html, String title) {
        String hay = (title + " " + html).toLowerCase(Locale.US);
        for (String p : PARKED_MARKERS) {
            if (hay.contains(p)) return true;
        }
        return false;
    }
}
