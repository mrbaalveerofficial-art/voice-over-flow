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

    /** Returns PCM bytes of a WAV written by writeWav (44-byte header).
     *  Single allocation: header is skipped, PCM read straight into place. */
    public static byte[] readPcm(File wav) throws IOException {
        long dataLen = Math.max(0, wav.length() - 44);
        if (dataLen == 0) return new byte[0];
        byte[] pcm = new byte[(int) dataLen];
        try (FileInputStream fis = new FileInputStream(wav)) {
            long skipped = 0;
            while (skipped < 44) {
                long n = fis.skip(44 - skipped);
                if (n <= 0) break;
                skipped += n;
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

    /** Stream a raw PCM temp file into a WAV without loading it into RAM. */
    public static void writeWavFromPcmFile(File out, File rawPcm) throws IOException {
        long dataLen = rawPcm == null ? 0 : rawPcm.length();
        try (FileOutputStream fos = new FileOutputStream(out)) {
            writeHeader(fos, (int) dataLen);
            if (rawPcm != null && rawPcm.exists()) {
                try (FileInputStream fis = new FileInputStream(rawPcm)) {
                    byte[] buf = new byte[8192];
                    int r;
                    while ((r = fis.read(buf)) > 0) fos.write(buf, 0, r);
                }
            }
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
        if (gain <= 1.01) return pcm;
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
     * silence, lift loudness, join with natural ~260 ms gaps. Never speeds up.
     */
    public static void mergeFinal(List<File> takes, File out) throws IOException {
        // Streaming merge: two chunked passes per take (trim/peak scan, then
        // copy with gain). Whole takes / whole merge never sit in RAM, so a
        // long voice-over uses a fixed ~16 KB working set on the phone.
        int gapFrames = SAMPLE_RATE * 260 / 1000;
        File tmp = new File(out.getParentFile(), out.getName() + ".tmp");
        long total = 0;
        boolean first = true;
        byte[] silence = new byte[8192];
        try (FileOutputStream fos = new FileOutputStream(tmp)) {
            for (File t : takes) {
                if (t == null || !t.exists()) continue;
                long frames = Math.max(0, (t.length() - 44) / 2);
                if (frames == 0) continue;
                long[] bounds = trimBounds(t, frames);
                long from = bounds[0], to = bounds[1];
                if (to < from) continue;
                int peak = peakInRange(t, from, to);
                double gain = 1.0;
                if (peak > 0) {
                    double target = 32767 * 0.89;
                    gain = Math.min(target / peak, 4.0);
                    if (gain <= 1.01) gain = 1.0;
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
                total += copyRangeWithGain(t, from, to, gain, fos);
                first = false;
            }
        }
        try (FileOutputStream fos = new FileOutputStream(out);
             FileInputStream fis = new FileInputStream(tmp)) {
            writeHeader(fos, (int) total);
            byte[] buf = new byte[8192];
            int r;
            while ((r = fis.read(buf)) > 0) fos.write(buf, 0, r);
        } finally {
            tmp.delete();
        }
    }

    /** First/last non-silent frame (60 ms pad kept), chunked scan. */
    private static long[] trimBounds(File wav, long frames) throws IOException {
        int threshold = 350;
        long first = -1, last = -1, idx = 0;
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(44);
            byte[] buf = new byte[8192];
            int r;
            while ((r = raf.read(buf)) > 0) {
                for (int i = 0; i + 1 < r; i += 2) {
                    int v = (buf[i] & 0xFF) | (buf[i + 1] << 8);
                    if (Math.abs(v) >= threshold) {
                        if (first < 0) first = idx;
                        last = idx;
                    }
                    idx++;
                }
            }
        }
        if (first < 0) return new long[]{0, frames - 1}; // all quiet: keep
        long pad = SAMPLE_RATE * 60L / 1000;
        return new long[]{Math.max(0, first - pad),
                Math.min(frames - 1, last + pad)};
    }

    private static int peakInRange(File wav, long from, long to) throws IOException {
        int peak = 0;
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(44 + from * 2);
            long remaining = (to - from + 1) * 2;
            byte[] buf = new byte[8192];
            while (remaining > 0) {
                int r = raf.read(buf, 0, (int) Math.min(buf.length, remaining));
                if (r <= 0) break;
                for (int i = 0; i + 1 < r; i += 2) {
                    int v = (buf[i] & 0xFF) | (buf[i + 1] << 8);
                    peak = Math.max(peak, Math.abs(v));
                }
                remaining -= r;
            }
        }
        return peak;
    }

    private static long copyRangeWithGain(File wav, long from, long to,
                                          double gain, FileOutputStream fos)
            throws IOException {
        long written = 0;
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(44 + from * 2);
            long remaining = (to - from + 1) * 2;
            byte[] buf = new byte[8192];
            while (remaining > 0) {
                int r = raf.read(buf, 0, (int) Math.min(buf.length, remaining));
                if (r <= 0) break;
                if (gain != 1.0) {
                    for (int i = 0; i + 1 < r; i += 2) {
                        int v = (buf[i] & 0xFF) | (buf[i + 1] << 8);
                        int o = (int) Math.round(v * gain);
                        o = Math.max(-32768, Math.min(32767, o));
                        buf[i] = (byte) o;
                        buf[i + 1] = (byte) (o >> 8);
                    }
                }
                fos.write(buf, 0, r);
                written += r;
                remaining -= r;
            }
        }
        return written;
    }

    public static long durationMs(File wav) {
        if (wav == null || !wav.exists()) return 0;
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
        public int level;        // 0..100 friendly mic level
    }
    public static Stats analyse(byte[] pcm) {
        Stats st = new Stats();
        int frames = pcm == null ? 0 : pcm.length / 2;
        st.seconds = frames / (double) SAMPLE_RATE;
        if (frames == 0) { st.silent = true; st.rmsDb = -120; st.peakDb = -120; return st; }
        double sum = 0; int peak = 0;
        int frame = SAMPLE_RATE / 50; int voiceFrames = 0, totalFrames = 0;
        for (int f = 0; f + frame <= frames; f += frame) {
            double fs = 0;
            for (int i = f; i < f + frame; i++) {
                int v = sample(pcm, i); fs += (double) v * v;
            }
            double frms = Math.sqrt(fs / frame);
            totalFrames++;
            if (frms > 180) voiceFrames++; // about -45 dBFS
        }
        for (int i = 0; i < frames; i++) {
            int v = sample(pcm, i);
            sum += (double) v * v;
            peak = Math.max(peak, Math.abs(v));
        }
        st.rms = Math.sqrt(sum / frames);
        st.peak = peak;
        st.rmsDb = 20 * Math.log10(Math.max(1e-6, st.rms / 32768.0));
        st.peakDb = 20 * Math.log10(Math.max(1e-6, st.peak / 32768.0));
        st.voiceRatio = totalFrames > 0 ? (double) voiceFrames / totalFrames : 0;
        // Silent = peak tiny AND almost no voice frames. A quiet-but-real
        // voice (peak > ~600, some voice frames) is NOT silent.
        st.silent = st.peak < 350 && st.voiceRatio < 0.03;
        st.level = (int) Math.max(0, Math.min(100, st.peak / 160.0));
        return st;
    }
    /** Streaming analyse: fixed 8 KB chunk, same result as analyse(byte[]),
     *  so judging a long take never loads the whole WAV into RAM. */
    public static Stats analyseFile(File wav) {
        Stats st = new Stats();
        try {
            long frames = Math.max(0, (wav.length() - 44) / 2);
            st.seconds = frames / (double) SAMPLE_RATE;
            if (frames == 0) { st.silent = true; st.rmsDb = -120; st.peakDb = -120; return st; }
            int frame = SAMPLE_RATE / 50;
            double sum = 0; int peak = 0;
            double frameSum = 0; int frameCount = 0;
            int voiceFrames = 0, totalFrames = 0;
            try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
                raf.seek(44);
                byte[] buf = new byte[8192];
                int r;
                while ((r = raf.read(buf)) > 0) {
                    for (int i = 0; i + 1 < r; i += 2) {
                        int v = (buf[i] & 0xFF) | (buf[i + 1] << 8);
                        double sq = (double) v * v;
                        sum += sq;
                        peak = Math.max(peak, Math.abs(v));
                        frameSum += sq;
                        if (++frameCount == frame) {
                            if (Math.sqrt(frameSum / frame) > 180) voiceFrames++;
                            totalFrames++;
                            frameSum = 0; frameCount = 0;
                        }
                    }
                }
            }
            st.rms = Math.sqrt(sum / frames);
            st.peak = peak;
            st.rmsDb = 20 * Math.log10(Math.max(1e-6, st.rms / 32768.0));
            st.peakDb = 20 * Math.log10(Math.max(1e-6, st.peak / 32768.0));
            st.voiceRatio = totalFrames > 0 ? (double) voiceFrames / totalFrames : 0;
            st.silent = st.peak < 350 && st.voiceRatio < 0.03;
            st.level = (int) Math.max(0, Math.min(100, st.peak / 160.0));
            return st;
        } catch (Exception e) {
            st.silent = true; st.rmsDb = -120; st.peakDb = -120; return st;
        }
    }

    /** Waveform peaks (0..1) by streaming the WAV in chunks. */
    public static float[] peaks(File wav, int buckets) {
        float[] out = new float[Math.max(1, buckets)];
        try {
            long frames = Math.max(0, (wav.length() - 44) / 2);
            if (frames == 0) return out;
            long bucket = Math.max(1, frames / out.length);
            try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
                raf.seek(44);
                byte[] buf = new byte[8192];
                long idx = 0;
                int r;
                while ((r = raf.read(buf)) > 0) {
                    for (int i = 0; i + 1 < r; i += 2) {
                        int b = (int) Math.min(out.length - 1, idx / bucket);
                        int v = Math.abs((buf[i] & 0xFF) | (buf[i + 1] << 8));
                        float a = v / 32768f;
                        if (a > out[b]) out[b] = a;
                        idx++;
                    }
                }
            }
        } catch (Exception ignored) {}
        return out;
    }
    /** Pick calibration winner: highest voice-frame RMS, peak as tiebreak.
     *  Returns -1 when every source was silent. Pure logic, desktop-tested. */
    public static int chooseBestSource(double[] rmsPerSource, double[] peakPerSource) {
        int best = -1; double bestScore = 0;
        for (int i = 0; i < rmsPerSource.length; i++) {
            double score = rmsPerSource[i] + peakPerSource[i] * 0.05;
            if (rmsPerSource[i] > 60 && score > bestScore) { bestScore = score; best = i; }
        }
        return best;
    }
    /** Next source to auto-try after a silent take (rotation, never same). */
    public static int nextSourceIndex(int current, int count) {
        if (count <= 1) return 0;
        return (current + 1) % count;
    }

    // ---------- mic route descriptor (v15 calibration) ----------
    /** One capture route that calibration can test and recording can use.
     *  kind 0=AudioRecord PCM, 1=MediaRecorder encoded file.
     *  format 0=PCM, 1=AAC/M4A, 2=AMR. Pure data, desktop-tested. */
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
                String[] a = s.split(",");
                if (a.length != 6) return fallback;
                Route r = new Route(Integer.parseInt(a[0]), Integer.parseInt(a[1]),
                        Integer.parseInt(a[2]), Integer.parseInt(a[3]),
                        Integer.parseInt(a[4]), "1".equals(a[5]));
                if (r.sampleRate < 8000 || r.sampleRate > 48000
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
    /** Calibration winner from per-route scores; -1 if every route silent.
     *  Score already includes any preference bonus. Pure, desktop-tested. */
    public static int chooseBestRoute(double[] rmsPerRoute, double[] scorePerRoute) {
        int best = -1; double bestScore = 0;
        for (int i = 0; i < rmsPerRoute.length; i++) {
            if (rmsPerRoute[i] > 60 && scorePerRoute[i] > bestScore) {
                bestScore = scorePerRoute[i]; best = i;
            }
        }
        return best;
    }
    /** Streaming downmix + resample to 16 kHz mono PCM16.
     *  v27 audit fix: the old version duplicated the first frame,
     *  dropped the last frame and used plain nearest-phase linear
     *  interpolation with no anti-alias filtering, so 44.1/48 kHz
     *  takes reached Whisper slightly time-shifted and aliased.
     *  This version tracks the absolute input-frame position of the
     *  next output sample across chunks (no click/drift at chunk
     *  boundaries), downmixes ALL channels by averaging, and when
     *  downsampling applies a triangular anti-alias kernel whose
     *  width is the rate ratio (proper interpolation, not sample
     *  dropping). Upsampling uses linear interpolation.
     *  Output count for N input frames is round(N * 16000 / inRate)
     *  within one sample: 2 s at 48 kHz stereo -> ~32000 samples. */
    public static final class Resampler {
        private final int inRate, channels;
        private final double step;          // input frames per output
        private double nextPos = 0;         // absolute input frame of next output
        private long framesSeen = 0;        // input frames received so far
        // last few mono samples before the current chunk (kernel reach)
        private int[] history = new int[0];
        private long historyStart = 0;      // absolute index of history[0]

        public Resampler(int inRate, int channels) {
            this.inRate = Math.max(8000, Math.min(192000, inRate));
            this.channels = Math.max(1, Math.min(8, channels));
            this.step = this.inRate / (double) SAMPLE_RATE;
        }
        public int inputRate() { return inRate; }
        public int inputChannels() { return channels; }

        public byte[] process(byte[] pcm, int len) {
            int frames = len / (2 * channels);
            if (frames == 0) return new byte[0];
            // downmix every channel by averaging (no clipping: sum in long)
            int[] mono = new int[frames];
            for (int i = 0; i < frames; i++) {
                long sum = 0;
                for (int ch = 0; ch < channels; ch++)
                    sum += sampleAt(pcm, i * channels + ch);
                mono[i] = (int) Math.round(sum / (double) channels);
            }
            long chunkStart = framesSeen;
            framesSeen += frames;
            if (inRate == SAMPLE_RATE) {
                // identity rate: downmix only, no smoothing of the voice
                byte[] out = new byte[frames * 2];
                for (int i = 0; i < frames; i++) {
                    int v = Math.max(-32768, Math.min(32767, mono[i]));
                    out[i * 2] = (byte) v; out[i * 2 + 1] = (byte) (v >> 8);
                }
                nextPos = framesSeen;
                history = new int[0]; historyStart = framesSeen;
                return out;
            }
            long lastIndex = framesSeen - 1;
            double radius = Math.max(1.0, step);
            java.io.ByteArrayOutputStream bos =
                    new java.io.ByteArrayOutputStream();
            // Emit every output whose kernel is fully inside the audio
            // received so far; the tail (<1 output) waits for the next
            // chunk, so streaming and one-shot results agree.
            while (nextPos + radius <= lastIndex + 1) {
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
            // keep the tail the next chunk's kernel can still reach
            int keep = (int) Math.min(frames, Math.ceil(radius) + 2);
            history = new int[keep];
            System.arraycopy(mono, frames - keep, history, 0, keep);
            historyStart = framesSeen - keep;
            return bos.toByteArray();
        }
        private int monoAt(int[] mono, long chunkStart, long idx) {
            if (idx >= chunkStart) {
                int i = (int) (idx - chunkStart);
                return i < mono.length ? mono[i] : mono[mono.length - 1];
            }
            long h = idx - historyStart;
            if (h >= 0 && h < history.length) return history[(int) h];
            return history.length > 0 ? history[0] : mono[0];
        }
        private int sampleAt(byte[] pcm, int sampleIndex) {
            int i = sampleIndex * 2;
            if (i + 1 >= pcm.length) return 0;
            return (pcm[i] & 0xFF) | (pcm[i + 1] << 8);
        }
    }

    /** PCM16 LE bytes -> float samples in -1..1 (Whisper input).
     *  Scale is /32768 and every value is clamped, so peak <= 1.0. */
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

    // ---------- ASR input preparation (v18 internal-ear fix) ----------
    /** Parsed WAV header: real rate/channels/bits/data offset, any chunk layout. */
    public static final class WavInfo {
        public int sampleRate = SAMPLE_RATE, channels = 1, bits = 16;
        public int audioFormat = 1; // 1 = PCM integer, 3 = IEEE float
        public long dataOffset = 44, dataLength = 0;
        public boolean valid = false;
    }
    public static WavInfo parseWav(File wav) {
        WavInfo w = new WavInfo();
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            byte[] head = new byte[12];
            if (raf.read(head) < 12) return w;
            if (!"RIFF".equals(new String(head, 0, 4, "US-ASCII"))
                    || !"WAVE".equals(new String(head, 8, 4, "US-ASCII"))) return w;
            long pos = 12;
            while (pos + 8 <= raf.length()) {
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
                } else if ("data".equals(id)) {
                    w.dataOffset = pos + 8;
                    w.dataLength = Math.min(size, raf.length() - w.dataOffset);
                    w.valid = w.sampleRate > 0 && w.channels > 0 && w.dataLength > 0;
                    return w;
                }
                pos += 8 + size + (size % 2);
            }
        } catch (Exception ignored) {}
        return w;
    }
    /** Any WAV (44.1/48k, stereo, extra chunks) -> raw 16kHz mono PCM16 LE,
     *  NO header. This is exactly what Vosk acceptWaveForm must receive. */
    public static byte[] readPcm16kMono(File wav) throws IOException {
        WavInfo w = parseWav(wav);
        if (!w.valid) { // raw PCM fallback (our own temp files)
            byte[] raw = readPcm(wav);
            return raw;
        }
        int bytesPerFrame = Math.max(1, w.channels) * Math.max(1, w.bits / 8);
        byte[] data = new byte[(int) Math.min(w.dataLength, Integer.MAX_VALUE - 8)];
        try (RandomAccessFile raf = new RandomAccessFile(wav, "r")) {
            raf.seek(w.dataOffset);
            raf.readFully(data);
        }
        if (w.bits == 16 && w.audioFormat == 1
                && w.sampleRate == SAMPLE_RATE && w.channels == 1)
            return data;
        // Convert any WAV sample format to 16-bit frames first:
        // 8/16/24/32-bit integer PCM and 32-bit IEEE float, any
        // channel count (downmix happens in Resampler). The old code
        // threw on 24/32-bit and mis-framed >2 channels.
        int ch = Math.max(1, w.channels);
        int bytesPerSample = Math.max(1, w.bits / 8);
        int frames = data.length / (bytesPerSample * ch);
        byte[] pcm16 = new byte[frames * ch * 2];
        for (int i = 0; i < frames * ch; i++) {
            int off = i * bytesPerSample;
            int v;
            if (w.audioFormat == 3 && w.bits == 32) {
                int bits32 = (data[off] & 0xff) | ((data[off + 1] & 0xff) << 8)
                        | ((data[off + 2] & 0xff) << 16) | (data[off + 3] << 24);
                float x = Float.intBitsToFloat(bits32);
                if (Float.isNaN(x) || Float.isInfinite(x)) x = 0;
                v = (int) Math.round(Math.max(-1.0, Math.min(1.0, x)) * 32767);
            } else if (w.bits == 16) {
                v = (data[off] & 0xff) | (data[off + 1] << 8);
            } else if (w.bits == 8) {
                v = ((data[off] & 0xff) - 128) << 8;
            } else if (w.bits == 24) {
                int x = (data[off] & 0xff) | ((data[off + 1] & 0xff) << 8)
                        | (data[off + 2] << 16);
                v = x >> 8;
            } else if (w.bits == 32) {
                int x = (data[off] & 0xff) | ((data[off + 1] & 0xff) << 8)
                        | ((data[off + 2] & 0xff) << 16) | (data[off + 3] << 24);
                v = x >> 16;
            } else {
                throw new IOException("unsupported WAV bits " + w.bits
                        + " format " + w.audioFormat);
            }
            v = Math.max(-32768, Math.min(32767, v));
            pcm16[i * 2] = (byte) v;
            pcm16[i * 2 + 1] = (byte) (v >> 8);
        }
        return new Resampler(w.sampleRate, ch).process(pcm16, pcm16.length);
    }
    /** v20 personal-agent ear variant: high-pass (rumble/fan cut) +
     *  soft compression + peak to -1 dBFS. Different colouring from
     *  prepareForAsr so a second ASR pass hears what the first missed.
     *  Judging only — the saved take stays raw. */
    public static byte[] prepareForAsrStrong(byte[] pcm) {
        byte[] base = prepareForAsr(pcm);
        int frames = base.length / 2;
        if (frames == 0) return base;
        byte[] out = new byte[base.length];
        double prevIn = 0, prevOut = 0;
        // one-pole high-pass ~120 Hz at 16 kHz
        double alpha = 0.955;
        int peak = 0;
        int[] tmp = new int[frames];
        for (int i = 0; i < frames; i++) {
            double x = sample(base, i);
            double y = alpha * (prevOut + x - prevIn);
            prevIn = x; prevOut = y;
            // soft-knee compression: lift quiet consonants
            double a = Math.abs(y);
            double c = a <= 4000 ? y * 1.6
                    : Math.signum(y) * (6400 + (a - 4000) * 0.55);
            tmp[i] = (int) Math.round(c);
            peak = Math.max(peak, Math.abs(tmp[i]));
        }
        double target = 32767 * 0.89; // -1 dBFS
        double gain = peak > 0 ? Math.min(target / peak, 8.0) : 1.0;
        for (int i = 0; i < frames; i++) {
            int v = (int) Math.round(tmp[i] * gain);
            v = Math.max(-32768, Math.min(32767, v));
            out[i * 2] = (byte) v;
            out[i * 2 + 1] = (byte) (v >> 8);
        }
        return out;
    }
    /** Trim edge silence (250ms pad kept), peak-normalize to -3 dBFS so a
     *  quiet voice actually reaches the ASR, add 200ms silence both ends
     *  for endpointing. Input/output raw 16k mono PCM16 LE. */
    public static byte[] prepareForAsr(byte[] pcm) {
        if (pcm == null || pcm.length < 2) return new byte[0];
        int frames = pcm.length / 2;
        Stats st = analyse(pcm);
        int threshold = Math.max(120, (int) (st.peak * 0.02));
        int first = 0, last = frames - 1;
        while (first < frames && Math.abs(sample(pcm, first)) < threshold) first++;
        while (last > first && Math.abs(sample(pcm, last)) < threshold) last--;
        if (first >= frames) { first = 0; last = frames - 1; }
        int pad = SAMPLE_RATE / 4; // 250ms
        first = Math.max(0, first - pad);
        last = Math.min(frames - 1, last + pad);
        int count = last - first + 1;
        int peak = 0;
        for (int i = first; i <= last; i++)
            peak = Math.max(peak, Math.abs(sample(pcm, i)));
        double target = 32767 * 0.708; // -3 dBFS
        double gain = peak > 0 ? Math.min(target / peak, 40.0) : 1.0;
        int silence = SAMPLE_RATE / 5; // 200ms
        byte[] out = new byte[(count + silence * 2) * 2];
        for (int i = 0; i < count; i++) {
            int v = (int) Math.round(sample(pcm, first + i) * gain);
            v = Math.max(-32768, Math.min(32767, v));
            int o = (silence + i) * 2;
            out[o] = (byte) v; out[o + 1] = (byte) (v >> 8);
        }
        return out;
    }
}
