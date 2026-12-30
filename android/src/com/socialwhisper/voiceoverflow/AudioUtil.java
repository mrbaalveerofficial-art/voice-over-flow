package com.socialwhisper.voiceoverflow;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.List;

/** WAV read/write, silence trim, loudness lift, merge. 16 kHz mono 16-bit PCM. */
public final class AudioUtil {
    public static final int SAMPLE_RATE = 16000;
    private AudioUtil() {}

    public static void writeWav(File out, byte[] pcm) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(out)) {
            writeHeader(fos, pcm.length);
            fos.write(pcm);
        }
    }

    private static void writeHeader(FileOutputStream fos, int dataLen) throws IOException {
        int byteRate = SAMPLE_RATE * 2;
        byte[] h = new byte[44];
        putStr(h, 0, "RIFF"); putInt(h, 4, 36 + dataLen);
        putStr(h, 8, "WAVE"); putStr(h, 12, "fmt ");
        putInt(h, 16, 16); putShort(h, 20, 1); putShort(h, 22, 1);
        putInt(h, 24, SAMPLE_RATE); putInt(h, 28, byteRate);
        putShort(h, 32, 2); putShort(h, 34, 16);
        putStr(h, 36, "data"); putInt(h, 40, dataLen);
        fos.write(h);
    }

    private static void putStr(byte[] b, int off, String s) {
        for (int i = 0; i < s.length(); i++) b[off + i] = (byte) s.charAt(i);
    }
    private static void putInt(byte[] b, int off, int v) {
        b[off] = (byte) v; b[off + 1] = (byte) (v >> 8);
        b[off + 2] = (byte) (v >> 16); b[off + 3] = (byte) (v >> 24);
    }
    private static void putShort(byte[] b, int off, int v) {
        b[off] = (byte) v; b[off + 1] = (byte) (v >> 8);
    }

    /** Returns PCM bytes of a WAV file (parses chunks properly). */
    public static byte[] readPcm(File wav) throws IOException {
        if (wav == null || !wav.exists()) return new byte[0];
        WavInfo w = parseWav(wav);
        long start = w.valid ? w.dataOffset : (wav.length() > 44 && isWavHeader(wav) ? 44 : 0);
        long dataLen = w.valid ? w.dataLength : Math.max(0, wav.length() - start);
        if (dataLen <= 0) return new byte[0];
        if (dataLen > Integer.MAX_VALUE - 8) throw new IOException("WAV too large for memory read");
        byte[] pcm = new byte[(int) dataLen];
        try (FileInputStream fis = new FileInputStream(wav)) {
            long skipped = 0;
            while (skipped < start) {
                long n = fis.skip(start - skipped);
                if (n <= 0) {
                    if (fis.read() < 0) return new byte[0];
                    skipped++;
                } else {
                    skipped += n;
                }
            }
            int read = 0;
            while (read < pcm.length) {
                int r = fis.read(pcm, read, pcm.length - read);
                if (r < 0) break;
                read += r;
            }
            if (read == pcm.length) return pcm;
            byte[] exact = new byte[read];
            System.arraycopy(pcm, 0, exact, 0, read);
            return exact;
        }
    }

    private static boolean isWavHeader(File f) {
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] h = new byte[12];
            if (fis.read(h) < 12) return false;
            return "RIFF".equals(new String(h, 0, 4, "US-ASCII"))
                    && "WAVE".equals(new String(h, 8, 4, "US-ASCII"));
        } catch (Exception e) { return false; }
    }

    /** Stream a raw PCM temp file into a WAV without loading it into RAM. */
    public static void writeWavFromPcmFile(File out, File rawPcm) throws IOException {
        if (out == null) throw new IOException("Output file is null");
        long dataLen = (rawPcm != null && rawPcm.exists()) ? rawPcm.length() : 0;
        dataLen -= (dataLen % 2); // keep 16-bit frame alignment
        if (dataLen > 0x7FFFFFD0L) throw new IOException("Audio exceeds 2 GiB WAV limit");
        File dir = out.getParentFile();
        if (dir != null) dir.mkdirs();
        File tmp = File.createTempFile(out.getName() + ".", ".wav.tmp", dir);
        boolean ok = false;
        try {
            try (FileOutputStream fos = new FileOutputStream(tmp)) {
                writeHeader(fos, (int) dataLen);
                if (rawPcm != null && rawPcm.exists() && dataLen > 0) {
                    try (FileInputStream fis = new FileInputStream(rawPcm)) {
                        byte[] buf = new byte[8192];
                        long rem = dataLen;
                        while (rem > 0) {
                            int r = fis.read(buf, 0, (int) Math.min(buf.length, rem));
                            if (r <= 0) break;
                            fos.write(buf, 0, r);
                            rem -= r;
                        }
                    }
                }
            }
            if (out.exists()) out.delete();
            if (!tmp.renameTo(out)) {
                try (FileInputStream in = new FileInputStream(tmp);
                     FileOutputStream fos = new FileOutputStream(out)) {
                    byte[] buf = new byte[8192]; int r;
                    while ((r = in.read(buf)) > 0) fos.write(buf, 0, r);
                }
            }
            ok = true;
        } finally {
            if (!ok || tmp.exists()) tmp.delete();
        }
    }

    private static int sample(byte[] pcm, int idx) {
        int lo = pcm[idx * 2] & 0xFF;
        int hi = pcm[idx * 2 + 1];
        return (hi << 8) | lo;
    }

    /** Trim excess silence at both edges, keeping a small natural pad. */
    public static byte[] trimSilence(byte[] pcm) {
        int frames = pcm.length / 2;
        if (frames == 0) return pcm;
        int threshold = 350; // ~ -39 dBFS
        int first = 0, last = frames - 1;
        while (first < frames && Math.abs(sample(pcm, first)) < threshold) first++;
        while (last > first && Math.abs(sample(pcm, last)) < threshold) last--;
        if (first >= frames) return pcm; // all quiet: keep as-is
        int pad = SAMPLE_RATE * 60 / 1000; // 60 ms pad
        first = Math.max(0, first - pad);
        last = Math.min(frames - 1, last + pad);
        byte[] out = new byte[(last - first + 1) * 2];
        System.arraycopy(pcm, first * 2, out, 0, out.length);
        return out;
    }

    /** Peak-normalize toward -1 dBFS with a sane gain cap (quiet voice lift). */
    public static byte[] normalize(byte[] pcm) {
        int frames = pcm.length / 2;
        int peak = 0;
        for (int i = 0; i < frames; i++) peak = Math.max(peak, Math.abs(sample(pcm, i)));
        if (peak == 0) return pcm;
        double target = 32767 * 0.89;
        double gain = Math.min(target / peak, 4.0);
        if (gain > 0.99 && gain <= 1.01) return pcm;
        byte[] out = new byte[pcm.length];
        for (int i = 0; i < frames; i++) {
            int v = (int) Math.round(sample(pcm, i) * gain);
            v = Math.max(-32768, Math.min(32767, v));
            out[i * 2] = (byte) v;
            out[i * 2 + 1] = (byte) (v >> 8);
        }
        return out;
    }

    /**
     * Final enhance + merge, only at the end: trim each take's excess edge
     * silence, lift loudness, join with natural ~260 ms gaps. Atomic temp output.
     */
    public static void mergeFinal(List<File> takes, File out) throws IOException {
        int gapFrames = SAMPLE_RATE * 260 / 1000;
        File dir = out.getParentFile();
        if (dir != null) dir.mkdirs();
        File bodyTmp = File.createTempFile(out.getName() + ".", ".body.tmp", dir);
        File wavTmp = File.createTempFile(out.getName() + ".", ".wav.tmp", dir);
        long total = 0;
        boolean first = true;
        byte[] silence = new byte[8192];
        try {
            try (FileOutputStream fos = new FileOutputStream(bodyTmp)) {
                for (File t : takes) {
                    if (t == null || !t.exists()) continue;
                    WavInfo wi = parseWav(t);
                    long dataOff = wi.valid ? wi.dataOffset : 44;
                    long frames = wi.valid ? wi.dataLength / 2 : Math.max(0, (t.length() - 44) / 2);
                    if (frames <= 0) continue;
                    long[] bounds = trimBounds(t, dataOff, frames);
                    long from = bounds[0], to = bounds[1];
                    if (to < from) continue;
                    int peak = peakInRange(t, dataOff, from, to);
                    double gain = 1.0;
                    if (peak > 0) {
                        double target = 32767 * 0.89;
                        gain = Math.min(target / peak, 4.0);
                        if (gain > 0.99 && gain <= 1.01) gain = 1.0;
                    }
                    if (!first) {
                        long gapBytes = gapFrames * 2L;
                        while (gapBytes > 0) {
                            int n = (int) Math.min(silence.length, gapBytes);
                            fos.write(silence, 0, n);
                            gapBytes -= n;
                            total += n;
                        }
                    }
                    total += copyRangeWithGain(t, dataOff, from, to, gain, fos);
                    first = false;
                }
            }
            if (total > 0x7FFFFFD0L) throw new IOException("Merged WAV exceeds 2 GiB limit");
            try (FileOutputStream fos = new FileOutputStream(wavTmp);
                 FileInputStream fis = new FileInputStream(bodyTmp)) {
                writeHeader(fos, (int) total);
                byte[] buf = new byte[8192];
                int r;
                while ((r = fis.read(buf)) > 0) fos.write(buf, 0, r);
            }
            if (out.exists()) out.delete();
            if (!wavTmp.renameTo(out)) {
                try (FileInputStream in = new FileInputStream(wavTmp);
                     FileOutputStream fos = new FileOutputStream(out)) {
                    byte[] buf = new byte[8192]; int r;
                    while ((r = in.read(buf)) > 0) fos.write(buf, 0, r);
                }
            }
        } finally {
            bodyTmp.delete();
            wavTmp.delete();
        }
    }

    /** First/last non-silent frame (60 ms pad kept), odd-byte-safe chunked scan. */
    private static long[] trimBounds(File wav, long dataOffset, long frames) throws IOException {
        int threshold = 350;
        long first = -1, last = -1, idx = 0;
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(dataOffset);
            long rem = frames * 2L;
            byte[] buf = new byte[8192];
            int carryLen = 0;
            while (rem > 0) {
                int want = (int) Math.min(buf.length - carryLen, rem);
                int r = raf.read(buf, carryLen, want);
                if (r <= 0) break;
                rem -= r;
                int avail = carryLen + r;
                int even = avail & ~1;
                for (int i = 0; i < even; i += 2) {
                    int v = (buf[i] & 0xFF) | (buf[i + 1] << 8);
                    if (Math.abs(v) >= threshold) {
                        if (first < 0) first = idx;
                        last = idx;
                    }
                    idx++;
                }
                if (avail > even) { buf[0] = buf[even]; carryLen = 1; } else carryLen = 0;
            }
        }
        if (first < 0) return new long[]{0, frames - 1}; // all quiet: keep
        long pad = SAMPLE_RATE * 60L / 1000;
        return new long[]{Math.max(0, first - pad),
                Math.min(frames - 1, last + pad)};
    }

    private static int peakInRange(File wav, long dataOffset, long from, long to) throws IOException {
        int peak = 0;
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(dataOffset + from * 2);
            long remaining = (to - from + 1) * 2;
            byte[] buf = new byte[8192];
            int carryLen = 0;
            while (remaining > 0) {
                int r = raf.read(buf, carryLen, (int) Math.min(buf.length - carryLen, remaining));
                if (r <= 0) break;
                remaining -= r;
                int avail = carryLen + r;
                int even = avail & ~1;
                for (int i = 0; i < even; i += 2) {
                    int v = (buf[i] & 0xFF) | (buf[i + 1] << 8);
                    peak = Math.max(peak, Math.abs(v));
                }
                if (avail > even) { buf[0] = buf[even]; carryLen = 1; } else carryLen = 0;
            }
        }
        return peak;
    }

    private static long copyRangeWithGain(File wav, long dataOffset, long from, long to,
                                          double gain, FileOutputStream fos)
            throws IOException {
        long written = 0;
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(dataOffset + from * 2);
            long remaining = (to - from + 1) * 2;
            byte[] buf = new byte[8192];
            int carryLen = 0;
            while (remaining > 0) {
                int r = raf.read(buf, carryLen, (int) Math.min(buf.length - carryLen, remaining));
                if (r <= 0) break;
                remaining -= r;
                int avail = carryLen + r;
                int even = avail & ~1;
                if (gain != 1.0) {
                    for (int i = 0; i < even; i += 2) {
                        int v = (buf[i] & 0xFF) | (buf[i + 1] << 8);
                        int o = (int) Math.round(v * gain);
                        o = Math.max(-32768, Math.min(32767, o));
                        buf[i] = (byte) o;
                        buf[i + 1] = (byte) (o >> 8);
                    }
                }
                if (even > 0) {
                    fos.write(buf, 0, even);
                    written += even;
                }
                if (avail > even) { buf[0] = buf[even]; carryLen = 1; } else carryLen = 0;
            }
        }
        return written;
    }

    public static long durationMs(File wav) {
        if (wav == null || !wav.exists()) return 0;
        WavInfo w = parseWav(wav);
        if (w.valid && w.sampleRate > 0 && w.channels > 0 && w.bits > 0) {
            long bytesPerSec = (long) w.sampleRate * w.channels * Math.max(1, w.bits / 8);
            if (bytesPerSec > 0) return w.dataLength * 1000L / bytesPerSec;
        }
        long bytes = Math.max(0, wav.length() - 44);
        return bytes * 1000 / (SAMPLE_RATE * 2);
    }

    // ---------- capture proof: is the voice actually in the WAV? ----------
    public static final class Stats {
        public double rms;       // 0..32768 scale
        public double peak;      // 0..32768 scale
        public double rmsDb;     // dBFS
        public double peakDb;    // dBFS
        public double voiceRatio;// fraction of 20ms frames above -45 dBFS
        public double seconds;
        public boolean silent;   // no real voice reached the file
        public boolean clipped;  // peak near full scale (>= 32400)
        public int level;        // 0..100 friendly mic level
    }
    public static Stats analyse(byte[] pcm) {
        Stats st = new Stats();
        int frames = pcm == null ? 0 : pcm.length / 2;
        st.seconds = frames / (double) SAMPLE_RATE;
        if (frames == 0) { st.silent = true; st.rmsDb = -120; st.peakDb = -120; return st; }
        double mean = 0;
        for (int i = 0; i < frames; i++) mean += sample(pcm, i);
        mean /= frames;
        double sum = 0; double peak = 0;
        int frame = SAMPLE_RATE / 50; int voiceFrames = 0, totalFrames = 0;
        for (int f = 0; f + frame <= frames; f += frame) {
            double fs = 0;
            for (int i = f; i < f + frame; i++) {
                double v = sample(pcm, i) - mean; fs += v * v;
            }
            double frms = Math.sqrt(fs / frame);
            totalFrames++;
            if (frms > 180) voiceFrames++; // about -45 dBFS
        }
        for (int i = 0; i < frames; i++) {
            int raw = sample(pcm, i);
            double v = raw - mean;
            sum += v * v;
            peak = Math.max(peak, Math.abs(v));
            if (Math.abs(raw) >= 32400) st.clipped = true;
        }
        st.rms = Math.sqrt(sum / frames);
        st.peak = peak;
        st.rmsDb = 20 * Math.log10(Math.max(1e-6, st.rms / 32768.0));
        st.peakDb = 20 * Math.log10(Math.max(1e-6, st.peak / 32768.0));
        st.voiceRatio = totalFrames > 0 ? (double) voiceFrames / totalFrames : 0;
        st.silent = (st.rms < 90 && st.voiceRatio < 0.03) || (st.peak < 350 && st.voiceRatio < 0.03);
        st.level = (int) Math.max(0, Math.min(100, Math.round((st.peakDb + 50.0) * 2.0)));
        return st;
    }
    /** Streaming analyse: fixed 8 KB chunk, odd-byte safe, DC-corrected. */
    public static Stats analyseFile(File wav) {
        Stats st = new Stats();
        try {
            if (wav == null || !wav.exists()) { st.silent = true; st.rmsDb = -120; st.peakDb = -120; return st; }
            WavInfo wi = parseWav(wav);
            long dataOff = wi.valid ? wi.dataOffset : 44;
            long dataLen = wi.valid ? wi.dataLength : Math.max(0, wav.length() - 44);
            long frames = Math.max(0, dataLen / 2);
            st.seconds = frames / (double) SAMPLE_RATE;
            if (frames == 0) { st.silent = true; st.rmsDb = -120; st.peakDb = -120; return st; }
            // Pass 1: DC mean
            double totalSum = 0; long seen = 0;
            byte[] buf = new byte[8192];
            try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
                raf.seek(dataOff);
                long rem = frames * 2L;
                int carryLen = 0;
                while (rem > 0) {
                    int r = raf.read(buf, carryLen, (int) Math.min(buf.length - carryLen, rem));
                    if (r <= 0) break;
                    rem -= r;
                    int avail = carryLen + r, even = avail & ~1;
                    for (int i = 0; i < even; i += 2) {
                        totalSum += (buf[i] & 0xFF) | (buf[i + 1] << 8);
                        seen++;
                    }
                    if (avail > even) { buf[0] = buf[even]; carryLen = 1; } else carryLen = 0;
                }
            }
            if (seen == 0) { st.silent = true; st.rmsDb = -120; st.peakDb = -120; return st; }
            double mean = totalSum / seen;
            st.seconds = seen / (double) SAMPLE_RATE;
            // Pass 2: DC-removed RMS, peak, clip, voiceRatio
            int frame = SAMPLE_RATE / 50;
            double sum = 0, peak = 0;
            double frameSum = 0; int frameCount = 0;
            int voiceFrames = 0, totalFrames = 0;
            try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
                raf.seek(dataOff);
                long rem = seen * 2L;
                int carryLen = 0;
                while (rem > 0) {
                    int r = raf.read(buf, carryLen, (int) Math.min(buf.length - carryLen, rem));
                    if (r <= 0) break;
                    rem -= r;
                    int avail = carryLen + r, even = avail & ~1;
                    for (int i = 0; i < even; i += 2) {
                        int raw = (buf[i] & 0xFF) | (buf[i + 1] << 8);
                        if (Math.abs(raw) >= 32400) st.clipped = true;
                        double v = raw - mean;
                        double sq = v * v;
                        sum += sq;
                        peak = Math.max(peak, Math.abs(v));
                        frameSum += sq;
                        if (++frameCount == frame) {
                            if (Math.sqrt(frameSum / frame) > 180) voiceFrames++;
                            totalFrames++;
                            frameSum = 0; frameCount = 0;
                        }
                    }
                    if (avail > even) { buf[0] = buf[even]; carryLen = 1; } else carryLen = 0;
                }
            }
            st.rms = Math.sqrt(sum / seen);
            st.peak = peak;
            st.rmsDb = 20 * Math.log10(Math.max(1e-6, st.rms / 32768.0));
            st.peakDb = 20 * Math.log10(Math.max(1e-6, st.peak / 32768.0));
            st.voiceRatio = totalFrames > 0 ? (double) voiceFrames / totalFrames : 0;
            st.silent = (st.rms < 90 && st.voiceRatio < 0.03) || (st.peak < 350 && st.voiceRatio < 0.03);
            st.level = (int) Math.max(0, Math.min(100, Math.round((st.peakDb + 50.0) * 2.0)));
            return st;
        } catch (Exception e) {
            st.silent = true; st.rmsDb = -120; st.peakDb = -120; return st;
        }
    }

    /** Waveform peaks (0..1) by streaming the WAV in chunks, evenly bucketed. */
    public static float[] peaks(File wav, int buckets) {
        float[] out = new float[Math.max(1, buckets)];
        try {
            if (wav == null || !wav.exists()) return out;
            WavInfo wi = parseWav(wav);
            long dataOff = wi.valid ? wi.dataOffset : 44;
            long frames = wi.valid ? wi.dataLength / 2 : Math.max(0, (wav.length() - 44) / 2);
            if (frames <= 0) return out;
            try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
                raf.seek(dataOff);
                long rem = frames * 2L;
                byte[] buf = new byte[8192];
                long idx = 0;
                int carryLen = 0;
                while (rem > 0) {
                    int r = raf.read(buf, carryLen, (int) Math.min(buf.length - carryLen, rem));
                    if (r <= 0) break;
                    rem -= r;
                    int avail = carryLen + r, even = avail & ~1;
                    for (int i = 0; i < even; i += 2) {
                        int b = (int) Math.min(out.length - 1, (idx * out.length) / frames);
                        int v = Math.abs((buf[i] & 0xFF) | (buf[i + 1] << 8));
                        float a = v / 32768f;
                        if (a > out[b]) out[b] = a;
                        idx++;
                    }
                    if (avail > even) { buf[0] = buf[even]; carryLen = 1; } else carryLen = 0;
                }
            }
        } catch (Exception ignored) {}
        return out;
    }
    /** Pick calibration winner: highest voice-frame RMS, peak as tiebreak.
     *  Returns -1 when every source was silent. Pure logic, desktop-tested. */
    public static int chooseBestSource(double[] rmsPerSource, double[] peakPerSource) {
        if (rmsPerSource == null || peakPerSource == null) return -1;
        int n = Math.min(rmsPerSource.length, peakPerSource.length);
        int best = -1; double bestScore = 0;
        for (int i = 0; i < n; i++) {
            double score = rmsPerSource[i] + peakPerSource[i] * 0.05;
            if (rmsPerSource[i] > 60 && score > bestScore) { bestScore = score; best = i; }
        }
        return best;
    }
    /** Next source to auto-try after a silent take (rotation, never same). */
    public static int nextSourceIndex(int current, int count) {
        if (count <= 1) return 0;
        return Math.floorMod(current + 1, count);
    }

    // ---------- mic route descriptor (v15 calibration) ----------
    public static final class Route {
        public final int kind, source, sampleRate, channels, format;
        public final boolean bluetooth;
        public Route(int kind, int source, int sampleRate, int channels,
                     int format, boolean bluetooth) {
            this.kind = kind; this.source = source;
            this.sampleRate = sampleRate; this.channels = channels;
            this.format = format; this.bluetooth = bluetooth;
        }
        public String encode() {
            return kind + "," + source + "," + sampleRate + "," + channels
                    + "," + format + "," + (bluetooth ? 1 : 0);
        }
        public static Route decode(String s, Route fallback) {
            try {
                if (s == null) return fallback;
                String[] a = s.split(",");
                if (a.length != 6) return fallback;
                Route r = new Route(Integer.parseInt(a[0]), Integer.parseInt(a[1]),
                        Integer.parseInt(a[2]), Integer.parseInt(a[3]),
                        Integer.parseInt(a[4]), "1".equals(a[5]));
                if (r.kind < 0 || r.kind > 1 || r.format < 0 || r.format > 2
                        || r.sampleRate < 8000 || r.sampleRate > 192000
                        || r.channels < 1 || r.channels > 2) return fallback;
                return r;
            } catch (Exception e) { return fallback; }
        }
        public String label(String sourceName) {
            return (kind == 1 ? (format == 2 ? "MediaRecorder AMR " : "MediaRecorder AAC ")
                    : "AudioRecord ")
                    + sourceName + " " + sampleRate + "Hz "
                    + (channels == 2 ? "stereo" : "mono")
                    + (bluetooth ? " Bluetooth-SCO" : "");
        }
    }
    /** Calibration winner from per-route scores; -1 if every route silent. */
    public static int chooseBestRoute(double[] rmsPerRoute, double[] scorePerRoute) {
        if (rmsPerRoute == null || scorePerRoute == null) return -1;
        int n = Math.min(rmsPerRoute.length, scorePerRoute.length);
        int best = -1; double bestScore = 0;
        for (int i = 0; i < n; i++) {
            if (rmsPerRoute[i] > 60 && scorePerRoute[i] > bestScore) {
                bestScore = scorePerRoute[i]; best = i;
            }
        }
        return best;
    }

    /** Streaming downmix + resample to 16 kHz mono PCM16 with pending byte carry-over,
     *  preserved multi-chunk history, and flush() for clean tail samples. */
    public static final class Resampler {
        private final int inRate, channels;
        private final double step;
        private double nextPos = 0;
        private long framesSeen = 0;
        private int[] history = new int[0];
        private long historyStart = 0;
        private byte[] pending = new byte[0];

        public Resampler(int inRate, int channels) {
            this.inRate = Math.max(8000, Math.min(192000, inRate));
            this.channels = Math.max(1, Math.min(8, channels));
            this.step = this.inRate / (double) SAMPLE_RATE;
        }
        public int inputRate() { return inRate; }
        public int inputChannels() { return channels; }

        public byte[] process(byte[] pcm, int len) {
            if (pcm == null || len <= 0) return new byte[0];
            int safeLen = Math.min(len, pcm.length);
            byte[] combined;
            if (pending.length > 0) {
                combined = new byte[pending.length + safeLen];
                System.arraycopy(pending, 0, combined, 0, pending.length);
                System.arraycopy(pcm, 0, combined, pending.length, safeLen);
            } else {
                combined = pcm;
            }
            int totalBytes = (pending.length > 0) ? combined.length : safeLen;
            int bpf = 2 * channels;
            int frames = totalBytes / bpf;
            int usedBytes = frames * bpf;
            int rem = totalBytes - usedBytes;
            if (rem > 0) {
                pending = new byte[rem];
                System.arraycopy(combined, usedBytes, pending, 0, rem);
            } else {
                pending = new byte[0];
            }
            if (frames == 0) return new byte[0];
            int[] mono = new int[frames];
            for (int i = 0; i < frames; i++) {
                long sum = 0;
                for (int ch = 0; ch < channels; ch++)
                    sum += sampleAt(combined, i * channels + ch);
                mono[i] = (int) Math.round(sum / (double) channels);
            }
            return emit(mono, false);
        }

        /** Flush tail samples remaining in the resampler kernel at stream EOF. */
        public byte[] flush() {
            return emit(new int[0], true);
        }

        private byte[] emit(int[] mono, boolean flushing) {
            long chunkStart = framesSeen;
            framesSeen += mono.length;
            if (framesSeen == 0) return new byte[0];
            if (inRate == SAMPLE_RATE) {
                if (mono.length == 0) return new byte[0];
                byte[] out = new byte[mono.length * 2];
                for (int i = 0; i < mono.length; i++) {
                    int v = Math.max(-32768, Math.min(32767, mono[i]));
                    out[i * 2] = (byte) v; out[i * 2 + 1] = (byte) (v >> 8);
                }
                nextPos = framesSeen;
                history = new int[0]; historyStart = framesSeen;
                return out;
            }
            long lastIndex = framesSeen - 1;
            double radius = Math.max(1.0, step);
            int estOut = Math.max(16, (int) Math.ceil((mono.length + history.length) / step) + 4);
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream(estOut * 2);
            double limit = flushing ? (lastIndex + 0.5) : (lastIndex + 1 - radius);
            while (nextPos <= limit) {
                double acc = 0, wsum = 0;
                long from = (long) Math.ceil(nextPos - radius);
                long to = (long) Math.floor(nextPos + radius);
                for (long idx = from; idx <= to; idx++) {
                    double wgt = 1.0 - Math.abs(idx - nextPos) / radius;
                    if (wgt <= 0) continue;
                    int v;
                    if (idx < 0) v = monoAt(mono, chunkStart, 0);
                    else if (idx > lastIndex) v = monoAt(mono, chunkStart, lastIndex);
                    else v = monoAt(mono, chunkStart, idx);
                    acc += v * wgt;
                    wsum += wgt;
                }
                int v = wsum > 0 ? (int) Math.round(acc / wsum) : 0;
                v = Math.max(-32768, Math.min(32767, v));
                bos.write(v & 0xff); bos.write((v >> 8) & 0xff);
                nextPos += step;
            }
            if (flushing) {
                history = new int[0];
                historyStart = framesSeen;
                pending = new byte[0];
                return bos.toByteArray();
            }
            // Merge old history + current mono so tiny chunks never discard prior frames.
            int keepMax = (int) Math.ceil(radius) + 2;
            int totalAvail = history.length + mono.length;
            int keep = Math.min(totalAvail, keepMax);
            int[] newHist = new int[keep];
            long newStart = framesSeen - keep;
            for (int i = 0; i < keep; i++) {
                newHist[i] = monoAt(mono, chunkStart, newStart + i);
            }
            history = newHist;
            historyStart = newStart;
            return bos.toByteArray();
        }
        private int monoAt(int[] mono, long chunkStart, long idx) {
            if (mono.length > 0 && idx >= chunkStart) {
                int i = (int) (idx - chunkStart);
                return i < mono.length ? mono[i] : mono[mono.length - 1];
            }
            long h = idx - historyStart;
            if (h >= 0 && h < history.length) return history[(int) h];
            if (history.length > 0) return h < 0 ? history[0] : history[history.length - 1];
            return mono.length > 0 ? mono[0] : 0;
        }
        private int sampleAt(byte[] pcm, int sampleIndex) {
            int i = sampleIndex * 2;
            if (i + 1 >= pcm.length) return 0;
            return (pcm[i] & 0xFF) | (pcm[i + 1] << 8);
        }
    }

    /** PCM16 LE bytes -> float samples in -1..1 (Whisper input). */
    public static float[] pcm16ToFloat(byte[] pcm) {
        int n = pcm == null ? 0 : pcm.length / 2;
        float[] f = new float[n];
        for (int i = 0; i < n; i++) {
            int v = (pcm[i * 2] & 0xFF) | (pcm[i * 2 + 1] << 8);
            float x = v / 32768.0f;
            f[i] = Math.max(-1.0f, Math.min(1.0f, x));
        }
        return f;
    }
    /** Peak absolute level of float samples, 0..1. */
    public static double peakFloat(float[] f) {
        double peak = 0;
        if (f != null) for (float x : f) peak = Math.max(peak, Math.abs(x));
        return peak;
    }

    // ---------- ASR input preparation ----------
    public static final class WavInfo {
        public int sampleRate = SAMPLE_RATE, channels = 1, bits = 16;
        public int audioFormat = 1; // 1 = PCM integer, 3 = IEEE float
        public long dataOffset = 44, dataLength = 0;
        public boolean valid = false;
    }
    public static WavInfo parseWav(File wav) {
        WavInfo w = new WavInfo();
        if (wav == null || !wav.exists()) return w;
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            byte[] head = new byte[12];
            if (raf.read(head) < 12) return w;
            if (!"RIFF".equals(new String(head, 0, 4, "US-ASCII"))
                    || !"WAVE".equals(new String(head, 8, 4, "US-ASCII"))) return w;
            boolean fmtSeen = false, dataSeen = false;
            long pos = 12;
            long fileLen = raf.length();
            while (pos + 8 <= fileLen) {
                raf.seek(pos);
                byte[] ch = new byte[8];
                if (raf.read(ch) < 8) break;
                String id = new String(ch, 0, 4, "US-ASCII");
                long size = (ch[4] & 0xffL) | ((ch[5] & 0xffL) << 8)
                        | ((ch[6] & 0xffL) << 16) | ((ch[7] & 0xffL) << 24);
                if ("fmt ".equals(id) && size >= 16) {
                    byte[] f = new byte[16];
                    raf.readFully(f);
                    w.audioFormat = (f[0] & 0xff) | ((f[1] & 0xff) << 8);
                    w.channels = (f[2] & 0xff) | ((f[3] & 0xff) << 8);
                    w.sampleRate = (f[4] & 0xff) | ((f[5] & 0xff) << 8)
                            | ((f[6] & 0xff) << 16) | ((f[7] & 0xff) << 24);
                    w.bits = (f[14] & 0xff) | ((f[15] & 0xff) << 8);
                    // Handle WAVE_FORMAT_EXTENSIBLE (0xFFFE) subformat code.
                    if (w.audioFormat == 0xFFFE && size >= 40) {
                        raf.seek(pos + 8 + 24);
                        byte[] sub = new byte[2];
                        raf.readFully(sub);
                        w.audioFormat = (sub[0] & 0xff) | ((sub[1] & 0xff) << 8);
                    }
                    fmtSeen = true;
                } else if ("data".equals(id)) {
                    w.dataOffset = pos + 8;
                    w.dataLength = Math.max(0, Math.min(size, fileLen - w.dataOffset));
                    dataSeen = true;
                }
                if (fmtSeen && dataSeen) break;
                long next = pos + 8 + size + (size & 1L);
                if (next <= pos) break;
                pos = next;
            }
            boolean fmtOk = (w.audioFormat == 1 && (w.bits == 8 || w.bits == 16 || w.bits == 24 || w.bits == 32))
                    || (w.audioFormat == 3 && w.bits == 32);
            w.valid = fmtSeen && dataSeen && fmtOk
                    && w.sampleRate >= 8000 && w.sampleRate <= 192000
                    && w.channels >= 1 && w.channels <= 8 && w.dataLength > 0;
        } catch (Exception ignored) {}
        return w;
    }

    /** Any supported WAV (8/16/24/32-bit PCM or 32-bit float, 1–8 ch) -> 16 kHz mono PCM16 LE. */
    public static byte[] readPcm16kMono(File wav) throws IOException {
        WavInfo w = parseWav(wav);
        if (!w.valid) {
            if (isWavHeader(wav)) throw new IOException("Unsupported or corrupt WAV format");
            return readPcm(wav); // raw headerless PCM from byte 0
        }
        if (w.bits == 16 && w.audioFormat == 1
                && w.sampleRate == SAMPLE_RATE && w.channels == 1) {
            if (w.dataLength > Integer.MAX_VALUE - 8) throw new IOException("WAV too large");
            byte[] data = new byte[(int) w.dataLength];
            try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
                raf.seek(w.dataOffset);
                raf.readFully(data);
            }
            return data;
        }
        int ch = w.channels;
        int bytesPerSample = Math.max(1, w.bits / 8);
        int bytesPerFrame = bytesPerSample * ch;
        Resampler rs = new Resampler(w.sampleRate, ch);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] rawBuf = new byte[bytesPerFrame * 2048];
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(w.dataOffset);
            long rem = w.dataLength;
            int carryLen = 0;
            while (rem > 0) {
                int r = raf.read(rawBuf, carryLen, (int) Math.min(rawBuf.length - carryLen, rem));
                if (r <= 0) break;
                rem -= r;
                int avail = carryLen + r;
                int frames = avail / bytesPerFrame;
                int used = frames * bytesPerFrame;
                if (frames > 0) {
                    byte[] pcm16 = new byte[frames * ch * 2];
                    int totalSamples = frames * ch;
                    for (int i = 0; i < totalSamples; i++) {
                        int off = i * bytesPerSample;
                        int v;
                        if (w.audioFormat == 3 && w.bits == 32) {
                            int bits32 = (rawBuf[off] & 0xff) | ((rawBuf[off + 1] & 0xff) << 8)
                                    | ((rawBuf[off + 2] & 0xff) << 16) | (rawBuf[off + 3] << 24);
                            float x = Float.intBitsToFloat(bits32);
                            if (Float.isNaN(x) || Float.isInfinite(x)) x = 0;
                            v = (int) Math.round(Math.max(-1.0, Math.min(1.0, x)) * 32767);
                        } else if (w.audioFormat == 1 && w.bits == 16) {
                            v = (rawBuf[off] & 0xff) | (rawBuf[off + 1] << 8);
                        } else if (w.audioFormat == 1 && w.bits == 8) {
                            v = ((rawBuf[off] & 0xff) - 128) << 8;
                        } else if (w.audioFormat == 1 && w.bits == 24) {
                            int x = (rawBuf[off] & 0xff) | ((rawBuf[off + 1] & 0xff) << 8)
                                    | (rawBuf[off + 2] << 16);
                            v = x >> 8;
                        } else if (w.audioFormat == 1 && w.bits == 32) {
                            int x = (rawBuf[off] & 0xff) | ((rawBuf[off + 1] & 0xff) << 8)
                                    | ((rawBuf[off + 2] & 0xff) << 16) | (rawBuf[off + 3] << 24);
                            v = x >> 16;
                        } else {
                            throw new IOException("Unsupported WAV bits " + w.bits
                                    + " format " + w.audioFormat);
                        }
                        v = Math.max(-32768, Math.min(32767, v));
                        pcm16[i * 2] = (byte) v;
                        pcm16[i * 2 + 1] = (byte) (v >> 8);
                    }
                    byte[] chunk = rs.process(pcm16, pcm16.length);
                    if (chunk.length > 0) out.write(chunk);
                }
                carryLen = avail - used;
                if (carryLen > 0) System.arraycopy(rawBuf, used, rawBuf, 0, carryLen);
            }
        }
        byte[] tail = rs.flush();
        if (tail.length > 0) out.write(tail);
        return out.toByteArray();
    }

    /** v20 personal-agent ear variant: high-pass + soft compression + peak to -1 dBFS. */
    public static byte[] prepareForAsrStrong(byte[] pcm) {
        byte[] base = prepareForAsr(pcm);
        int frames = base.length / 2;
        if (frames == 0) return base;
        byte[] out = new byte[base.length];
        double prevIn = 0, prevOut = 0, alpha = 0.955;
        int peak = 0;
        int[] tmp = new int[frames];
        for (int i = 0; i < frames; i++) {
            double x = sample(base, i);
            double y = alpha * (prevOut + x - prevIn);
            prevIn = x; prevOut = y;
            double a = Math.abs(y);
            double c = a <= 4000 ? y * 1.6
                    : Math.signum(y) * (6400 + (a - 4000) * 0.55);
            tmp[i] = (int) Math.round(c);
            peak = Math.max(peak, Math.abs(tmp[i]));
        }
        double target = 32767 * 0.89;
        double gain = peak > 0 ? Math.min(target / peak, 8.0) : 1.0;
        for (int i = 0; i < frames; i++) {
            int v = (int) Math.round(tmp[i] * gain);
            v = Math.max(-32768, Math.min(32767, v));
            out[i * 2] = (byte) v;
            out[i * 2 + 1] = (byte) (v >> 8);
        }
        return out;
    }

    /** Trim edge silence (250ms pad kept), DC-remove, peak-normalize to -3 dBFS
     *  (gated on silent takes so room noise is never blown up +32 dB),
     *  fade edges 5ms, add 200ms silence both ends for endpointing. */
    public static byte[] prepareForAsr(byte[] pcm) {
        if (pcm == null || pcm.length < 2) return new byte[0];
        int frames = pcm.length / 2;
        double mean = 0;
        for (int i = 0; i < frames; i++) mean += sample(pcm, i);
        mean /= frames;
        Stats st = analyse(pcm);
        int threshold = Math.max(120, (int) (st.peak * 0.02));
        int first = 0, last = frames - 1;
        while (first < frames && Math.abs(sample(pcm, first) - mean) < threshold) first++;
        while (last > first && Math.abs(sample(pcm, last) - mean) < threshold) last--;
        if (first >= last) { first = 0; last = frames - 1; }
        int pad = SAMPLE_RATE / 8; // 125ms
        first = Math.max(0, first - pad);
        last = Math.min(frames - 1, last + pad);
        int count = last - first + 1;
        double peak = 0;
        for (int i = first; i <= last; i++)
            peak = Math.max(peak, Math.abs(sample(pcm, i) - mean));
        double target = 32767 * 0.708; // -3 dBFS
        // Avoid blowing up pure silence/noise (+32 dB) which causes Whisper hallucinations.
        double maxGain = (st.silent || st.voiceRatio < 0.02) ? 2.0 : 12.0;
        double gain = peak > 0 ? Math.min(target / peak, maxGain) : 1.0;
        int silence = SAMPLE_RATE / 10; // 100ms endpointing pad
        int fade = Math.min(count / 4, SAMPLE_RATE / 200); // 5ms fade-in/out
        byte[] out = new byte[(count + silence * 2) * 2];
        for (int i = 0; i < count; i++) {
            double env = 1.0;
            if (fade > 0) {
                if (i < fade) env = (double) i / fade;
                else if (i >= count - fade) env = (double) (count - 1 - i) / fade;
            }
            int v = (int) Math.round((sample(pcm, first + i) - mean) * gain * env);
            v = Math.max(-32768, Math.min(32767, v));
            int o = (silence + i) * 2;
            out[o] = (byte) v; out[o + 1] = (byte) (v >> 8);
        }
        return out;
    }
}
