package com.domainradar.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Tiny HTTP helper: no third-party libraries, just the platform stack. */
public class Net {

    public static final String UA = "DomainRadar/0.5 (Android)";

    public static class Resp {
        public int code;
        public String body = "";
        public String url = "";
    }

    public static Resp get(String url, int timeoutMs) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setInstanceFollowRedirects(true);
        c.setRequestMethod("GET");
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept", "application/json,text/plain,*/*");
        c.setConnectTimeout(timeoutMs);
        c.setReadTimeout(timeoutMs);
        Resp r = new Resp();
        try {
            r.code = c.getResponseCode();
            InputStream is = (r.code >= 400) ? c.getErrorStream() : c.getInputStream();
            r.body = is == null ? "" : read(is);
            r.url = c.getURL().toString();
        } finally {
            c.disconnect();
        }
        return r;
    }

    private static String read(InputStream is) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0) out.write(buf, 0, n);
        is.close();
        return out.toString("UTF-8");
    }
}
