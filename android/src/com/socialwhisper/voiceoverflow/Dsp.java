package com.socialwhisper.voiceoverflow;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Final-stage DSP only (takes stay raw until here):
 * analyse noise/silence/loudness/clicks/DC offset, then DC removal,
 * click repair, noise gate/reduction from silent-part profile, presence EQ,
 * compressor, loudness normalize/limiter, natural silence cut.
 * Join styles change gaps/loudness. Never speeds audio up.
 */
public final class Dsp {
    private Dsp(){}
    public static final int SR = AudioUtil.SAMPLE_RATE;

    public static final class Options {
        public boolean autoBest = true;
        public int noise = 2;      // 0 off, 1 light, 2 powerful
        public int silence = 0;    // 0 natural, 1 tight
        public int joinStyle = 0;  // 0 natural 1 tight shorts 2 cinematic 3 podcast
    }
    public static final class Report {
        public double noiseDb, loudnessDb, pauseCutSec;
        public double noiseAfterDb, lufsBefore, lufsAfter, peakDb;
        public int clicks; public double dcOffset;
        public String applied = "";
        public byte[] pcm;
        // v30 duration guardrail proof (Bilal: 40s became 5s)
        public double rawTotalSec, finalSec;
        public boolean rebuiltFromRaw;
        public String durationLines = "";
    }
    public interface Progress { void onProgress(int pct, String stage); boolean cancelled(); }

    static float[] toFloat(byte[] pcm){
        int n=pcm.length/2; float[] f=new float[n];
        for(int i=0;i<n;i++){
            int lo=pcm[i*2]&0xFF, hi=pcm[i*2+1];
            f[i]=((hi<<8)|lo)/32768f;
        }
        return f;
    }
    static byte[] toPcm(float[] f){
        byte[] out=new byte[f.length*2];
        for(int i=0;i<f.length;i++){
            int v=Math.round(Math.max(-1f,Math.min(1f,f[i]))*32767f);
            out[i*2]=(byte)v; out[i*2+1]=(byte)(v>>8);
        }
        return out;
    }

    static int[] gaps(List<Integer> kinds, Options opt) {
        int[] table = gapTable(opt.joinStyle, opt.autoBest ? 0 : opt.silence);
        int[] result = new int[kinds.size()];
        for (int i = 0; i < result.length; i++)
            result[i] = table[Math.max(0, Math.min(2, kinds.get(i)))];
        return result;
    }

    private static void stage(Progress progress, int pct, String message) throws IOException {
        if (progress == null) return;
        if (progress.cancelled()) throw new IOException("Cancelled");
        progress.onProgress(pct, message);
    }

    /** The entire assembled track shares one noise profile, trim and loudness pass. */
    public static Report enhanceJoined(File raw, Options opt, Progress progress) throws IOException {
        stage(progress, 10, "Analysing / जाँच");
        Runtime vm = Runtime.getRuntime();
        long available = vm.maxMemory() - (vm.totalMemory() - vm.freeMemory());
        // Float buffers and spectral overlap arrays coexist. Keep the streamed WAV on small heaps.
        if (raw.length() > available / 16) throw new IOException("Insufficient processing memory");
        float[] input = toFloat(AudioUtil.readPcm16kMono(raw));
        if (input.length == 0) throw new IOException("Empty track");
        Report rep = new Report();
        rep.rawTotalSec = input.length / (double) SR;
        rep.noiseDb = quietFrameDb(input, 0.15);
        rep.loudnessDb = quietFrameDb(input, 0.85);
        int noise = opt.autoBest ? (rep.noiseDb > -42 ? 2 : rep.noiseDb > -52 ? 1 : 0)
                : Math.max(0, Math.min(2, opt.noise));
        int silence = opt.autoBest ? 0 : opt.silence;
        stage(progress, 25, "Reducing noise / शोर कम हो रहा है");
        float[] enhanced = processEnhanceOnly(input, Math.pow(10, rep.noiseDb / 20), noise, rep);
        stage(progress, 65, "Checking pauses / विराम की जाँच");
        double floor = Math.pow(10, quietFrameDb(enhanced, 0.10) / 20);
        float[] all = trimEdges(cutSilence(enhanced, floor, silence).audio, floor);
        if (all.length < input.length * 0.60) {
            all = input;
            rep.rebuiltFromRaw = true;
            rep.clicks = 0;
        }
        stage(progress, 85, "Balancing volume / आवाज़ बराबर हो रही है");
        rep.lufsBefore = integratedLufs(all);
        if (!rep.rebuiltFromRaw) {
            double target = opt.joinStyle == 2 ? -15 : opt.joinStyle == 3 ? -16 : -14;
            all = limiter(loudnessNormalizeLufs(all, target), 0.891f);
        }
        rep.lufsAfter = integratedLufs(all);
        rep.noiseAfterDb = quietFrameDb(all, 0.15);
        rep.peakDb = 20 * Math.log10(Math.max(1e-6, AudioUtil.peakFloat(all)));
        rep.finalSec = all.length / (double)SR;
        rep.pauseCutSec = rep.rawTotalSec - rep.finalSec;
        rep.applied = rep.rebuiltFromRaw ? "Raw · full duration" :
                (opt.autoBest ? "Auto" : "Manual") + " · " + new String[]{"Off","Light","Strong"}[noise]
                + " · " + (silence == 0 ? "Natural" : "Tight");
        rep.pcm = rep.rebuiltFromRaw ? AudioUtil.readPcm16kMono(raw) : toPcm(all);
        stage(progress, 96, "Saving / सेव हो रहा है");
        return rep;
    }

