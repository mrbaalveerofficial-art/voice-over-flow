package com.socialwhisper.voiceoverflow;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Voice Over Flow process server client (v25, Bilal/Claude system).
 *  POST /process (multipart audio+script+language=auto, x-api-key)
 *  -> {heard, score, ok, file}; GET /file/{name} -> enhanced WAV.
 *  Server absent/fails/slow -> null, caller falls back to on-device
 *  Whisper + fuzzy + Own Studio. Key comes from owner settings only,
 *  never in code, never logged. */
public final class ProcessClient {
    public static final class Result {
        public String heard = "";
        public int score = 0;
        public boolean ok = false;
        public String file = null;
        public String enhancer = "";
    }

    public static final class Health {
        public boolean ok = false; public String detail = ""; public long ms = 0;
    }
    public static Health parseHealth(String json, long ms) {
        Health h = new Health(); h.ms = ms;
        try { JSONObject o = new JSONObject(json);
            h.ok = o.optBoolean("ok", false);
            h.detail = o.optString("service", "");
        } catch (Exception e) { h.ok = false; h.detail = "bad response"; }
        return h;
    }
    public static Health health(String url) {
        long t0 = System.currentTimeMillis(); Health h = new Health();
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new java.net.URL(url).openConnection();
            c.setConnectTimeout(10000); c.setReadTimeout(10000);
            int code = c.getResponseCode();
            java.io.InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
            String body = in == null ? "" : readAll(in);
            h = parseHealth(body, System.currentTimeMillis() - t0);
            if (code < 200 || code >= 300) { h.ok = false; h.detail = "HTTP " + code; }
        } catch (Exception e) {
            h.ok = false; h.ms = System.currentTimeMillis() - t0;
            h.detail = e.getClass().getSimpleName();
        } finally { if (c != null) c.disconnect(); }
        return h;
    }
    private ProcessClient() {}

    public static boolean configured(String url, String key) {
        if (url == null || key == null || key.trim().isEmpty()) return false;
        String u = url.trim();
        if (!u.startsWith("https://")) return false;
        try {
            URL parsed = new URL(u);
            return parsed.getHost() != null && !parsed.getHost().isEmpty();
        } catch (Exception e) { return false; }
    }

    public static Result parse(String json) {
        try {
            JSONObject o = new JSONObject(json);
            Result r = new Result();
            r.heard = o.optString("heard", "");
            r.score = (int) Math.round(o.optDouble("score", 0));
            r.ok = o.optBoolean("ok", r.score >= 80);
            r.file = o.isNull("file") ? null : o.optString("file", null);
            r.enhancer = o.optString("enhancer", "");
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    /** Send one take + script line. Null on any failure (fallback). */
    public static Result process(String baseUrl, String apiKey, File wav,
                                 String scriptLine) {
        return process(baseUrl, apiKey, wav, scriptLine, null);
    }

    public static Result process(String baseUrl, String apiKey, File wav,
                                 String scriptLine,
                                 java.util.concurrent.atomic.AtomicBoolean cancelled) {
        return process(baseUrl, apiKey, wav, scriptLine, cancelled, 2800);
    }

    public static Result process(String baseUrl, String apiKey, File wav,
                                 String scriptLine,
                                 java.util.concurrent.atomic.AtomicBoolean cancelled,
                                 int timeoutMs) {
        if (!configured(baseUrl, apiKey) || wav == null || !wav.exists())
            return null;
        if (cancelled != null && cancelled.get()) return null;
        int totalBudget = Math.max(500, Math.min(6000, timeoutMs));
        int connMs = Math.max(500, Math.min(2000, totalBudget / 2));
        int readMs = Math.max(500, totalBudget - connMs / 2);
        HttpURLConnection c = null;
        try {
            String boundary = "vof" + UUID.randomUUID().toString()
                    .replace("-", "");
            String u = baseUrl.trim().replaceAll("/+$", "") + "/process";
            c = (HttpURLConnection) new URL(u).openConnection(Proxy.NO_PROXY);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(connMs);
            c.setReadTimeout(readMs);
            c.setRequestProperty("x-api-key", apiKey.trim());
            c.setRequestProperty("Content-Type",
                    "multipart/form-data; boundary=" + boundary);
            try (OutputStream os = new BufferedOutputStream(
                    c.getOutputStream())) {
                writeField(os, boundary, "script", scriptLine);
                writeField(os, boundary, "language", "auto");
                os.write(("--" + boundary + "\r\n"
                        + "Content-Disposition: form-data; name=\"audio\"; "
                        + "filename=\"take.wav\"\r\n"
                        + "Content-Type: audio/wav\r\n\r\n")
                        .getBytes(StandardCharsets.UTF_8));
                try (InputStream in = new BufferedInputStream(
                        new FileInputStream(wav))) {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        if (cancelled != null && cancelled.get()) return null;
                        os.write(buf, 0, n);
                    }
                }
                os.write(("\r\n--" + boundary + "--\r\n")
                        .getBytes(StandardCharsets.UTF_8));
            }
            if (cancelled != null && cancelled.get()) return null;
            if (c.getResponseCode() != 200) return null;
            return parse(readAll(c.getInputStream()));
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /** Download enhanced+cut WAV for a /process result. Null on failure. */
    public static File download(String baseUrl, String apiKey, String name,
                                File out) {
        return download(baseUrl, apiKey, name, out, null);
    }

    public static File download(String baseUrl, String apiKey, String name,
                                File out,
                                java.util.concurrent.atomic.AtomicBoolean cancelled) {
        if (!configured(baseUrl, apiKey) || name == null
                || !name.matches("[0-9a-f]{32}\\.wav") || out == null) return null;
        if (cancelled != null && cancelled.get()) return null;
        HttpURLConnection c = null;
        File tmp = new File(out.getParentFile(), out.getName() + ".tmp");
        try {
            String u = baseUrl.trim().replaceAll("/+$", "") + "/file/" + name;
            c = (HttpURLConnection) new URL(u).openConnection(Proxy.NO_PROXY);
            c.setConnectTimeout(8000);
            c.setReadTimeout(60000);
            c.setRequestProperty("x-api-key", apiKey.trim());
            if (cancelled != null && cancelled.get()) return null;
            if (c.getResponseCode() != 200) return null;
            try (InputStream in = new BufferedInputStream(c.getInputStream());
                 OutputStream os = new BufferedOutputStream(
                         new FileOutputStream(tmp))) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (cancelled != null && cancelled.get()) { tmp.delete(); return null; }
                    os.write(buf, 0, n);
                }
            }
            if (tmp.length() < 1000) { tmp.delete(); return null; }
            if (out.exists()) out.delete();
            return tmp.renameTo(out) ? out : null;
        } catch (Exception e) {
            if (tmp.exists()) tmp.delete();
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static void writeField(OutputStream os, String boundary,
                                   String name, String value)
            throws Exception {
        os.write(("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"" + name
                + "\"\r\n\r\n" + (value == null ? "" : value) + "\r\n")
                .getBytes(StandardCharsets.UTF_8));
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        try (InputStream is = new BufferedInputStream(in)) {
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
        }
        return bos.toString("UTF-8");
    }
}
