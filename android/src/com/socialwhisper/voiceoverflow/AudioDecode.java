package com.socialwhisper.voiceoverflow;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;

/**
 * Decodes a MediaRecorder take (AAC/M4A or AMR) to raw 16 kHz mono PCM16,
 * so judging, enhance and merge keep using the existing WAV pipeline even
 * when only the MediaRecorder route hears the voice on a phone.
 */
public final class AudioDecode {
    private AudioDecode() {}

    /** Float PCM (little-endian, -1..1) -> PCM16 LE, clamped. */
    static byte[] floatPcmTo16(byte[] in) {
        int n = in.length / 4;
        byte[] out = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            int off = i * 4;
            int bits = (in[off] & 0xff) | ((in[off + 1] & 0xff) << 8)
                    | ((in[off + 2] & 0xff) << 16) | (in[off + 3] << 24);
            float x = Float.intBitsToFloat(bits);
            if (Float.isNaN(x) || Float.isInfinite(x)) x = 0;
            int v = (int) Math.round(Math.max(-1.0, Math.min(1.0, x)) * 32767);
            out[i * 2] = (byte) v;
            out[i * 2 + 1] = (byte) (v >> 8);
        }
        return out;
    }

    /** Returns true when at least some PCM was written. */
    public static boolean decodeToPcm16kMono(File in, File outPcm) {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec codec = null;
        long written = 0;
        try {
            ex.setDataSource(in.getAbsolutePath());
            int track = -1;
            MediaFormat format = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) {
                    track = i; format = f; break;
                }
            }
            if (track < 0 || format == null) return false;
            ex.selectTrack(track);
            String mime = format.getString(MediaFormat.KEY_MIME);
            codec = MediaCodec.createDecoderByType(mime);
            codec.configure(format, null, null, 0);
            codec.start();
            int sampleRate = format.containsKey(MediaFormat.KEY_SAMPLE_RATE)
                    ? format.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
            int channels = format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                    ? format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 1;
            AudioUtil.Resampler resampler =
                    new AudioUtil.Resampler(sampleRate, channels);
            // v27 audit: some decoders output float PCM; feeding those
            // bytes to the 16-bit resampler would be garbage audio.
            final int[] pcmEncoding = {android.media.AudioFormat.ENCODING_PCM_16BIT};
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean inputDone = false, outputDone = false;
            long deadline = System.currentTimeMillis() + 120000;
            try (FileOutputStream fos = new FileOutputStream(outPcm)) {
                while (!outputDone && System.currentTimeMillis() < deadline) {
                    if (!inputDone) {
                        int inIdx = codec.dequeueInputBuffer(10000);
                        if (inIdx >= 0) {
                            ByteBuffer inBuf = codec.getInputBuffer(inIdx);
                            int size = inBuf == null ? -1
                                    : ex.readSampleData(inBuf, 0);
                            if (size < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                                inputDone = true;
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size,
                                        ex.getSampleTime(), 0);
                                ex.advance();
                            }
                        }
                    }
                    int outIdx = codec.dequeueOutputBuffer(info, 10000);
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        MediaFormat of = codec.getOutputFormat();
                        if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE))
                            sampleRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                        if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT))
                            channels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                        if (of.containsKey(MediaFormat.KEY_PCM_ENCODING))
                            pcmEncoding[0] = of.getInteger(MediaFormat.KEY_PCM_ENCODING);
                        resampler = new AudioUtil.Resampler(sampleRate, channels);
                    } else if (outIdx >= 0) {
                        ByteBuffer outBuf = codec.getOutputBuffer(outIdx);
                        if (outBuf != null && info.size > 0) {
                            byte[] chunk = new byte[info.size];
                            outBuf.position(info.offset);
                            outBuf.limit(info.offset + info.size);
                            outBuf.get(chunk);
                            if (pcmEncoding[0]
                                    == android.media.AudioFormat.ENCODING_PCM_FLOAT) {
                                chunk = floatPcmTo16(chunk);
                            } else if (pcmEncoding[0]
                                    == android.media.AudioFormat.ENCODING_PCM_8BIT) {
                                byte[] c16 = new byte[chunk.length * 2];
                                for (int i = 0; i < chunk.length; i++) {
                                    int v = ((chunk[i] & 0xff) - 128) << 8;
                                    c16[i * 2] = (byte) v;
                                    c16[i * 2 + 1] = (byte) (v >> 8);
                                }
                                chunk = c16;
                            }
                            byte[] pcm = resampler.process(chunk, chunk.length);
                            fos.write(pcm);
                            written += pcm.length;
                        }
                        codec.releaseOutputBuffer(outIdx, false);
                        if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0)
                            outputDone = true;
                    }
                }
            }
            return written > 0;
        } catch (Exception e) {
            return written > 0;
        } finally {
            if (codec != null) {
                try { codec.stop(); } catch (Exception ignored) {}
                try { codec.release(); } catch (Exception ignored) {}
            }
            try { ex.release(); } catch (Exception ignored) {}
        }
    }
}