    private static volatile double remoteNoiseMult = 1.0;
    private static volatile int remoteSilenceStopMs = 1900;
    public static void setRemoteAudioConfig(double noiseMult, int silenceStopMs) {
        if (Double.isFinite(noiseMult))
            remoteNoiseMult = Math.max(0.6, Math.min(1.8, noiseMult));
        if (silenceStopMs >= 1000 && silenceStopMs <= 5000)
            remoteSilenceStopMs = silenceStopMs;
    }
    public static double remoteNoiseMult() { return remoteNoiseMult; }
    public static int remoteSilenceStopMs() { return remoteSilenceStopMs; }

    /** Real-time adaptive noise-floor & hysteresis silence detector for live auto-stop.
     *  Handles noisy fan/AC rooms AND soft-spoken quiet mics without fixed RMS thresholds. */
    public static final class AdaptiveSilenceDetector {
        private final boolean quietMode;
        private final long silenceWaitMs;
        private boolean calibrated = false;
        private double noiseFloor = -1;
        private int voicedStreak = 0;
        private int silentStreak = 0;
        private boolean speechHeard = false;
        private long lastVoiceAt = 0;
        private final long warmupEndAt;
        private final double[] initBuf = new double[8];
        private int initCount = 0;

        public AdaptiveSilenceDetector(boolean quietMode, long startAtMs) {
            this.quietMode = quietMode;
            this.silenceWaitMs = quietMode
                    ? Math.min(4500L, remoteSilenceStopMs + 500L)
                    : remoteSilenceStopMs;
            this.lastVoiceAt = startAtMs;
            this.warmupEndAt = startAtMs + 350L;
        }
        public boolean speechHeard() { return speechHeard; }
        public double noiseFloor() { return noiseFloor < 0 ? 0 : noiseFloor; }
        public double enterThreshold() {
            double base = noiseFloor < 0 ? (quietMode ? 110 : 200) : noiseFloor;
            double mult = quietMode ? 1.85 : 2.15;
            double margin = quietMode ? 50.0 : 80.0;
            return Math.max(quietMode ? 95.0 : 160.0, Math.min(4500.0, base * mult + margin));
        }
        public double exitThreshold() {
            return enterThreshold() * 0.78;
        }
        /** Feed one buffer's RMS (0..32768 scale) and current time; returns true when auto-stop should fire. */
        public boolean update(double rms, long nowMs, long elapsedMs) {
            if (!Double.isFinite(rms) || rms < 0) rms = 0;
            if (!calibrated) {
                if (initCount < initBuf.length) initBuf[initCount++] = rms;
                if (nowMs >= warmupEndAt || initCount >= initBuf.length) {
                    double[] cp = Arrays.copyOf(initBuf, initCount);
                    Arrays.sort(cp);
                    // Lower quartile avoids locking onto voice if user started speaking immediately
                    double q = cp[Math.max(0, cp.length / 4)];
                    noiseFloor = Math.min(q, quietMode ? 650.0 : 950.0);
                    calibrated = true;
                    // A short word may have ended before calibration. Replay sustained onset.
                    int run = 0;
                    for (int i = 0; i < initCount - 1; i++) {
                        run = initBuf[i] >= enterThreshold() ? run + 1 : 0;
                        if (run >= 2) { speechHeard = true; lastVoiceAt = nowMs; }
                    }
                } else {
                    noiseFloor = Math.min(rms, quietMode ? 180.0 : 320.0);
                    return false;
                }
            }
            double enter = enterThreshold();
            double exit = exitThreshold();
            boolean isVoiced = speechHeard ? (rms >= exit) : (rms >= enter);
            if (isVoiced) {
                voicedStreak++;
                silentStreak = 0;
                // Require ~2 consecutive voiced frames so a mic bump/click doesn't arm auto-stop
                if (!speechHeard && voicedStreak >= 2) {
                    speechHeard = true;
                }
                if (speechHeard) {
                    lastVoiceAt = nowMs;
                }
            } else {
                voicedStreak = 0;
                silentStreak++;
                // Track downward quickly & gentle upward drift on steady ambient room noise
                double alpha = rms < noiseFloor ? 0.14 : 0.03;
                noiseFloor = noiseFloor * (1.0 - alpha) + rms * alpha;
                if (speechHeard && rms > exit * 0.85 && silentStreak < 3) {
                    // Brief micro-dip inside a word keeps timer alive
                    return false;
                }
            }
            return speechHeard && elapsedMs > 1400L && (nowMs - lastVoiceAt) >= silenceWaitMs;
        }
    }

