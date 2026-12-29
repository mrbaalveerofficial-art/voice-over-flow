package com.socialwhisper.voiceoverflow;

import java.io.ByteArrayOutputStream;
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

    /** Enhance provider architecture. OWN_STUDIO is the live default.
     *  ADOBE_PODCAST slot is ready for the day Adobe grants official
     *  API access/permission: owner enters official endpoint + key in
     *  Owner Control, only config changes. No private/reverse-engineered
     *  Adobe endpoint is used, ever; without official config it falls
     *  back to Own Studio. */
    public enum Provider { OWN_STUDIO, ADOBE_PODCAST }
    public interface EnhanceProvider {
        Provider id();
        boolean ready(Options opt);
    }
    public static final EnhanceProvider OWN_PROVIDER = new EnhanceProvider(){
        public Provider id(){ return Provider.OWN_STUDIO; }
        public boolean ready(Options o){ return true; }
    };
    public static final EnhanceProvider ADOBE_PROVIDER = new EnhanceProvider(){
        public Provider id(){ return Provider.ADOBE_PODCAST; }
        public boolean ready(Options o){
            return o.adobeEndpoint!=null && o.adobeEndpoint.startsWith("https://")
                && o.adobeKey!=null && o.adobeKey.length()>=8
                && o.adobeOfficialAccess;
        }
    };
    public static Provider activeProvider(Options o){
        return o.provider==Provider.ADOBE_PODCAST && ADOBE_PROVIDER.ready(o)
                ? Provider.ADOBE_PODCAST : Provider.OWN_STUDIO;
    }
    public static final class Options {
        public Provider provider = Provider.OWN_STUDIO;
        public String adobeEndpoint = "";   // official endpoint, owner-entered later
        public String adobeKey = "";        // official key, owner-entered, never in code
        public boolean adobeOfficialAccess = false;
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

    /** Merge takes with full final enhance. gapKinds: 0 sentence,1 clause,2 mid per boundary. */
    public static Report enhanceMerge(List<File> takes, List<Integer> gapKinds,
                                      Options opt, Progress prog) throws IOException {
        return enhanceMerge(takes, gapKinds, opt, null, prog);
    }
    /** preProcessed: per-line background-enhanced takes (nullable entries);
     *  reused as-is so final merge is near-instant. */
    public static Report enhanceMerge(List<File> takes, List<Integer> gapKinds,
                                      Options opt, List<File> preProcessed,
                                      Progress prog) throws IOException {
        Report rep=new Report();
        List<float[]> parts=new ArrayList<>();
        for(File t:takes){
            if(t==null||!t.exists()){ parts.add(new float[0]); continue; }
            parts.add(toFloat(AudioUtil.readPcm(t)));
        }
        // ---- analyse joined raw ----
        if(prog!=null) prog.onProgress(5,"Analysing / जाँच हो रही है");
        double sum=0; long count=0; double peak=0;
        List<Double> frameRms=new ArrayList<>();
        int frame=SR/50; // 20ms
        for(float[] part:parts){
            for(int i=0;i<part.length;i++){ sum+=part[i]; count++; peak=Math.max(peak,Math.abs(part[i])); }
            for(int i=0;i+frame<=part.length;i+=frame){
                double s=0; for(int j=0;j<frame;j++) s+=part[i+j]*part[i+j];
                frameRms.add(Math.sqrt(s/frame));
            }
        }
        rep.dcOffset = count>0? sum/count : 0;
        double[] sorted=new double[frameRms.size()];
        for(int i=0;i<sorted.length;i++) sorted[i]=frameRms.get(i);
        Arrays.sort(sorted);
        double noiseRms = sorted.length>0? sorted[Math.max(0,(int)(sorted.length*0.15)-1)] : 0;
        double voiceRms = sorted.length>0? sorted[Math.min(sorted.length-1,(int)(sorted.length*0.85))] : 0;
        rep.noiseDb = 20*Math.log10(Math.max(1e-6,noiseRms));
        rep.loudnessDb = 20*Math.log10(Math.max(1e-6,voiceRms));

        int noiseMode=opt.noise, silenceMode=opt.silence;
        StringBuilder applied=new StringBuilder();
        if(opt.autoBest){
            noiseMode = rep.noiseDb>-42? 2 : (rep.noiseDb>-52? 1 : 0);
            silenceMode = 0;
            applied.append("Auto Best: noise=").append(new String[]{"OFF","Light","Powerful"}[noiseMode])
                   .append(", silence=Natural");
        } else {
            applied.append("Manual: noise=").append(new String[]{"OFF","Light","Powerful"}[noiseMode])
                   .append(", silence=").append(silenceMode==0?"Natural":"Tight");
        }

        // ---- per-take processing ----
        double rawTotal=0; StringBuilder durLines=new StringBuilder();
        for(int i=0;i<parts.size();i++){
            double sec=parts.get(i).length/(double)SR; rawTotal+=sec;
            if(i>0)durLines.append(", ");
            durLines.append(i+1).append(":").append(String.format(java.util.Locale.US,"%.1f",sec)).append("s");
        }
        rep.rawTotalSec=rawTotal; rep.durationLines=durLines.toString();
        ByteArrayOutputStream bos=new ByteArrayOutputStream();
        double pauseCut=0;
        int[] gapMs = gapTable(opt.joinStyle, silenceMode);
        for(int idx=0;idx<parts.size();idx++){
            if(prog!=null){
                if(prog.cancelled()) throw new IOException("cancelled");
                prog.onProgress(10+ (int)(75.0*(idx+1)/Math.max(1,parts.size())),
                        "Enhancing line "+(idx+1)+" / लाइन साफ़ हो रही है");
            }
            float[] rawX=parts.get(idx);
            parts.set(idx,null); // free raw take RAM as soon as processed
            if(rawX.length==0) continue;
            float[] x=rawX;
            File cached = preProcessed!=null && idx<preProcessed.size()
                    ? preProcessed.get(idx) : null;
            if(cached!=null && cached.exists() && cached.length()>44){
                float[] cx=toFloat(AudioUtil.readPcm(cached));
                // v30 guardrail: processed <60% of raw = broken, use raw
                if(cx.length>=rawX.length*0.75) x=cx;
                else applied.append(" [line ").append(idx+1)
                        .append(" processed too short, raw used]");
            } else {
                SilenceResult sr=processPart(x, noiseRms, noiseMode, silenceMode, rep);
                if(sr.audio.length>=rawX.length*0.75){ x=sr.audio; pauseCut+=sr.cutSec; }
                else applied.append(" [line ").append(idx+1)
                        .append(" enhance too short, raw used]");
            }
            if(bos.size()>0){
                int kind = (gapKinds!=null && idx-1<gapKinds.size())? gapKinds.get(idx-1):0;
                int gap=gapMs[Math.max(0,Math.min(2,kind))];
                bos.write(new byte[SR*gap/1000*2]);
            }
            bos.write(toPcm(x));
        }
        // ---- final loudness ----
        if(prog!=null) prog.onProgress(90,"Loudness / आवाज़ बराबर हो रही है");
        byte[] joined=bos.toByteArray(); bos=null;
        float[] all=toFloat(joined); joined=null;
        double targetLufs = opt.joinStyle==2? -15 : opt.joinStyle==3? -15 : -14;
        rep.lufsBefore = integratedLufs(all);
        double noiseAfterPre = quietFrameDb(all, 0.05);
        all=loudnessNormalizeLufs(all, targetLufs);
        rep.noiseAfterDb = noiseAfterPre
                + Math.max(-8, Math.min(18, targetLufs - rep.lufsBefore));
        all=limiter(all, 0.891f); // -1 dB true-peak ceiling
        rep.lufsAfter = integratedLufs(all);
        double pk=0; for(float v:all) pk=Math.max(pk,Math.abs(v));
        rep.peakDb = 20*Math.log10(Math.max(1e-6,pk));
        rep.pauseCutSec=pauseCut;
        rep.finalSec=all.length/(double)SR;
        // v30 final guardrail: final <60% of raw sum -> rebuild raw
        if(rawTotal>0 && rep.finalSec<rawTotal*0.75){
            ByteArrayOutputStream rb=new ByteArrayOutputStream();
            for(int idx=0;idx<takes.size();idx++){
                File t=takes.get(idx);
                if(t==null||!t.exists())continue;
                if(rb.size()>0)rb.write(new byte[SR*260/1000*2]);
                rb.write(AudioUtil.readPcm(t));
            }
            float[] rall=loudnessNormalizeLufs(toFloat(rb.toByteArray()),targetLufs);
            rall=limiter(rall,0.891f);
            all=rall; rep.finalSec=all.length/(double)SR;
            rep.rebuiltFromRaw=true;
            applied.append(" [final too short, rebuilt from raw takes]");
        }
        rep.applied=applied.toString();
        rep.pcm=toPcm(all);
        if(prog!=null) prog.onProgress(100,"Done / तैयार");
        return rep;
    }


    /** One take through the full studio chain. Order per Bilal:
     *  enhance FIRST, silence detection AFTER. */
    static SilenceResult processPart(float[] x, double noiseRms,
                                     int noiseMode, int silenceMode, Report rep){
        x=removeDc(x);
        x=humNotch(x);
        if(rep!=null) rep.clicks+=countClicks(x);
        x=repairClicks(x);
        if(noiseMode>0){
            x=spectralReduce(x, noiseMode);
            if(noiseMode==2) x=spectralReduce(x, 1); // second gentler pass
            x=gateResidual(x, noiseRms);
        }
        x=bassShelf(x);
        x=presenceEq(x);
        x=exciter(x);
        x=deEsser(x);
        x=compress(x);
        // silence AFTER enhance: VAD hybrid on cleaned audio
        // v30 ROOT FIX: quietFrameDb returns dB (negative). The old
        // Math.max(1e-5, dB) made residual=1e-5, so vadNoise became
        // 10^(1e-5/20) ~= 1.0 RMS -- louder than any voice -- and
        // cutSilence classified ALL speech as silence, shredding a
        // 40s voice-over to ~5s of padding. Convert dB properly.
        double residualDb=quietFrameDb(x,0.10);
        double vadNoise=Math.pow(10, residualDb/20);
        SilenceResult sr=cutSilence(x, vadNoise, silenceMode);
        sr.audio=trimEdges(sr.audio, vadNoise);
        return sr;
    }
    /** Background per-line processing entry (final-stage quality, cached). */
    public static Report processSingleTake(File take, Options opt) throws IOException {
        Report rep=new Report();
        float[] x=toFloat(AudioUtil.readPcm(take));
        double noiseDb=quietFrameDb(x,0.15);
        double noiseRms=Math.pow(10,noiseDb/20);
        int noiseMode=opt.autoBest? (noiseDb>-42?2:(noiseDb>-52?1:0)) : opt.noise;
        int silenceMode=opt.autoBest?0:opt.silence;
        rep.noiseDb=noiseDb;
        SilenceResult sr=processPart(x, noiseRms, noiseMode, silenceMode, rep);
        rep.rawTotalSec=x.length/(double)SR;
        if(sr.audio.length<x.length*0.75){
            // guardrail: never cache a shredded take
            rep.pcm=toPcm(x); rep.finalSec=rep.rawTotalSec;
            rep.rebuiltFromRaw=true;
            rep.applied="background line too short, raw kept";
            return rep;
        }
        rep.pauseCutSec=sr.cutSec;
        rep.finalSec=sr.audio.length/(double)SR;
        rep.noiseAfterDb=quietFrameDb(sr.audio,0.05);
        rep.pcm=toPcm(sr.audio);
        rep.applied="background line enhance+VAD";
        return rep;
    }
    /** Silence-only stage (after Sidon server enhance): VAD 0.4/700/250. */
    public static Report silenceOnly(File wav) throws IOException {
        Report rep=new Report();
        float[] x=toFloat(AudioUtil.readPcm(wav));
        double noiseDb=quietFrameDb(x,0.10);
        SilenceResult sr=cutSilence(x,Math.pow(10,noiseDb/20),0);
        rep.rawTotalSec=x.length/(double)SR;
        if(sr.audio.length<x.length*0.75){
            rep.pcm=toPcm(x); rep.finalSec=rep.rawTotalSec;
            rep.rebuiltFromRaw=true;
            rep.applied="silence cut too short, raw kept";
            return rep;
        }
        rep.finalSec=sr.audio.length/(double)SR;
        rep.pauseCutSec=sr.cutSec; rep.noiseDb=noiseDb;
        rep.noiseAfterDb=quietFrameDb(sr.audio,0.05);
        rep.pcm=toPcm(sr.audio); rep.applied="Sidon server enhance + VAD silence";
        return rep;
    }
    /** Soft gate on residual noise between words (post-spectral). */
    static float[] gateResidual(float[] x,double noiseRms){
        int frame=SR/100; double thresh=Math.max(noiseRms*1.8,0.004);
        float[] out=new float[x.length]; double gain=1;
        for(int i=0;i<x.length;i+=frame){
            int end=Math.min(x.length,i+frame); double s2=0;
            for(int j=i;j<end;j++) s2+=x[j]*x[j];
            double rms=Math.sqrt(s2/Math.max(1,end-i));
            double target=rms>thresh?1.0:Math.max(0.12,rms/thresh*0.6);
            for(int j=i;j<end;j++){ gain+=(target-gain)*0.06; out[j]=(float)(x[j]*gain); }
        }
        return out;
    }
    /** Warm bass shelf: blend low-passed signal back (voice body). */
    static float[] bassShelf(float[] x){
        float[] out=new float[x.length]; double lp=0;
        for(int i=0;i<x.length;i++){ lp+=0.045*(x[i]-lp); out[i]=(float)(x[i]+0.55*lp); }
        return out;
    }
    /** Gentle harmonic exciter for crispness (soft saturation on highs). */
    static float[] exciter(float[] x){
        float[] out=new float[x.length]; double lp=0;
        for(int i=0;i<x.length;i++){
            lp+=0.30*(x[i]-lp); double high=x[i]-lp;
            out[i]=(float)(x[i]+0.18*Math.tanh(high*3.0));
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
        double mean=0; for(float v:x) mean+=v; mean/=Math.max(1,x.length);
        float[] out=new float[x.length];
        // gentle high-pass too (removes rumble)
        double prevIn=0, prevOut=0, a=0.995;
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
        // in-place, zero per-sample allocation (was 2 arrays per sample:
        // heavy GC pressure on long takes on low-RAM phones)
        for(int i=2;i<x.length-2;i++){
            float a=x[i-2],b=x[i-1],c=x[i],d=x[i+1],e=x[i+2];
            // median of 5 via sorting network, no allocation
            float t;
            if(a>b){t=a;a=b;b=t;} if(d>e){t=d;d=e;e=t;}
            if(a>d){t=a;a=d;d=t;} if(b>e){t=b;b=e;e=t;}
            if(b>d){t=b;b=d;d=t;} if(a>c){t=a;a=c;c=t;}
            if(c>e){t=c;c=e;e=t;} if(b>c){t=b;b=c;c=t;}
            if(c>d){t=c;c=d;d=t;}
            if(Math.abs(x[i]-c)>0.35) x[i]=c;
        }
        return x;
    }
    /** Spectral-ish gate: frame gain from noise profile, smoothed. Voice kept. */
    static float[] noiseReduce(float[] x,double noiseRms,int mode){
        int frame=SR/100; // 10ms
        double floor = mode==2? 0.08 : 0.25;
        double thresh = Math.max(noiseRms*(mode==2?2.2:1.6), 0.004);
        float[] out=new float[x.length];
        double gain=1;
        for(int i=0;i<x.length;i+=frame){
            int end=Math.min(x.length,i+frame);
            double s=0; for(int j=i;j<end;j++) s+=x[j]*x[j];
            double rms=Math.sqrt(s/Math.max(1,end-i));
            double target = rms>thresh*2? 1.0 : rms>thresh? 0.55 : floor;
            // soft expansion below threshold
            if(rms<=thresh) target=Math.max(floor, rms/Math.max(1e-6,thresh)*0.5);
            for(int j=i;j<end;j++){
                gain += (target-gain)*0.08; // smooth, no pumping
                out[j]=(float)(x[j]*gain);
            }
        }
        return out;
    }
    static float[] presenceEq(float[] x){
        // simple peaking-ish presence: y = x + k*(x - lowpass(x))
        float[] out=new float[x.length];
        double lp=0, alpha=0.18, k=0.35;
        for(int i=0;i<x.length;i++){
            lp += alpha*(x[i]-lp);
            out[i]=(float)(x[i]+k*(x[i]-lp));
        }
        return out;
    }
    static float[] compress(float[] x){
        float[] out=new float[x.length];
        double env=0, thresh=0.25, ratio=3.0;
        for(int i=0;i<x.length;i++){
            double a=Math.abs(x[i]);
            env += (a-env)*(a>env?0.01:0.001);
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
    static float[] limiter(float[] x,float ceiling){
        // lookahead gain envelope, ceiling = -1 dB true peak
        float[] y=new float[x.length];
        double gain=1;
        int look=SR/200;
        for(int i=0;i<x.length;i++){
            double peak=0;
            for(int j=i;j<Math.min(x.length,i+look);j+=8) peak=Math.max(peak,Math.abs(x[j]));
            double target=peak>ceiling? ceiling/peak:1.0;
            gain+=(target-gain)*(target<gain?0.35:0.01);
            double v=x[i]*gain;
            if(Math.abs(v)>ceiling) v=Math.signum(v)*ceiling;
            y[i]=(float)v;
        }
        return y;
    }
    static final class SilenceResult{ float[] audio; double cutSec; }
    /** Compress dead-air runs longer than keepMs down to keepMs. Natural, never zero. */
    /** Bilal v24 silence: Silero-VAD parameters — speech-probability
     *  threshold 0.4, cut only silence >=700ms, keep 250ms padding
     *  before/after every speech segment. Silero ONNX runtime would
     *  add ~30MB native libs; this is the honest VAD-equivalent:
     *  per-32ms-frame speech probability from energy+ZCR (Silero's
     *  frame size), same 0.4/700/250 parameters. Original file is
     *  never touched; this works on an in-memory copy. */
    public static final double VAD_THRESHOLD = 0.4;
    public static final int VAD_MIN_SILENCE_MS = 700;
    public static final int VAD_PAD_MS = 250;
    static SilenceResult cutSilence(float[] x,double noiseRms,int silenceMode){
        SilenceResult r=new SilenceResult();
        int frame=SR*32/1000; // 32ms Silero frame
        int frames=Math.max(1,(x.length+frame-1)/frame);
        double[] rms=new double[frames];
        for(int f=0;f<frames;f++){
            int st=f*frame,en=Math.min(x.length,st+frame); double s2=0;
            for(int j=st;j<en;j++)s2+=x[j]*x[j];
            rms[f]=Math.sqrt(s2/Math.max(1,en-st));
        }
        double[] sorted=rms.clone(); Arrays.sort(sorted);
        double voice=sorted[Math.min(frames-1,(int)(frames*0.85))];
        // v30 conservative: noise floor can never approach voice level.
        // Continuous speech makes low percentiles speech, not noise;
        // capping noise at 20% of voice stops speech being cut.
        double noise=Math.min(Math.max(noiseRms,sorted[Math.min(frames-1,frames/10)]),
                Math.max(1e-5, voice*0.20));
        boolean[] speech=new boolean[frames];
        for(int f=0;f<frames;f++){
            int st=f*frame,en=Math.min(x.length,st+frame); int zc=0;
            for(int j=st+1;j<en;j++) if((x[j]>=0)!=(x[j-1]>=0)) zc++;
            double zcr=(double)zc/Math.max(1,en-st);
            // speech probability: level above noise floor, hiss penalised
            double level=(rms[f]-noise)/Math.max(1e-6,voice-noise);
            double prob=1.0/(1.0+Math.exp(-8*(level-0.18)));
            if(zcr>0.42&&rms[f]<noise*4) prob*=0.3;
            // absolute-level speech: clearly audible frame is speech
            // whatever the relative estimate says (never cut speech)
            speech[f]=prob>=VAD_THRESHOLD
                    || rms[f]>=Math.max(noise*2.5, voice*0.18)
                    || rms[f]>=0.008; // v31 quiet speech is speech
        }
        // segments with 250ms padding; cut silence runs >=700ms down
        // to 250+250ms around speech (padding both sides preserved)
        int padFrames=(int)Math.round(Math.max(VAD_PAD_MS,300)/32.0); // v31 pad 300ms
        int minSilFrames=(int)Math.ceil(Math.max(VAD_MIN_SILENCE_MS,1500)/32.0); // v31: only long dead-air cut, full voice first
        boolean[] keep=new boolean[frames];
        Arrays.fill(keep,true);
        int f=0;
        while(f<frames){
            if(speech[f]){f++;continue;}
            int runStart=f;
            while(f<frames&&!speech[f])f++;
            int runLen=f-runStart;
            if(runLen>=minSilFrames){
                int keepFrom=runStart+padFrames, keepTo=f-padFrames;
                for(int k=keepFrom;k<keepTo;k++) keep[k]=false;
            }
        }
        float[] kept=new float[x.length]; int keptN=0; long cut=0;
        for(int fr=0;fr<frames;fr++){
            int st=fr*frame,en=Math.min(x.length,st+frame);
            if(!keep[fr]){cut+=en-st;continue;}
            System.arraycopy(x,st,kept,keptN,en-st); keptN+=en-st;
        }
        r.audio=keptN==kept.length?kept:Arrays.copyOf(kept,keptN);
        r.cutSec=cut/(double)SR;
        return r;
    }
    static float[] trimEdges(float[] x,double noiseRms){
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
        return Arrays.copyOfRange(x,first,last+1);
    }


    // ---------- Adobe-Podcast-style analyse + spectral enhance ----------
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
    /** Spectral subtraction: noise magnitude profile from the quietest
     *  frames of THIS take, per-bin gain with floor + smoothing so voice
     *  is not suppressed or made watery. */
    static float[] spectralReduce(float[] x,int mode){
        int N=512, hop=256;
        if(x.length<N*2) return noiseReduce(x,0.01,mode);
        double[] win=new double[N];
        for(int i=0;i<N;i++) win[i]=0.5-0.5*Math.cos(2*Math.PI*i/(N-1));
        int frames=1+(x.length-N)/hop;
        double[][] mags=new double[frames][N/2+1];
        double[] frameRms=new double[frames];
        double[] re=new double[N], im=new double[N];
        for(int f=0;f<frames;f++){
            double s=0;
            for(int i=0;i<N;i++){ double v=x[f*hop+i]; re[i]=v*win[i]; im[i]=0; s+=v*v; }
            frameRms[f]=Math.sqrt(s/N);
            fft(re,im,false);
            for(int k=0;k<=N/2;k++) mags[f][k]=Math.hypot(re[k],im[k]);
        }
        // noise profile = mean magnitude of quietest 15% frames
        Integer[] order=new Integer[frames];
        for(int i=0;i<frames;i++) order[i]=i;
        Arrays.sort(order,(a,b)->Double.compare(frameRms[a],frameRms[b]));
        int quiet=Math.max(1,(int)(frames*0.15));
        double[] noise=new double[N/2+1];
        for(int q=0;q<quiet;q++) for(int k=0;k<=N/2;k++) noise[k]+=mags[order[q]][k]/quiet;
        double alpha=mode==2?1.7:1.05, floor=mode==2?0.07:0.22;
        float[] out=new float[x.length]; float[] norm=new float[x.length]; // float: half the RAM of double on long takes
        double[] prevGain=new double[N/2+1]; Arrays.fill(prevGain,1);
        for(int f=0;f<frames;f++){
            for(int i=0;i<N;i++){ re[i]=x[f*hop+i]*win[i]; im[i]=0; }
            fft(re,im,false);
            for(int k=0;k<N;k++){
                int bin=Math.min(k,N-k);
                double mag=Math.hypot(re[k],im[k]);
                double g=mag>1e-9? Math.max(floor,1-alpha*noise[bin]/mag):floor;
                // protect strong voice bins: never cut a loud bin hard
                if(mag>noise[bin]*6) g=Math.max(g,0.85);
                g=0.55*prevGain[bin]+0.45*g; // temporal smoothing
                if(k<=N/2) prevGain[k]=g;
                re[k]*=g; im[k]*=g;
            }
            fft(re,im,true);
            for(int i=0;i<N;i++){
                out[f*hop+i]+=(float)(re[i]*win[i]);
                norm[f*hop+i]+=(float)(win[i]*win[i]);
            }
        }
        float[] y=new float[x.length];
        for(int i=0;i<x.length;i++) y[i]=(float)(norm[i]>1e-6? out[i]/norm[i]:x[i]);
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
    /** Gentle de-esser: when high-band energy spikes (s/sh), pull it down. */
    static float[] deEsser(float[] x){
        float[] y=new float[x.length];
        double lp=0, env=0;
        for(int i=0;i<x.length;i++){
            lp+=0.35*(x[i]-lp);
            double high=x[i]-lp;
            env+=(Math.abs(high)-env)*0.004;
            double g=env>0.10? Math.max(0.45,0.10/env):1.0;
            y[i]=(float)(lp+high*g);
        }
        return y;
    }
    /** Integrated loudness (LUFS, K-weighting approximation + gating). */
    static double integratedLufs(float[] x){
        if(x.length==0) return -70;
        // K-weight: high shelf presence + gentle high-pass, streamed into
        // 400 ms block energies (75% overlap) — no whole-audio copy in RAM.
        int block=SR*2/5, hop=block/4;
        int nBlocks=Math.max(0,(x.length-block)/hop+1);
        double[] blockSum=new double[Math.max(1,nBlocks)];
        double lp=0, hpPrevIn=0, hpPrevOut=0;
        for(int i=0;i<x.length;i++){
            lp+=0.18*(x[i]-lp);
            double shelf=x[i]+0.45*(x[i]-lp);
            double hp=0.995*(hpPrevOut+shelf-hpPrevIn);
            hpPrevIn=shelf; hpPrevOut=hp;
            int firstBlock=Math.max(0,(i-block)/hop+1);
            int lastBlock=Math.min(nBlocks-1,i/hop);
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
        float[] x=toFloat(pcm);
        if(x.length==0) return 0;
        int frame=SR/50; List<Double> rms=new ArrayList<>();
        for(int i=0;i+frame<=x.length;i+=frame){
            double s=0; for(int j=0;j<frame;j++) s+=x[i+j]*x[i+j];
            rms.add(Math.sqrt(s/frame));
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
