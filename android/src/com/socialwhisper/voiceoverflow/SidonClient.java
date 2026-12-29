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
        return url != null && (url.startsWith("https://")
                || url.startsWith("http://"));
    }

    /** Returns enhanced WAV file, or null on any failure (fallback). */
    public static File enhance(String baseUrl, File wav, File out,
                               Progress prog) {
        if (!configured(baseUrl) || wav == null || !wav.exists())
            return null;
        HttpURLConnection c = null;
        try {
            String u = baseUrl.replaceAll("/+$", "") + "/enhance";
            c = (HttpURLConnection) new URL(u).openConnection(Proxy.NO_PROXY);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(8000);
            c.setReadTimeout(120000);
            c.setRequestProperty("Content-Type", "audio/wav");
            long total = wav.length();
            c.setFixedLengthStreamingMode(total);
            try (InputStream in = new BufferedInputStream(
                        new FileInputStream(wav));
                 OutputStream os = new BufferedOutputStream(
                        c.getOutputStream())) {
                byte[] buf = new byte[65536];
                long done = 0; int n;
                while ((n = in.read(buf)) > 0) {
                    os.write(buf, 0, n); done += n;
                    if (prog != null && total > 0)
                        prog.onPercent((int) (done * 50 / total),
                                "Sidon server");
                }
            }
            if (c.getResponseCode() != 200) return null;
            long clen = c.getContentLengthLong();
            File tmp = new File(out.getParentFile(), out.getName() + ".tmp");
            try (InputStream in = new BufferedInputStream(
                        c.getInputStream());
                 OutputStream os = new BufferedOutputStream(
                        new FileOutputStream(tmp))) {
                byte[] buf = new byte[65536];
                long done = 0; int n;
                while ((n = in.read(buf)) > 0) {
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
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }
}