    static float[] processEnhanceOnly(float[] x, double noiseRms, int noiseMode, Report rep){
        x=removeDc(x);
        if(noiseMode>0){
            x=humNotch(x);
        }
        if(rep!=null) rep.clicks+=countClicks(x);
        x=repairClicks(x);
        if(noiseMode>0){
            // Single clean decision-directed Wiener/spectral pass (avoids robotic double-subtraction)
            x=spectralReduce(x, noiseMode);
            x=gateResidual(x, noiseRms);
        }
        x=bassShelf(x);
        x=presenceEq(x);
        x=exciter(x);
        x=deEsser(x);
        x=compress(x);
        x=limiter(x, 0.891f);
        return x;
    }

    static float[] gateResidual(float[] x,double noiseRms){
        double postNoiseDb=quietFrameDb(x,0.10);
        double postNoise=Math.pow(10, postNoiseDb/20);
        int frame=SR/100; double thresh=Math.max(postNoise*2.4,0.003);
        float[] out=new float[x.length]; double gain=1;
        for(int i=0;i<x.length;i+=frame){
            int end=Math.min(x.length,i+frame); double s2=0;
            for(int j=i;j<end;j++) s2+=x[j]*x[j];
            double rms=Math.sqrt(s2/Math.max(1,end-i));
            double ratio=rms/Math.max(1e-6,thresh);
            double target=ratio>=1.0?1.0:Math.max(0.08, Math.pow(ratio, 2.5));
            for(int j=i;j<end;j++){
                double coeff=target>gain?0.08:0.006; // crisp open, silky release
                gain+=(target-gain)*coeff;
                out[j]=(float)(x[j]*gain);
            }
        }
        return out;
    }
    /** Gentle warm body shelf (~180 Hz) without booming sub-bass plosives. */
    static float[] bassShelf(float[] x){
        float[] out=new float[x.length]; double lp=0;
        for(int i=0;i<x.length;i++){ lp+=0.068*(x[i]-lp); out[i]=(float)(x[i]+0.18*lp); }
        return out;
    }
    /** Subtle upper-mid clarity exciter (high-passed above ~3 kHz so mids stay clean). */
    static float[] exciter(float[] x){
        float[] out=new float[x.length]; double lp=0;
        for(int i=0;i<x.length;i++){
            lp+=0.62*(x[i]-lp); double high=x[i]-lp;
            out[i]=(float)(x[i]+0.08*Math.tanh(high*2.2));
        }
        return out;
    }
    private static int[] gapTable(int style,int silence){
        // sentence, clause, mid (ms)
        int[][] t={{320,280,240},{220,190,160},{450,380,320},{380,320,280}};
        int[] g=t[Math.max(0,Math.min(3,style))].clone();
        if(silence==1) for(int i=0;i<3;i++) g[i]=(int)(g[i]*0.8);
        return g;
    }

