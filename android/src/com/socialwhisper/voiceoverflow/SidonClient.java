package com.socialwhisper.voiceoverflow;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;

/** Sidon speech-restoration server connector (Bilal v24).
 *  Sends final audio to the owner-configured Sidon server
 *  (POST /enhance, raw WAV body) and receives the clean WAV.
 *  No server configured / any failure -> caller falls back to
 *  Own Studio DSP automatically. Original file never modified. */
public final class SidonClient {
    public interface Progress { void onPercent(int p, String stage); }
    private SidonClient() {}

    public static boolean configured(String url) {
        if (url == null) return false;
        String u = url.trim();
        if (!u.startsWith("https://")) return false;
        try {
            URL parsed = new URL(u);
            return parsed.getHost() != null && !parsed.getHost().isEmpty();
        } catch (Exception e) { return false; }
    }

    /** Returns enhanced WAV file, or null on any failure/cancel/mock-echo (fallback). */
    public static File enhance(String baseUrl, File wav, File out,
                               Progress prog) {
        return enhance(baseUrl, "", wav, out, prog, null);
    }

    public static File enhance(String baseUrl, String apiKey, File wav, File out,
                               Progress prog,
                               java.util.concurrent.atomic.AtomicBoolean cancelled) {
        if (!configured(baseUrl) || wav == null || !wav.exists() || out == null)
            return null;
        if (cancelled != null && cancelled.get()) return null;
        HttpURLConnection c = null;
        File tmp = new File(out.getParentFile(), out.getName() + ".tmp");
        try {
            String u = baseUrl.trim().replaceAll("/+$", "") + "/enhance";
            c = (HttpURLConnection) new URL(u).openConnection(Proxy.NO_PROXY);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(8000);
            c.setReadTimeout(120000);
            c.setRequestProperty("Content-Type", "audio/wav");
            if (apiKey != null && !apiKey.trim().isEmpty()) {
                c.setRequestProperty("x-api-key", apiKey.trim());
            }
            long total = wav.length();
            c.setFixedLengthStreamingMode(total);
            try (InputStream in = new BufferedInputStream(
                        new FileInputStream(wav));
                 OutputStream os = new BufferedOutputStream(
                        c.getOutputStream())) {
                byte[] buf = new byte[65536];
                long done = 0; int n;
                while ((n = in.read(buf)) > 0) {
                    if (cancelled != null && cancelled.get()) return null;
                    os.write(buf, 0, n); done += n;
                    if (prog != null && total > 0)
                        prog.onPercent((int) (done * 50 / total),
                                "Sidon server");
                }
            }
            if (cancelled != null && cancelled.get()) return null;
            if (c.getResponseCode() != 200) return null;
            // Never silently accept a mock echo response as real restoration.
            if ("1".equals(c.getHeaderField("X-Sidon-Mock"))) return null;
            long clen = c.getContentLengthLong();
            try (InputStream in = new BufferedInputStream(
                        c.getInputStream());
                 OutputStream os = new BufferedOutputStream(
                        new FileOutputStream(tmp))) {
                byte[] buf = new byte[65536];
                long done = 0; int n;
                while ((n = in.read(buf)) > 0) {
                    if (cancelled != null && cancelled.get()) { tmp.delete(); return null; }
                    os.write(buf, 0, n); done += n;
                    if (prog != null && clen > 0)
                        prog.onPercent(50 + (int) (done * 50 / clen),
                                "Sidon server");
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
}
