package com.socialwhisper.voiceoverflow;

import android.content.Context;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * On-device Whisper ear (whisper.cpp, MIT).
 *
 * v27 fix (Bilal-approved step):
 *  - Language is forced from the expected line: Hindi/Hinglish -> "hi",
 *    English -> "en", default "hi". Never "auto" (auto-detect on a
 *    short Hindi line produced garbage/Urdu), detect_language=false,
 *    translate=false in the JNI layer.
 *  - Audio fed to Whisper is truly 16 kHz mono float -1..1
 *    (AudioUtil.readPcm16kMono + prepareForAsr + pcm16ToFloat).
 *  - Model files are verified by exact size AND SHA-256 before load;
 *    a load failure (native handle 0) is a clear Hindi stage error,
 *    never silent.
 *  - v28 (Bilal's order): the ggml-base-q5_1 model
 *    (~57 MB) is BUNDLED inside the APK as an asset; no first-use
 *    download. It is copied from assets to filesDir with progress %,
 *    size+SHA-256 verified, then loaded. The download code remains
 *    only as repair if the bundled copy is corrupt.
 */
public final class WhisperEar {
    private static final Object LOCK = new Object();
    private static volatile long ctx = 0;
    private static volatile String activeModel = "";   // "base-q5_1" / ""
    private static volatile boolean preparing = false;
    private static volatile int preparePercent = 0;
    private static volatile boolean downloading = false;
    private static volatile int downloadPercent = -1; // -1 = not started
    private static volatile String error = "";
    private static volatile String lastTranscript = "";
    private static volatile String lastDiag = "not run yet";
    private static volatile String stageReport = "दूसरा कान अभी तैयार नहीं हुआ";
    // inline debug of the last take fed to Whisper
    private static volatile int lastSamples = 0;
    private static volatile double lastDurationSec = 0;
    private static volatile double lastPeak = 0;
    private static volatile String lastLanguage = "";
    private static volatile String lastModelUsed = "";
    private static volatile String lastTakePath = "";
    private static volatile long lastElapsedMs = 0;
    private static volatile boolean libLoaded = false;
    private static volatile boolean downloadStarted = false;
    private static volatile Context appContext = null;

    private static final String SMALL_ASSET = "model/ggml-base-q5_1.bin";
    static final long SMALL_BYTES = 59707625L;
    static final String SMALL_SHA256 =
            "422f1ae452ade6f30a004d7e5c6a43195e4433bc370bf23fac9cc591f01a8898";
    static final String SMALL_URL =
            "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base-q5_1.bin";
    private static final String SMALL_FILE = "ggml-base-q5_1.bin";
    private static final String SMALL_VERIFIED = "ggml-base-q5_1.verified";

    private WhisperEar() {}

    private static native long nativeLoad(String path);
    private static native String nativeTranscribe(long handle, float[] pcm16k,
                                                  int threads, String language);
    private static native String nativeTranscribeFast(long handle, float[] pcm16k,
                                                      int threads, String language, int maxMs);
    private static native void nativeCancel();
    private static native void nativeFree(long handle);

    /** Abort any in-flight native whisper_full() call immediately. */
    private static final java.util.concurrent.atomic.AtomicLong cancellations =
            new java.util.concurrent.atomic.AtomicLong();
    public static void cancelActive() {
        cancellations.incrementAndGet();
        if (libLoaded) {
            try { nativeCancel(); } catch (Throwable ignored) {}
        }
    }

    public static boolean isReady() { return ctx != 0; }
    public static boolean isPreparing() { return preparing; }
    public static int preparePercent() { return preparePercent; }
    public static boolean isDownloading() { return downloading; }
    public static int downloadPercent() { return downloadPercent; }
    public static String activeModel() { return activeModel; }
    public static String error() { return error; }
    public static String lastTranscript() { return lastTranscript; }
    public static String lastDiag() { return lastDiag; }
    public static String stageReport() { return stageReport; }
    public static int lastSamples() { return lastSamples; }
    public static double lastDurationSec() { return lastDurationSec; }
    public static double lastPeak() { return lastPeak; }
    public static String lastLanguage() { return lastLanguage; }
    public static String lastModelUsed() { return lastModelUsed; }
    public static String lastTakePath() { return lastTakePath; }
    public static long lastElapsedMs() { return lastElapsedMs; }

    /** One-line Hindi debug for the inline verdict card; tap speaks it. */
    public static String debugLineHindi(int matchPct) {
        return "जाँच जानकारी: " + lastSamples + " सैंपल, "
                + String.format(Locale.US, "%.1f", lastDurationSec)
                + " सेकंड, समय " + String.format(Locale.US, "%.1f", lastElapsedMs / 1000.0)
                + " सेकंड, मॉडल " + (lastModelUsed.isEmpty() ? activeModel : lastModelUsed)
                + ", भाषा " + ("en".equals(lastLanguage) ? "अंग्रेज़ी" : "हिंदी")
                + "। ऐप ने सुना: "
                + (lastTranscript.isEmpty() ? "कुछ नहीं" : lastTranscript)
                + "। मिलान " + matchPct + " प्रतिशत।";
    }
    public static String debugLineEnglish(int matchPct) {
        return "Debug: " + lastSamples + " samples, "
                + String.format(Locale.US, "%.1f", lastDurationSec)
                + "s, took " + String.format(Locale.US, "%.1f", lastElapsedMs / 1000.0)
                + "s, peak " + String.format(Locale.US, "%.2f", lastPeak)
                + ", model " + (lastModelUsed.isEmpty() ? activeModel : lastModelUsed)
                + ", language " + lastLanguage
                + ". Heard: " + (lastTranscript.isEmpty() ? "nothing" : lastTranscript)
                + ". Match " + matchPct + "%.";
    }

    // ---------- verification helpers (desktop-tested) ----------
    public static String sha256Hex(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new BufferedInputStream(new FileInputStream(f))) {
            byte[] buf = new byte[262144];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }
    /** Exact size + SHA-256. Never trust a partial/corrupt model file. */
    public static boolean verifyModel(File f, long expectedBytes, String expectedSha) {
        try {
            return f != null && f.exists() && f.length() == expectedBytes
                    && expectedSha.equalsIgnoreCase(sha256Hex(f));
        } catch (Exception e) {
            return false;
        }
    }

    public interface Progress { void onProgress(int percent, long doneBytes); }

    /** Download with resume + retry + size/SHA-256 verify.
     *  Resumes from the .part file with an HTTP Range request; if the
     *  server ignores Range (200 instead of 206) it restarts cleanly.
     *  On success the verified file is moved to finalFile. Desktop-
     *  tested against a local Range server. */
    public static boolean downloadModel(String url, File partFile, File finalFile,
                                        long expectedBytes, String expectedSha,
                                        int maxAttempts, Progress progress) {
        for (int attempt = 1; attempt <= Math.max(1, maxAttempts); attempt++) {
            HttpURLConnection conn = null;
            try {
                long have = partFile.exists() ? partFile.length() : 0;
                if (have > expectedBytes) { partFile.delete(); have = 0; }
                if (have == expectedBytes && verifyModel(partFile, expectedBytes, expectedSha)) {
                    return moveIntoPlace(partFile, finalFile);
                }
                // Manual redirect handling: HuggingFace resolve -> CDN
                // 302. HttpURLConnection's automatic redirect can drop
                // the Range header, which would silently restart the
                // 190 MB download instead of resuming it.
                String currentUrl = url;
                int code = -1;
                for (int hop = 0; hop < 6; hop++) {
                    conn = (HttpURLConnection) new URL(currentUrl).openConnection();
                    conn.setConnectTimeout(20000);
                    conn.setReadTimeout(60000);
                    conn.setInstanceFollowRedirects(false);
                    if (have > 0)
                        conn.setRequestProperty("Range", "bytes=" + have + "-");
                    code = conn.getResponseCode();
                    if (code == 301 || code == 302 || code == 303
                            || code == 307 || code == 308) {
                        String loc = conn.getHeaderField("Location");
                        conn.disconnect();
                        conn = null;
                        if (loc == null) throw new IOException("redirect without Location");
                        currentUrl = new URL(new URL(currentUrl), loc).toString();
                        continue;
                    }
                    break;
                }
                boolean append;
                if (code == HttpURLConnection.HTTP_PARTIAL) {
                    append = have > 0;
                } else if (code == HttpURLConnection.HTTP_OK) {
                    append = false; have = 0; // server ignored Range: restart
                } else {
                    throw new IOException("HTTP " + code);
                }
                long done = append ? have : 0;
                try (InputStream in = new BufferedInputStream(conn.getInputStream());
                     BufferedOutputStream out = new BufferedOutputStream(
                             new FileOutputStream(partFile, append))) {
                    byte[] buf = new byte[262144];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (progress != null && expectedBytes > 0)
                            progress.onProgress(
                                    (int) Math.min(100, done * 100 / expectedBytes), done);
                    }
                }
                if (partFile.length() == expectedBytes
                        && verifyModel(partFile, expectedBytes, expectedSha)) {
                    return moveIntoPlace(partFile, finalFile);
                }
                if (partFile.length() >= expectedBytes) {
                    // full size but hash mismatch: corrupt, start over
                    partFile.delete();
                }
                // short file: keep .part, next attempt resumes
            } catch (Exception e) {
                error = "download attempt " + attempt + ": " + e.getClass().getSimpleName()
                        + " " + e.getMessage();
            } finally {
                if (conn != null) conn.disconnect();
            }
            if (attempt < maxAttempts) {
                try { Thread.sleep(Math.min(15000, 2000L * attempt)); }
                catch (InterruptedException ie) { Thread.currentThread().interrupt(); return false; }
            }
        }
        return false;
    }
    private static boolean moveIntoPlace(File part, File fin) {
        if (fin.exists()) fin.delete();
        return part.renameTo(fin);
    }

    // ---------- prepare / load ----------
    /** Load the best verified model available now (small if already
     *  downloaded+verified, else bundled base), then make sure the
     *  small-model download is running in the background. Blocking
     *  only for the local copy/load; call from a background thread. */
    public static boolean prepare(Context c) {
        appContext = c.getApplicationContext();
        synchronized (LOCK) {
            if (ctx != 0) { preparePercent = 100; return true; }
            if (preparing) return false;
            preparing = true;
            try {
                File dir = modelDir(c);
                File small = new File(dir, SMALL_FILE);
                System.loadLibrary("whisper");
                libLoaded = true;
                // v28: bundled model copied from APK assets; cache verification marker
                // (size + mtime + sha) so cold start never re-hashes 60 MB every time.
                File marker = new File(dir, SMALL_VERIFIED);
                if (!(small.exists() && small.length() == SMALL_BYTES
                        && (isVerifiedCached(marker, small)
                            || verifyAndCache(marker, small, SMALL_BYTES, SMALL_SHA256)))) {
                    stageReport = "मॉडल तैयार हो रहा है: 0%।";
                    ensureSmallCopied(c, small);
                    writeVerifiedMarker(marker, small, SMALL_SHA256);
                }
                stageReport = "इंजन चालू हो रहा है…";
                if (!loadLocked(small, "base-q5_1")) {
                    throw new IllegalStateException(
                            "whisper model load failed (handle 0)");
                }
                preparePercent = 100;
                downloadPercent = 100;
                stageReport = "कान तैयार है (ऑफ़लाइन)।";
                return true;
            } catch (Throwable t) {
                ctx = 0;
                activeModel = "";
                error = t.getClass().getSimpleName() + ": "
                        + String.valueOf(t.getMessage());
                stageReport = "कान तैयार नहीं हो पाया: " + error
                        + "। रिकॉर्डिंग सुरक्षित है।";
                lastDiag = "prepare failed: " + error;
                return false;
            } finally {
                preparing = false;
            }
        }
    }

    private static boolean isVerifiedCached(File marker, File model) {
        if (!marker.exists() || !model.exists()) return false;
        try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.FileReader(marker))) {
            String line = br.readLine();
            String want = model.length() + ":" + model.lastModified() + ":" + SMALL_SHA256;
            return want.equalsIgnoreCase(line == null ? "" : line.trim());
        } catch (Exception e) {
            return false;
        }
    }

    private static void writeVerifiedMarker(File marker, File model, String sha) {
        try (FileOutputStream fos = new FileOutputStream(marker)) {
            String s = model.length() + ":" + model.lastModified() + ":" + sha + "\n";
            fos.write(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception ignored) {}
    }

    private static boolean verifyAndCache(File marker, File model, long bytes, String sha) {
        if (verifyModel(model, bytes, sha)) {
            writeVerifiedMarker(marker, model, sha);
            return true;
        }
        return false;
    }

    private static File modelDir(Context c) {
        File dir = new File(c.getFilesDir(), "whisper");
        dir.mkdirs();
        return dir;
    }

    private static void ensureSmallCopied(Context c, File small) throws Exception {
        File tmp = new File(small.getParentFile(), "small.tmp");
        long done = 0;
        try (InputStream in = new BufferedInputStream(c.getAssets().open(SMALL_ASSET));
             BufferedOutputStream out = new BufferedOutputStream(
                     new FileOutputStream(tmp))) {
            byte[] buf = new byte[262144];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                done += n;
                preparePercent = (int) Math.min(90, done * 90 / SMALL_BYTES);
                stageReport = "तेज़ मॉडल ऐप से तैयार हो रहा है: "
                        + (done * 100 / SMALL_BYTES) + "%।";
            }
        }
        if (tmp.length() != SMALL_BYTES)
            throw new IllegalStateException("model copy incomplete: "
                    + tmp.length() + " of " + SMALL_BYTES);
        if (!verifyModel(tmp, SMALL_BYTES, SMALL_SHA256)) {
            tmp.delete();
            throw new IllegalStateException("model copy hash mismatch");
        }
        if (small.exists()) small.delete();
        if (!tmp.renameTo(small))
            throw new IllegalStateException("model move failed");
    }

    /** Caller holds LOCK. Returns false (handle 0) instead of hiding it. */
    private static boolean loadLocked(File model, String name) {
        long h = nativeLoad(model.getAbsolutePath());
        if (h == 0) {
            error = "nativeLoad returned 0 for " + name;
            return false;
        }
        ctx = h;
        activeModel = name;
        error = "";
        return true;
    }

    /** Start the small-model download once (background thread).
     *  Caller holds LOCK; the download itself runs outside the lock so
     *  checking with the base model is never blocked by it. */
    private static void ensureSmallDownloadLocked() {
        if (downloadStarted || "base-q5_1".equals(activeModel)) return;
        final Context c = appContext;
        if (c == null) return;
        File dir = modelDir(c);
        final File small = new File(dir, SMALL_FILE);
        if (small.exists() && small.length() == SMALL_BYTES) return;
        downloadStarted = true;
        downloading = true;
        if (downloadPercent < 0) downloadPercent = 0;
        final File part = new File(dir, SMALL_FILE + ".part");
        Thread t = new Thread(() -> {
            boolean ok = downloadModel(SMALL_URL, part, small,
                    SMALL_BYTES, SMALL_SHA256, 5,
                    (pct, done) -> {
                        downloadPercent = pct;
                        stageReport = "कान तैयार है। मॉडल: "
                                + (activeModel.isEmpty() ? "base-q5_1 (ऐप वाला)" : activeModel)
                                + "। मॉडल रिपेयर डाउनलोड हो रहा है: " + pct + "%।";
                    });
            downloading = false;
            if (!ok) {
                downloadStarted = false; // allow a later retry
                stageReport = "मॉडल डाउनलोड नहीं हो पाया (इंटरनेट जाँचो)। "
                        + "अभी मॉडल: " + activeModel + " चल रहा है।";
                return;
            }
            downloadPercent = 100;
            // swap base -> repaired base under the lock (never mid-transcribe)
            synchronized (LOCK) {
                try {
                    System.loadLibrary("whisper");
                    long old = ctx;
                    long h = nativeLoad(small.getAbsolutePath());
                    if (h != 0) {
                        ctx = h;
                        activeModel = "base-q5_1";
                        error = "";
                        preparePercent = 100;
                        stageReport = "तगड़ा कान तैयार है। मॉडल: base-q5_1 (डाउनलोड वाला)।";
                        if (old != 0) nativeFree(old);
                    } else {
                        error = "nativeLoad returned 0 for base-q5_1";
                        stageReport = "मॉडल डाउनलोड हो गया पर चालू नहीं हुआ। "
                                + "अभी मॉडल: " + activeModel + " चल रहा है। वजह: " + error;
                    }
                } catch (Throwable th) {
                    error = th.getClass().getSimpleName() + ": " + th.getMessage();
                    stageReport = "मॉडल चालू नहीं हुआ। अभी मॉडल: "
                            + activeModel + "। वजह: " + error;
                }
            }
        }, "whisper-small-download");
        t.setDaemon(true);
        t.start();
    }

    // ---------- transcribe ----------
    public static String transcribe(File wav) {
        return transcribe(wav, "");
    }

    /** Transcribe a take. Language comes from the expected line
     *  (Hindi/Hinglish -> "hi", English -> "en", default "hi").
     *  Audio is converted to true 16 kHz mono float -1..1 first.
     *  Returns transcript or null on failure (stage report says why). */
    public static String transcribe(File wav, String expectedLine) {
        return transcribe(wav, expectedLine, 5800);
    }

    private static volatile String remoteHindiMode = "auto";
    public static void setRemoteHindiMode(String mode) {
        if ("hi".equals(mode) || "ur".equals(mode) || "auto".equals(mode)) {
            remoteHindiMode = mode;
        }
    }
    public static String remoteHindiMode() { return remoteHindiMode; }

    public static String transcribe(File wav, String expectedLine, int maxMs) {
        String lang = TextUtil.whisperLanguage(expectedLine);
        if ("hi".equals(lang)) {
            String first = "ur".equals(remoteHindiMode) ? "ur" : "hi";
            return transcribeWithLang(wav, first, maxMs);
        }
        return transcribeWithLang(wav, lang, maxMs);
    }

    /** Decode with the script language first (or remote override); if it doesn't pass
     *  and budget remains, try the alternate language once and return whichever matches better. */
    public static String transcribeBest(File wav, String expectedLine,
                                        java.util.Map<String, java.util.List<String>> dict,
                                        int maxMs, java.util.concurrent.atomic.AtomicBoolean cancelled) {
        long request = cancellations.get();
        if (cancelled.get()) return null;
        String baseLang = TextUtil.whisperLanguage(expectedLine);
        String firstLang;
        String altLang;
        if (!"hi".equals(baseLang)) {
            firstLang = baseLang;
            altLang = "hi";
        } else {
            firstLang = "hi";
            altLang = expectedLine.matches("(?s).*[a-zA-Z0-9०-९].*") ? "en" : "hi";
        }
        long t0 = android.os.SystemClock.elapsedRealtime();
        int primaryBudget = maxMs;
        String firstText = transcribeWithLang(wav, firstLang, primaryBudget, request);
        if (request != cancellations.get()) return null;
        if (firstText != null && !firstText.isEmpty()) {
            TextUtil.Match firstMatch = TextUtil.matchDict(expectedLine, firstText, dict);
            if (firstMatch.pass) return firstText;
            long rem = maxMs - (android.os.SystemClock.elapsedRealtime() - t0);
            if (rem < 1100) return firstText;
            String altText = transcribeWithLang(wav, altLang, (int) rem, request, true);
            if (altText == null || altText.isEmpty()) {
                lastTranscript = firstText;
                lastLanguage = firstLang;
                return firstText;
            }
            TextUtil.Match altMatch = TextUtil.matchDict(expectedLine, altText, dict);
            if ((altMatch.pass && !firstMatch.pass)
                    || (altMatch.pass == firstMatch.pass && altMatch.percent > firstMatch.percent)) {
                return altText;
            }
            lastTranscript = firstText;
            lastLanguage = firstLang;
            return firstText;
        }
        long rem = maxMs - (android.os.SystemClock.elapsedRealtime() - t0);
        if (rem >= 900) {
            return transcribeWithLang(wav, firstLang, (int) rem, request, true);
        }
        return firstText;
    }

    public static String transcribeWithLang(File wav, String lang, int maxMs) {
        return transcribeWithLang(wav, lang, maxMs, cancellations.get());
    }
    private static String transcribeWithLang(File wav, String lang, int maxMs, long request) {
        return transcribeWithLang(wav, lang, maxMs, request, false);
    }

    // Retry only within the original deadline. This copy never reaches the final mix.
    private static String transcribeWithLang(File wav, String lang, int maxMs, long request, boolean strong) {
        long t0 = android.os.SystemClock.elapsedRealtime();
        synchronized (LOCK) {
            if (request != cancellations.get() || android.os.SystemClock.elapsedRealtime()-t0 >= maxMs) return null;
            if (ctx == 0) {
                lastDiag = "not run: model not ready (" + error + ")";
                return null;
            }
            if (wav == null || !wav.exists()) {
                lastDiag = "not run: take file missing";
                return null;
            }
            try {
                byte[] pcm16k = AudioUtil.readPcm16kMono(wav);
                byte[] asr = strong ? AudioUtil.prepareForAsrStrong(pcm16k) : AudioUtil.prepareForAsr(pcm16k);
                float[] f = AudioUtil.pcm16ToFloat(asr);
                String safeLang = (lang == null || lang.isEmpty()) ? "ur" : lang;
                lastSamples = f.length;
                lastDurationSec = f.length / 16000.0;
                lastPeak = AudioUtil.peakFloat(f);
                lastLanguage = safeLang;
                lastModelUsed = activeModel;
                lastTakePath = wav.getAbsolutePath();
                int threads = Math.max(2, Math.min(8,
                        Runtime.getRuntime().availableProcessors()));
                int budgetMs = maxMs;
                StringBuilder transcript = new StringBuilder();
                for (int start = 0; start < f.length;) {
                    if (request != cancellations.get()) return null;
                    int remaining = budgetMs - (int)(android.os.SystemClock.elapsedRealtime() - t0);
                    if (remaining < 400) return null; // never score a truncated first window
                    int end = AudioUtil.asrWindowEnd(f, start);
                    float[] chunk = start == 0 && end == f.length
                            ? f : java.util.Arrays.copyOfRange(f, start, end);
                    String part;
                    try {
                        part = nativeTranscribeFast(ctx, chunk, threads, safeLang, remaining);
                    } catch (UnsatisfiedLinkError olderLibrary) {
                        part = nativeTranscribe(ctx, chunk, threads, safeLang);
                    }
                    if (request != cancellations.get()) return null;
                    if (part != null && !part.trim().isEmpty()) {
                        if (transcript.length() > 0) transcript.append(' ');
                        transcript.append(part.trim());
                    }
                    start = end;
                }
                String text = transcript.toString();
                long ms = android.os.SystemClock.elapsedRealtime() - t0;
                lastElapsedMs = ms;
                lastTranscript = text == null ? "" : text.trim();
                lastDiag = String.format(Locale.US,
                        "whisper-%s lang=%s %d samples %.1fs peak=%.2f %d threads %dms (cap %dms) -> \"%s\"",
                        activeModel, safeLang, f.length, lastDurationSec,
                        lastPeak, threads, ms, budgetMs, lastTranscript);
                return lastTranscript;
            } catch (Throwable t) {
                lastElapsedMs = 0;
                error = t.getClass().getSimpleName() + ": "
                        + String.valueOf(t.getMessage());
                lastDiag = "ERROR " + error;
                return null;
            }
        }
    }

    public static String diagReport() {
        return "Whisper ear (on-device): "
                + (ctx != 0 ? "READY model=" + activeModel : preparing
                        ? "PREPARING " + preparePercent + "%" : "NOT READY")
                + "\nSmall download: " + (downloadPercent < 0 ? "not started"
                        : downloadPercent + "%" + (downloading ? " (running)" : ""))
                + "\nStage: " + stageReport
                + "\nError: " + (error.isEmpty() ? "none" : error)
                + "\nLast: " + lastDiag + "\n";
    }
}