    static float[] removeDc(float[] x){
        if(x.length==0) return x;
        double mean=0; for(float v:x) mean+=v; mean/=x.length;
        float[] out=new float[x.length];
        // ~75 Hz high-pass at 16 kHz removes fan/AC/handling rumble
        double prevIn=0, prevOut=0, a=0.971;
        for(int i=0;i<x.length;i++){
            double in=x[i]-mean;
            double y=a*(prevOut+in-prevIn);
            prevIn=in; prevOut=y; out[i]=(float)y;
        }
        return out;
    }
    static int countClicks(float[] x){
        int c=0;
        for(int i=1;i<x.length-1;i++){
            if(Math.abs(x[i]-x[i-1])>0.45 && Math.abs(x[i+1]-x[i])>0.45) c++;
        }
        return c;
    }
    static float[] repairClicks(float[] x){
        if(x.length<5) return x;
        float[] out=x.clone();
        for(int i=2;i<x.length-2;i++){
            float a=x[i-2],b=x[i-1],c=x[i],d=x[i+1],e=x[i+2];
            float t;
            if(a>b){t=a;a=b;b=t;} if(d>e){t=d;d=e;e=t;}
            if(a>d){t=a;a=d;d=t;} if(b>e){t=b;b=e;e=t;}
            if(b>d){t=b;b=d;d=t;} if(a>c){t=a;a=c;c=t;}
            if(c>e){t=c;c=e;e=t;} if(b>c){t=b;b=c;c=t;}
            if(c>d){t=c;c=d;d=t;}
            if(Math.abs(x[i]-c)>0.42) out[i]=c;
        }
        return out;
    }
    /** Spectral-ish gate fallback for short buffers (<64 ms). */
    static float[] noiseReduce(float[] x,double noiseRms,int mode){
        int frame=SR/100;
        double floor = mode==2? 0.04 : 0.16;
        double thresh = Math.max(noiseRms*(mode==2?2.4:1.8), 0.004);
        float[] out=new float[x.length];
        double gain=1;
        for(int i=0;i<x.length;i+=frame){
            int end=Math.min(x.length,i+frame);
            double s=0; for(int j=i;j<end;j++) s+=x[j]*x[j];
            double rms=Math.sqrt(s/Math.max(1,end-i));
            double ratio=rms/Math.max(1e-6,thresh);
            double target=ratio>=1.0?1.0:Math.max(floor, ratio*ratio);
            for(int j=i;j<end;j++){
                double coeff=target>gain?0.08:0.008;
                gain += (target-gain)*coeff;
                out[j]=(float)(x[j]*gain);
            }
        }
        return out;
    }
    /** Presence boost centered in upper speech band (~2.8–4.5 kHz) instead of 507 Hz shelf. */
    static float[] presenceEq(float[] x){
        // Biquad peaking EQ at 3200 Hz, Q=1.1, +2.2 dB (16 kHz sample rate)
        double freq=3200, q=1.1, dbGain=2.2;
        double A=Math.pow(10,dbGain/40.0);
        double w0=2*Math.PI*freq/SR;
        double cos=Math.cos(w0), sin=Math.sin(w0);
        double alpha=sin/(2*q);
        double b0=1+alpha*A, b1=-2*cos, b2=1-alpha*A;
        double a0=1+alpha/A, a1=-2*cos, a2=1-alpha/A;
        float[] out=new float[x.length];
        double x1=0,x2=0,y1=0,y2=0;
        for(int i=0;i<x.length;i++){
            double in=x[i];
            double y=(b0*in+b1*x1+b2*x2-a1*y1-a2*y2)/a0;
            x2=x1;x1=in;y2=y1;y1=y;out[i]=(float)y;
        }
        return out;
    }
    static float[] compress(float[] x){
        float[] out=new float[x.length];
        double env=0, thresh=0.25, ratio=3.0;
        for(int i=0;i<x.length;i++){
            double a=Math.abs(x[i]);
            env += (a-env)*(a>env?0.025:0.0015);
            double g=1;
            if(env>thresh) g=Math.pow(env/thresh, 1.0/ratio-1.0);
            out[i]=(float)(x[i]*g);
        }
        return out;
    }
    static float[] loudnessNormalize(float[] x,double targetDb){
        double s=0; long n=0;
        for(float v:x){ if(Math.abs(v)>0.01){ s+=v*v; n++; } }
        if(n==0) return x;
        double rms=Math.sqrt(s/n);
        double curDb=20*Math.log10(Math.max(1e-6,rms));
        double gainDb=Math.max(-6,Math.min(14,targetDb-curDb));
        double g=Math.pow(10,gainDb/20);
        float[] out=new float[x.length];
        for(int i=0;i<x.length;i++) out[i]=(float)(x[i]*g);
        return out;
    }
    /** O(N) exact full-window lookahead limiter using a monotonic deque (no j+=8 stride). */
    static float[] limiter(float[] x,float ceiling){
        int n=x.length;
        if(n==0) return x;
        float[] y=new float[n];
        int look=Math.max(1, SR/200); // 5 ms lookahead
        int[] dq=new int[n];
        int head=0, tail=0, nextR=0;
        double gain=1.0;
        for(int i=0;i<n;i++){
            int winEnd=Math.min(n-1, i+look-1);
            while(nextR<=winEnd){
                float av=Math.abs(x[nextR]);
                while(tail>head && Math.abs(x[dq[tail-1]])<=av) tail--;
                dq[tail++]=nextR++;
            }
            while(head<tail && dq[head]<i) head++;
            double peak=head<tail?Math.abs(x[dq[head]]):0.0;
            double target=peak>ceiling?ceiling/peak:1.0;
            gain+=(target-gain)*(target<gain?0.55:0.01);
            double v=x[i]*gain;
            if(Math.abs(v)>ceiling) v=Math.signum(v)*ceiling;
            y[i]=(float)v;
        }
        return y;
    }
    static final class SilenceResult{ float[] audio; double cutSec; }
    public static final double VAD_THRESHOLD = 0.4;
    public static final int VAD_MIN_SILENCE_MS = 550;
    public static final int VAD_PAD_MS = 160;
    /** Two-threshold hysteresis VAD + morphological click/dip smoothing.
     *  Tight cuts >=550ms pauses (160ms pad); Natural cuts >=1000ms pauses (260ms pad). */
    static SilenceResult cutSilence(float[] x,double noiseRms,int silenceMode){
        SilenceResult r=new SilenceResult();
        if(x.length==0){ r.audio=x; r.cutSec=0; return r; }
        int frame=SR*32/1000; // 32ms frame
        int frames=Math.max(1,(x.length+frame-1)/frame);
        double[] rms=new double[frames];
        double[] zcrs=new double[frames];
        for(int f=0;f<frames;f++){
            int st=f*frame,en=Math.min(x.length,st+frame); double s2=0; int zc=0;
            for(int j=st;j<en;j++){
                s2+=x[j]*x[j];
                if(j>st && (x[j]>=0)!=(x[j-1]>=0)) zc++;
            }
            rms[f]=Math.sqrt(s2/Math.max(1,en-st));
            zcrs[f]=(double)zc/Math.max(1,en-st-1);
        }
        double[] sorted=rms.clone(); Arrays.sort(sorted);
        double p10=sorted[Math.min(frames-1, frames/10)];
        double voice=sorted[Math.min(frames-1,(int)(frames*0.92))];
        if(voice<0.004){ r.audio=x; r.cutSec=0; return r; } // entirely silent clip
        double noise=Math.min(Math.max(noiseRms, p10), voice*0.30);
        // SNR-aware dual threshold (enter > exit = hysteresis keeps word tails intact)
        double frac = silenceMode==1 ? 0.22 : 0.16;
        double enterThresh=Math.max(Math.max(noise*2.7, 0.004), noise+(voice-noise)*frac);
        enterThresh=Math.min(enterThresh, voice*0.45);
        double exitThresh=enterThresh*0.65;
        boolean[] speech=new boolean[frames];
        boolean inSpeech=false;
        for(int f=0;f<frames;f++){
            double thr=inSpeech?exitThresh:enterThresh;
            boolean hissOnly=(zcrs[f]>0.52 && rms[f]<enterThresh*1.45);
            boolean active=(rms[f]>=thr) && !hissOnly;
            speech[f]=active;
            inSpeech=active;
        }
        // Morphological smoothing: drop 1-frame noise clicks inside silence; bridge 1-2 frame consonant dips
        boolean[] smooth=speech.clone();
        for(int f=1;f<frames-1;f++){
            if(!speech[f-1] && speech[f] && !speech[f+1]) smooth[f]=false;
            if(speech[f-1] && !speech[f] && speech[f+1]) smooth[f]=true;
        }
        for(int f=1;f<frames-2;f++){
            if(smooth[f-1] && !smooth[f] && !smooth[f+1] && smooth[f+2]){
                smooth[f]=true; smooth[f+1]=true;
            }
        }
        int padMs = silenceMode==1 ? VAD_PAD_MS : 260;
        int minSilMs = silenceMode==1 ? VAD_MIN_SILENCE_MS : 1000;
        int padFrames=(int)Math.round(padMs/32.0);
        int minSilFrames=(int)Math.ceil(minSilMs/32.0);
        boolean[] keep=new boolean[frames];
        Arrays.fill(keep,true);
        int f=0;
        while(f<frames){
            if(smooth[f]){f++;continue;}
            int runStart=f;
            while(f<frames&&!smooth[f])f++;
            int runLen=f-runStart;
            if(runLen>=minSilFrames){
                int keepFrom=runStart+padFrames, keepTo=f-padFrames;
                for(int k=keepFrom;k<keepTo;k++) keep[k]=false;
            }
        }
        float[] kept=new float[x.length]; int keptN=0; long cut=0;
        int fade=Math.min(SR*8/1000, frame/2); // 8 ms crossfade/ramp at cut boundaries
        boolean prevKept=true;
        for(int fr=0;fr<frames;fr++){
            int st=fr*frame,en=Math.min(x.length,st+frame);
            int len=en-st;
            if(!keep[fr]){ cut+=len; prevKept=false; continue; }
            System.arraycopy(x,st,kept,keptN,len);
            if(!prevKept){
                int fn=Math.min(fade,len);
                for(int k=0;k<fn;k++) kept[keptN+k]*=(float)k/fn;
            }
            if(fr+1<frames && !keep[fr+1]){
                int fn=Math.min(fade,len);
                for(int k=0;k<fn;k++) kept[keptN+len-1-k]*=(float)k/fn;
            }
            keptN+=len; prevKept=true;
        }
        r.audio=keptN==kept.length?kept:Arrays.copyOf(kept,keptN);
        r.cutSec=cut/(double)SR;
        return r;
    }
    static float[] trimEdges(float[] x,double noiseRms){
        if(x.length==0) return x;
        double peak=0; for(float v:x) peak=Math.max(peak,Math.abs(v));
        double thresh=Math.min(Math.max(noiseRms*2.5,0.006),
                Math.max(0.008, peak*0.06));
        int first=0,last=x.length-1;
        int win=SR/100;
        while(first+win<x.length){
            double s=0; for(int j=first;j<first+win;j++) s+=x[j]*x[j];
            if(Math.sqrt(s/win)>=thresh) break;
            first+=win;
        }
        while(last-win>first){
            double s=0; for(int j=last-win;j<last;j++) s+=x[j]*x[j];
            if(Math.sqrt(s/win)>=thresh) break;
            last-=win;
        }
        if(first>=last) return x;
        int pad=SR*50/1000;
        first=Math.max(0,first-pad); last=Math.min(x.length-1,last+pad);
        float[] out=Arrays.copyOfRange(x,first,last+1);
        int fade=Math.min(out.length/4, SR*5/1000);
        for(int k=0;k<fade;k++){
            float g=(float)k/fade;
            out[k]*=g;
            out[out.length-1-k]*=g;
        }
        return out;
    }


