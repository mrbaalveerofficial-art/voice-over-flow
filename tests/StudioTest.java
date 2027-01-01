package com.socialwhisper.voiceoverflow;

import java.io.*;
import java.nio.file.Files;
import java.util.*;

public class StudioTest {
    static int checks;
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }
    static byte[] signal(int samples, int amplitude, int hz) {
        byte[] pcm = new byte[samples * 2];
        for (int i = 0; i < samples; i++) {
            short v = (short)(Math.sin(2 * Math.PI * hz * i / 16000) * amplitude);
            pcm[i * 2] = (byte)v;
            pcm[i * 2 + 1] = (byte)(v >> 8);
        }
        return pcm;
    }
    static byte[] join(byte[]... chunks) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        for (byte[] chunk : chunks) b.write(chunk);
        return b.toByteArray();
    }
    static void expectFailure(RunnableIO r) throws IOException {
        try { r.run(); throw new AssertionError("Expected rejection"); }
        catch (IOException expected) { checks++; }
    }
    interface RunnableIO { void run() throws IOException; }

    public static void main(String[] args) throws Exception {
        check(TextUtil.match("आज हम घर चले गए", "आज हम घर").pass, "three of five");
        check(!TextUtil.match("आज हम घर चले", "घर चले").pass, "half with ending");
        check(!TextUtil.match("आज हम घर चले", "आज हम").pass, "half at start");
        check(!TextUtil.match("ओगी घर गया था कल शाम को", "मुझे खाना खाना है अभी").pass, "wrong line");
        check(TextUtil.match("आज हम घर चले", "आज हम घर चले").percent == 100, "Hindi");
        check(TextUtil.whisperLanguage("आज हम घर चले").equals("hi"), "Hindi routing");
        check(TextUtil.whisperLanguage("گھر گیا").equals("ur"), "Urdu routing");
        check(TextUtil.whisperLanguage("this is the best").equals("en"), "English routing");
        String script = "एक दो तीन चार पाँच छह सात आठ नौ दस ग्यारह बारह तेरह चौदह पंद्रह सोलह सत्रह अठारह उन्नीस बीस इक्कीस बाईस तेईस चौबीस पच्चीस छब्बीस सत्ताईस अट्ठाईस उनतीस तीस";
        check(TextUtil.splitLines(script, 10).size() > TextUtil.splitLines(script, 19).size(), "line length");
        check(!OtpLogic.isValidCode("12345") && OtpLogic.isValidCode("012345"), "OTP length");
        check(!OtpLogic.canCompleteEmailSignup(true, "user@example.test", ""), "OTP required");
        check(UpdateLogic.decidePublished(false, "", "https://example.test/app", 47, 48, 48, true, 0, 0, 1)
                == UpdateLogic.Action.NONE, "unpublished");
        check(TextUtil.match("एटॉमिक एक्स में एटॉमिक्स और एलियन एक्स की स्पीशीज़ एक हो गई थी और ये तुम्हारे होश उड़ा देगा",
                "अचानक एक्स में एक्स एक्स की स्पीशीज एक हो गई थी और ये तुम्हारे होश उड़ा देगा").pass, "creator Hindi example");
        check(!TextUtil.match("one two three four", "one two seven eight").pass, "half plus wrong words");
        check(TextUtil.match("one two three four five", "one two three six seven eight nine").pass, "majority with filler");
        File dir = new File(args[0]);
        File first = new File(dir, "first.wav"), middle = new File(dir, "middle.wav");
        File end = new File(dir, "end.wav"), mix = new File(dir, "mix.wav");
        for (int i=0;i<100;i++)
            check(TextUtil.match(""+i,TextUtil.hindiNumber(i)).pass, "Hindi number "+i);
        check(TextUtil.match("२०२५","दो हजार पच्चीस").pass, "Hindi year");
        check(TextUtil.match("2025","two thousand twenty five").pass, "English year");
        check(TextUtil.match("year 2025 ends","year twenty twenty five ends").percent==100, "grouped year");
        check(TextUtil.match("२०२५","दो शून्य दो पाँच").pass, "spoken digits");
        check(!TextUtil.match("2025","twenty twenty six").pass, "wrong year");
        check(TextUtil.match("42","forty two").pass, "tens");
        check(!TextUtil.match("42","forty three").pass, "wrong number");
        check(TextUtil.match("आज घर","घर आज").pass, "adjacent swap");
        check(TextUtil.match("हम घर जाते हैं","अब हम घर जाते").pass, "offset");
        float[] longLine = new float[45*16000];
        int windows = 0;
        for (int i=0;i<longLine.length;) {
            int next = AudioUtil.asrWindowEnd(longLine,i);
            check(next>i && next-i<=320000, "bounded ASR input");
            i = next;
            windows++;
        }
        check(windows==3, "all 45 seconds covered");
        byte[] quiet = signal(16000, 55, 226);
        byte[] silence = new byte[32000];
        byte[] voice = signal(16000, 8000, 312);
        byte[] replacement = signal(16000, 4000, 180);
        AudioUtil.writeWav(first, quiet);
        AudioUtil.writeWav(middle, voice);
        AudioUtil.writeWav(end, replacement);
        check(!AudioUtil.analyse(quiet).silent && !AudioUtil.analyseFile(first).silent, "quiet capture");
        check(AudioUtil.analyse(silence).silent, "silent capture");
        check(AudioUtil.analyse(AudioUtil.prepareForAsr(quiet)).peak > 1000, "ASR gain");
        check(Arrays.equals(AudioUtil.readPcm16kMono(first), quiet), "raw intact");
        List<File> takes = new ArrayList<>(Arrays.asList(first, middle, end));
        AudioUtil.mergeFinal(takes, mix, new int[]{100, 200});
        check(Arrays.equals(AudioUtil.readPcm(mix), join(quiet,new byte[3200],voice,new byte[6400],replacement)), "order and gaps");
        takes.set(1, end);
        AudioUtil.mergeFinal(takes, mix, new int[]{0,0});
        check(Arrays.equals(AudioUtil.readPcm(mix), join(quiet,replacement,replacement)), "retake in place");
        byte[] before = Files.readAllBytes(mix.toPath());
        try {
            AudioUtil.mergeFinal(takes, mix, new int[]{90,90}, new java.util.concurrent.atomic.AtomicBoolean(true));
            throw new AssertionError("ignored cancellation");
        } catch (java.io.InterruptedIOException expected) {}
        check(Arrays.equals(before, Files.readAllBytes(mix.toPath())), "cancel preserves export");
        expectFailure(() -> AudioUtil.mergeFinal(Arrays.asList(first,null), mix, new int[]{0}));
        expectFailure(() -> AudioUtil.mergeFinal(List.of(), mix, new int[0]));
        expectFailure(() -> AudioUtil.writeWavFromPcmFile(mix, null));
        check(Arrays.equals(before, Files.readAllBytes(mix.toPath())), "previous mix survives failure");
        try (RandomAccessFile f = new RandomAccessFile(middle, "rw")) { f.setLength(512); }
        expectFailure(() -> AudioUtil.mergeFinal(List.of(middle), mix, new int[0]));
        AudioUtil.writeWav(mix, join(voice,voice,silence,silence,replacement,replacement));
        Dsp.Report report = Dsp.enhanceJoined(mix, new Dsp.Options(), null);
        check(report.finalSec >= 4 && report.finalSec < 6, "natural pause length " + report.finalSec);
        check(Double.isFinite(report.lufsAfter) && report.peakDb <= 0, "finite and limited");
        byte[] longPause = join(voice,silence,silence,silence,silence,replacement);
        AudioUtil.writeWav(mix, longPause);
        report = Dsp.enhanceJoined(mix, new Dsp.Options(), null);
        check(report.rebuiltFromRaw && Arrays.equals(report.pcm, longPause), "duration guard");
        expectFailure(() -> Dsp.enhanceJoined(mix, new Dsp.Options(), new Dsp.Progress(){
            public void onProgress(int p,String s) {}
            public boolean cancelled(){ return true; }
        }));
        Dsp.AdaptiveSilenceDetector detector = new Dsp.AdaptiveSilenceDetector(false,0);
        for (int i=1; i<=8; i++) detector.update(i<=4 ? 1100 : 10,40*i,40*i);
        check(detector.speechHeard() && detector.update(10,3000,3000), "immediate short onset");
        for (int hz : new int[]{8000,16000,44100,48000}) {
            AudioUtil.Resampler rs = new AudioUtil.Resampler(hz,1);
            byte[] pcm = signal(hz,3000,240);
            int size = 0;
            for(int i=0; i<pcm.length; i+=799) {
                byte[] b = Arrays.copyOfRange(pcm,i,Math.min(i+799,pcm.length));
                size += rs.process(b,b.length).length;
            }
            check(Math.abs(size + rs.flush().length - 32000) <= 4, "resampling " + hz);
        }
        AudioUtil.mergeFinal(Collections.nCopies(40,end),mix,new int[39]);
        report = Dsp.enhanceJoined(mix, new Dsp.Options(), null);
        check(report.rawTotalSec == 40 && report.finalSec >= 39.8, "40-take duration");
        System.out.println("40-take test: " + report.rawTotalSec + "s -> " + report.finalSec + "s");
        System.out.println("Studio checks passed: " + checks);
    }
}