    // ---------- Studio-grade analyse + decision-directed Wiener spectral enhance ----------
    static double quietFrameDb(float[] x){ return quietFrameDb(x, 0.15); }
    static double quietFrameDb(float[] x,double pct){
        int frame=SR/50; List<Double> rms=new ArrayList<>();
        for(int i=0;i+frame<=x.length;i+=frame){
            double s=0; for(int j=0;j<frame;j++) s+=x[i+j]*x[i+j];
            rms.add(Math.sqrt(s/frame));
        }
        if(rms.isEmpty()) return -120;
        double[] a=new double[rms.size()];
        for(int i=0;i<a.length;i++) a[i]=rms.get(i);
        Arrays.sort(a);
        return 20*Math.log10(Math.max(1e-6,a[Math.max(0,(int)(a.length*pct)-1)]));
    }
    /** Biquad notch chain for mains hum 50/100/150/200 Hz. */
    static float[] humNotch(float[] x){
        float[] y=x;
        for(double f:new double[]{50,100,150,200}) y=notch(y,f,18);
        return y;
    }
    static float[] notch(float[] x,double freq,double q){
        double w=2*Math.PI*freq/SR, alpha=Math.sin(w)/(2*q), cos=Math.cos(w);
        double b0=1,b1=-2*cos,b2=1,a0=1+alpha,a1=-2*cos,a2=1-alpha;
        float[] y=new float[x.length];
        double x1=0,x2=0,y1=0,y2=0;
        for(int i=0;i<x.length;i++){
            double in=x[i];
            double out=(b0*in+b1*x1+b2*x2-a1*y1-a2*y2)/a0;
            x2=x1;x1=in;y2=y1;y1=out;y[i]=(float)out;
        }
        return y;
    }
    /** Decision-directed Wiener spectral suppression with voice-safe noise profiling:
     *  never mistakes quiet speech for noise on continuous takes (uses per-bin 15th-percentile
     *  minimum statistics fallback when fewer than 3 true quiet frames exist). */
    static float[] spectralReduce(float[] x,int mode){
        int N=512, hop=256;
        if(x.length<N*2) return noiseReduce(x,0.01,mode);
        double[] win=new double[N];
        for(int i=0;i<N;i++) win[i]=0.5-0.5*Math.cos(2*Math.PI*i/N); // periodic Hann
        int padLen=x.length+2*hop;
        int frames=1+(padLen-N+hop-1)/hop;
        int workLen=(frames-1)*hop+N;
        double[] re=new double[N], im=new double[N];
        float[] frameRms=new float[frames];
        int nonZero=0;
        for(int f=0;f<frames;f++){
            double s=0;
            int base=f*hop-hop;
            for(int i=0;i<N;i++){
                int si=base+i;
                double v=(si>=0 && si<x.length)?x[si]:0.0;
                double wv=v*win[i];
                s+=wv*wv;
            }
            float rms=(float)Math.sqrt(s/N);
            frameRms[f]=rms;
            if(rms>1e-5f) nonZero++;
        }
        if(nonZero==0) return x;
        float[] sorted=new float[nonZero]; int siIdx=0;
        for(float r:frameRms) if(r>1e-5f) sorted[siIdx++]=r;
        Arrays.sort(sorted);
        float p15=sorted[Math.max(0,(int)(nonZero*0.15)-1)];
        float p85=sorted[Math.min(nonZero-1,(int)(nonZero*0.85))];
        // Strict voice-safe ceiling so quiet vowels never contaminate the noise profile
        float quietCeiling=Math.min(p15, p85*0.28f);
        double[] noisePow=new double[N/2+1];
        int usedNoise=0;
        for(int f=0;f<frames;f++){
            if(frameRms[f]<=1e-5f || frameRms[f]>quietCeiling) continue;
            int base=f*hop-hop;
            for(int i=0;i<N;i++){
                int idx=base+i;
                double v=(idx>=0 && idx<x.length)?x[idx]:0.0;
                re[i]=v*win[i]; im[i]=0;
            }
            fft(re,im,false);
            for(int k=0;k<=N/2;k++) noisePow[k]+=(re[k]*re[k]+im[k]*im[k]);
            usedNoise++;
        }
        if(usedNoise>=3){
            for(int k=0;k<=N/2;k++) noisePow[k]/=usedNoise;
        } else {
            // If there is almost no amplitude modulation (sustained vowel or pure test tone),
            // per-bin 12th-percentile subtraction would subtract the tone itself.
            if(p15>p85*0.60f) return x;
            // Fallback for non-stop speech: per-bin 12th-percentile power estimate (capped at 128 frames sampled)
            int stride=Math.max(1, frames/128);
            int sampled=(frames+stride-1)/stride;
            double[][] binPow=new double[N/2+1][sampled];
            int si=0;
            for(int f=0;f<frames && si<sampled;f+=stride,si++){
                int base=f*hop-hop;
                for(int i=0;i<N;i++){
                    int idx=base+i;
                    double v=(idx>=0 && idx<x.length)?x[idx]:0.0;
                    re[i]=v*win[i]; im[i]=0;
                }
                fft(re,im,false);
                for(int k=0;k<=N/2;k++) binPow[k][si]=(re[k]*re[k]+im[k]*im[k]);
            }
            int pick=Math.max(0, (int)(si*0.12)-1);
            for(int k=0;k<=N/2;k++){
                Arrays.sort(binPow[k], 0, si);
                noisePow[k]=binPow[k][pick];
            }
        }
        // Single clean decision-directed Wiener pass with remote-tunable strength
        double overSub=(mode==2?2.2:1.25)*remoteNoiseMult;
        double floor=mode==2?0.05:0.15;
        float[] out=new float[workLen]; float[] norm=new float[workLen];
        double[] prevCleanPow=new double[N/2+1];
        double[] binGain=new double[N/2+1];
        double[] smoothGain=new double[N/2+1];
        double ddAlpha=0.82; // Decision-directed smoothing kills musical noise artifacts
        for(int f=0;f<frames;f++){
            int base=f*hop-hop;
            for(int i=0;i<N;i++){
                int idx=base+i;
                double v=(idx>=0 && idx<x.length)?x[idx]:0.0;
                re[i]=v*win[i]; im[i]=0;
            }
            fft(re,im,false);
            for(int k=0;k<=N/2;k++){
                double pow=re[k]*re[k]+im[k]*im[k];
                double np=Math.max(1e-12, noisePow[k]*overSub);
                double postSnr=pow/np;
                double instPriori=Math.max(0.0, postSnr-1.0);
                double prevTerm=f==0?instPriori:(prevCleanPow[k]/np);
                double priori=ddAlpha*prevTerm+(1.0-ddAlpha)*instPriori;
                double g=priori/(1.0+priori);
                // Protect strong harmonic voice peaks cleanly
                if(postSnr>16.0) g=Math.max(g, 0.94);
                g=Math.max(floor, Math.min(1.0, g));
                binGain[k]=g;
                prevCleanPow[k]=pow*g*g;
            }
            // 3-bin frequency smoothing keeps formants natural
            for(int k=0;k<=N/2;k++){
                double gL=k>0?binGain[k-1]:binGain[k];
                double gR=k<N/2?binGain[k+1]:binGain[k];
                smoothGain[k]=0.18*gL+0.64*binGain[k]+0.18*gR;
            }
            for(int k=0;k<=N/2;k++){
                double g=smoothGain[k];
                re[k]*=g; im[k]*=g;
                if(k>0 && k<N/2){
                    int mk=N-k;
                    re[mk]*=g; im[mk]*=g;
                }
            }
            fft(re,im,true);
            int dst=f*hop;
            for(int i=0;i<N;i++){
                out[dst+i]+=(float)(re[i]*win[i]);
                norm[dst+i]+=(float)(win[i]*win[i]);
            }
        }
        float[] y=new float[x.length];
        for(int i=0;i<x.length;i++){
            int wIdx=i+hop;
            y[i]=norm[wIdx]>1e-4f ? out[wIdx]/norm[wIdx] : x[i];
        }
        return y;
    }
    static void fft(double[] re,double[] im,boolean inverse){
        int n=re.length;
        for(int i=1,j=0;i<n;i++){
            int bit=n>>1;
            for(; (j&bit)!=0; bit>>=1) j^=bit;
            j^=bit;
            if(i<j){ double t=re[i];re[i]=re[j];re[j]=t; t=im[i];im[i]=im[j];im[j]=t; }
        }
        for(int len=2;len<=n;len<<=1){
            double ang=2*Math.PI/len*(inverse?1:-1);
            double wr=Math.cos(ang), wi=Math.sin(ang);
            for(int i=0;i<n;i+=len){
                double cwr=1,cwi=0;
                for(int j=0;j<len/2;j++){
                    int u=i+j, v=i+j+len/2;
                    double vr=re[v]*cwr-im[v]*cwi, vi=re[v]*cwi+im[v]*cwr;
                    re[v]=re[u]-vr; im[v]=im[u]-vi;
                    re[u]+=vr; im[u]+=vi;
                    double nwr=cwr*wr-cwi*wi; cwi=cwr*wi+cwi*wr; cwr=nwr;
                }
            }
        }
        if(inverse) for(int i=0;i<n;i++){ re[i]/=n; im[i]/=n; }
    }
    /** Gentle de-esser targeting 4.5–7.5 kHz sibilance band at 16 kHz. */
    static float[] deEsser(float[] x){
        float[] y=new float[x.length];
        double lp=0, env=0;
        for(int i=0;i<x.length;i++){
            // ~4.5 kHz high-band split (alpha ~ 0.80 at 16 kHz)
            lp+=0.80*(x[i]-lp);
            double high=x[i]-lp;
            double a=Math.abs(high);
            env+=(a-env)*(a>env?0.03:0.004);
            double g=env>0.08? Math.max(0.45,0.08/env):1.0;
            y[i]=(float)(lp+high*g);
        }
        return y;
    }
    /** Integrated loudness (LUFS, K-weighting approximation + gating). */
    static double integratedLufs(float[] x){
        if(x.length==0) return -70;
        int block=SR*2/5, hop=block/4;
        if(x.length<block){
            double s=0; for(float v:x) s+=v*v;
            return -0.691+10*Math.log10(Math.max(1e-12, s/x.length));
        }
        int nBlocks=(x.length-block)/hop+1;
        double[] blockSum=new double[nBlocks];
        double lp=0, hpPrevIn=0, hpPrevOut=0;
        for(int i=0;i<x.length;i++){
            lp+=0.38*(x[i]-lp); // ~1.4 kHz shelf split at 16 kHz
            double shelf=x[i]+0.58*(x[i]-lp);
            double hp=0.985*(hpPrevOut+shelf-hpPrevIn); // ~38 Hz HPF
            hpPrevIn=shelf; hpPrevOut=hp;
            // Use floorDiv so negative (i - block) maps block 0 cleanly (fixes -1.25 dB bug)
            int firstBlock=Math.max(0, Math.floorDiv(i-block, hop)+1);
            int lastBlock=Math.min(nBlocks-1, i/hop);
            double sq=hp*hp;
            for(int b=firstBlock;b<=lastBlock;b++) blockSum[b]+=sq;
        }
        List<Double> blocks=new ArrayList<>();
        for(int b=0;b<nBlocks;b++){
            double l=-0.691+10*Math.log10(Math.max(1e-12,blockSum[b]/block));
            if(l>-70) blocks.add(l);
        }
        if(blocks.isEmpty()) return -70;
        double mean=0; for(double b:blocks) mean+=Math.pow(10,b/10);
        double ungated=10*Math.log10(mean/blocks.size());
        double sum=0; int n=0;
        for(double b:blocks) if(b>ungated-10){ sum+=Math.pow(10,b/10); n++; }
        return n>0? 10*Math.log10(sum/n):ungated;
    }
    static float[] loudnessNormalizeLufs(float[] x,double targetLufs){
        double cur=integratedLufs(x);
        if(cur<=-69) return x;
        double gainDb=Math.max(-8,Math.min(18,targetLufs-cur));
        double g=Math.pow(10,gainDb/20);
        float[] y=new float[x.length];
        for(int i=0;i<x.length;i++) y[i]=(float)(x[i]*g);
        return y;
    }
    /** Room noise score 0-100 from raw PCM (higher = quieter room). */
    public static int roomScore(byte[] pcm, double[] noiseDbOut){
        if(pcm==null || pcm.length<2){
            if(noiseDbOut!=null&&noiseDbOut.length>0) noiseDbOut[0]=-120;
            return 0;
        }
        float[] x=toFloat(pcm);
        if(x.length==0){
            if(noiseDbOut!=null&&noiseDbOut.length>0) noiseDbOut[0]=-120;
            return 0;
        }
        double mean=0; for(float v:x) mean+=v; mean/=x.length;
        int frame=SR/50; List<Double> rms=new ArrayList<>();
        for(int i=0;i+frame<=x.length;i+=frame){
            double s=0; for(int j=0;j<frame;j++){ double d=x[i+j]-mean; s+=d*d; }
            rms.add(Math.sqrt(s/frame));
        }
        if(rms.isEmpty()){
            double s=0; for(float v:x){ double d=v-mean; s+=d*d; }
            double db=20*Math.log10(Math.max(1e-6,Math.sqrt(s/x.length)));
            if(noiseDbOut!=null&&noiseDbOut.length>0) noiseDbOut[0]=db;
            return 100-(int)Math.round(Math.max(0,Math.min(100,(db+70)*2.2)));
        }
        double[] a=new double[rms.size()];
        for(int i=0;i<a.length;i++) a[i]=rms.get(i);
        Arrays.sort(a);
        double noise=a[Math.max(0,(int)(a.length*0.3)-1)];
        double db=20*Math.log10(Math.max(1e-6,noise));
        if(noiseDbOut!=null&&noiseDbOut.length>0) noiseDbOut[0]=db;
        int score=(int)Math.round(Math.max(0,Math.min(100,(db+70)*2.2)));
        return 100-score;
    }
}
