package com.socialwhisper.voiceoverflow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Line splitting + spoken-text matching. Pure logic, no Android deps. */
public final class TextUtil {
    private TextUtil() {}

    // ---------------- line splitting ----------------
    // Sentence/clause boundaries, min 9 words, usually 12-15, hard max 20.
    public static List<String> splitLines(String script) {
        return splitLines(script, 13);
    }
    /** User-chosen line length (Bilal v20): target words per line,
     *  clamped 6-25. Short video ~10, normal 13, long video 18-20.
     *  Still prefers a sentence/clause boundary near the target so the
     *  final audio keeps one natural flow. */
    public static List<String> splitLines(String script, int targetWords) {
        int target = Math.max(6, Math.min(25, targetWords));
        int minW = Math.max(4, target - 4);
        int maxW = Math.min(30, target + 6);
        List<String> lines = new ArrayList<>();
        if (script == null) return lines;
        String[] words = script.trim().split("\\s+");
        List<String> real = new ArrayList<>();
        for (String w : words) if (!w.isEmpty()) real.add(w);
        int n = real.size();
        int i = 0;
        while (i < n) {
            int remaining = n - i;
            if (remaining <= maxW) { // take the rest (avoids tiny tail)
                lines.add(join(real, i, n));
                break;
            }
            int cut = -1;
            // prefer a boundary closest to the user's target size
            int bestDist = Integer.MAX_VALUE;
            for (int size = minW; size <= maxW && i + size < n; size++) {
                if (isBoundary(real.get(i + size - 1))) {
                    int dist = Math.abs(size - target);
                    // sentence end beats clause at similar distance
                    if (isSentenceEnd(real.get(i + size - 1))) dist -= 2;
                    if (dist < bestDist) { bestDist = dist; cut = i + size; }
                }
            }
            // boundary too far from user's chosen size: honour the size
            if (cut < 0 || bestDist > 3) cut = i + target;
            // avoid a tiny tail: rebalance so the last line is ~target
            // instead of one giant merged line
            if (n - cut < minW && n - cut > 0 && n - i > maxW)
                cut = Math.max(i + minW, n - target);
            else if (n - cut < minW && n - cut > 0) cut = n;
            lines.add(join(real, i, cut));
            i = cut;
        }
        return lines;
    }

    private static String join(List<String> words, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (i > from) sb.append(' ');
            sb.append(words.get(i));
        }
        return sb.toString();
    }

    private static boolean isSentenceEnd(String word) {
        if (word.isEmpty()) return false;
        char c = word.charAt(word.length() - 1);
        return c == '.' || c == '।' || c == '!' || c == '?';
    }
    private static boolean isBoundary(String word) {
        if (word.isEmpty()) return false;
        char c = word.charAt(word.length() - 1);
        return c == '.' || c == '।' || c == ',' || c == ';' || c == ':'
                || c == '!' || c == '?' || c == '…' || c == '—';
    }

    public static int wordCount(String s) {
        if (s == null || s.trim().isEmpty()) return 0;
        return s.trim().split("\\s+").length;
    }

    // ---------------- normalization ----------------
    private static final Map<Character, Character> FOLD = new HashMap<>();
    static {
        FOLD.put('\u0901', '\u0902');
    }

    public static List<String> normalizeWords(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        StringBuilder sb = new StringBuilder();
        for (char c : s.toLowerCase().toCharArray()) {
            if (c >= '\u0966' && c <= '\u096F') c = (char) ('0' + c - '\u0966'); // Devanagari digits
            if (FOLD.containsKey(c)) c = FOLD.get(c);
            if (c == '़') continue; // nukta sound-fold; halant KEPT (क्या=kya)
            if (Character.isLetterOrDigit(c) || c == 'ं' || c == '्' || c == 'ा' || c == 'ि'
                    || c == 'ी' || c == 'ु' || c == 'ू' || c == 'ृ' || c == 'े'
                    || c == 'ै' || c == 'ो' || c == 'ौ' || c == 'ः') {
                sb.append(c);
            } else {
                sb.append(' ');
            }
        }
        for (String w : sb.toString().trim().split("\\s+")) {
            if (w.isEmpty()) continue;
            out.add(canonical(w));
        }
        return out;
    }

    /** Canonical sound-key: Devanagari transliterated, Roman Hinglish and
     *  English names folded to the same key (एलियन=alien, एक्स=x). */
    static String canonical(String w) {
        boolean dev = false, urdu = false;
        for (char c : w.toCharArray()) {
            if (c >= '\u0900' && c <= '\u097F') dev = true;
            if (c >= '\u0600' && c <= '\u06FF') urdu = true;
        }
        String r = dev ? devanagariToRoman(w) : urdu ? urduToRoman(w) : w;
        r = romanFold(r);
        String num = numberKey(r);
        if (num != null) return num;
        switch (r) {
            case "x": return "eks";
            case "alien": return "eliyan";
            case "species": return "spisij";
            case "oggy": case "ogi": case "oji": return "ogi";
            case "subscribe": return "sabskraib";
            case "channel": return "chainal";
            case "yeh": return "ye";
            case "atomic": return "etomik";
            case "atomics": return "etomiks";
            case "mein": case "main": return "men";
            case "gayi": case "gai": case "gyi": return "gai";
            case "thi": case "thee": return "thi";
            case "hosh": case "hos": return "hos";
            case "hain": case "hai": case "he": return "hai";
            case "nahin": case "nahi": case "nhi": return "nahi";
            case "kya": case "kia": return "kya";
            case "kyun": case "kyu": case "kyon": return "kyun";
            case "aur": case "or": return "aur";
            case "bhi": case "bi": return "bhi";
            case "tha": case "thaa": return "tha";
            case "gaya": case "gya": return "gaya";
            case "raha": case "rha": return "raha";
            case "kar": case "kr": return "kar";
            case "video": return "widio";
            default: return r;
        }
    }

    /** Numbers: digit, Hindi word and English word all -> same key
     *  (15 = पंद्रह/pandrah = fifteen). Bilal v29. */
    static String numberKey(String r) {
        if (r.matches("[0-9]+")) {
            try { return "#" + Integer.parseInt(r); } catch (Exception e) { return "#" + r; }
        }
        switch (r) {
            case "shunya": case "zero": return "#0";
            case "ek": case "one": return "#1";
            case "do": case "two": return "#2";
            case "teen": case "tin": case "three": return "#3";
            case "char": case "chaar": case "four": return "#4";
            case "panch": case "paanch": case "five": return "#5";
            case "chhah": case "chhe": case "six": return "#6";
            case "saat": case "seven": return "#7";
            case "aath": case "eight": return "#8";
            case "nau": case "nine": return "#9";
            case "das": case "ten": return "#10";
            case "gyarah": case "eleven": return "#11";
            case "barah": case "twelve": return "#12";
            case "terah": case "thirteen": return "#13";
            case "chaudah": case "fourteen": return "#14";
            case "pandrah": case "pandra": case "pandara": case "fifteen": return "#15";
            case "solah": case "sixteen": return "#16";
            case "satrah": case "seventeen": return "#17";
            case "atharah": case "eighteen": return "#18";
            case "unnis": case "nineteen": return "#19";
            case "bees": case "bis": case "twenty": return "#20";
            case "ikkis": return "#21"; case "bais": return "#22";
            case "teis": return "#23"; case "chaubis": return "#24";
            case "pachis": case "pachchis": return "#25";
            case "chhabis": return "#26"; case "sattais": return "#27";
            case "atthais": return "#28"; case "untis": return "#29";
            case "tees": case "tis": case "thirty": return "#30";
            case "chalis": case "forty": return "#40";
            case "pachas": case "fifty": return "#50";
            case "saath": case "sixty": return "#60";
            case "sattar": case "seventy": return "#70";
            case "assi": case "eighty": return "#80";
            case "nabbe": case "ninety": return "#90";
            case "sau": case "hundred": return "#100";
            case "hazar": case "hazaar": case "thousand": return "#1000";
            default: return null;
        }
    }
    private static String devanagariToRoman(String w) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            String cons = consonant(c);
            if (cons != null) {
                out.append(cons);
                char next = i + 1 < w.length() ? w.charAt(i + 1) : 0;
                if (next == '\u094D') { i++; /* halant: no vowel */ }
                else if (matra(next) != null) { out.append(matra(next)); i++; }
                else if (i + 1 < w.length()) out.append('a');
                continue;
            }
            String v = vowel(c);
            if (v != null) { out.append(v); continue; }
            String m = matra(c);
            if (m != null) { out.append(m); continue; }
            if (c == '\u0902' || c == '\u0901') { out.append('n'); continue; }
            if (c == '\u0903') { out.append('h'); continue; }
            if (c < 128) out.append(c);
        }
        return out.toString();
    }
    private static String consonant(char c) {
        switch (c) {
            case '\u0915': return "k"; case '\u0916': return "kh";
            case '\u0917': return "g"; case '\u0918': return "gh";
            case '\u0919': return "ng"; case '\u091A': return "ch";
            case '\u091B': return "chh"; case '\u091C': return "j";
            case '\u091D': return "jh"; case '\u091E': return "ny";
            case '\u091F': return "t"; case '\u0920': return "th";
            case '\u0921': return "d"; case '\u0922': return "dh";
            case '\u0923': return "n"; case '\u0924': return "t";
            case '\u0925': return "th"; case '\u0926': return "d";
            case '\u0927': return "dh"; case '\u0928': return "n";
            case '\u092A': return "p"; case '\u092B': return "f";
            case '\u092C': return "b"; case '\u092D': return "bh";
            case '\u092E': return "m"; case '\u092F': return "y";
            case '\u0930': return "r"; case '\u0932': return "l";
            case '\u0935': return "w"; case '\u0936': return "sh";
            case '\u0937': return "sh"; case '\u0938': return "s";
            case '\u0939': return "h"; case '\u0958': return "k";
            case '\u0959': return "kh"; case '\u095A': return "g";
            case '\u095B': return "j"; case '\u095C': return "d";
            case '\u095D': return "dh"; case '\u095E': return "f";
            default: return null;
        }
    }
    private static String vowel(char c) {
        switch (c) {
            case '\u0905': return "a"; case '\u0906': return "aa";
            case '\u0907': return "i"; case '\u0908': return "ee";
            case '\u0909': return "u"; case '\u090A': return "oo";
            case '\u090F': return "e"; case '\u0910': return "ai";
            case '\u0913': return "o"; case '\u0914': return "au";
            default: return null;
        }
    }
    private static String matra(char c) {
        switch (c) {
            case '\u093E': return "aa"; case '\u093F': return "i";
            case '\u0940': return "ee"; case '\u0941': return "u";
            case '\u0942': return "oo"; case '\u0947': return "e";
            case '\u0948': return "ai"; case '\u094B': return "o";
            case '\u094C': return "au"; case '\u0943': return "ri";
            default: return null;
        }
    }
    /** Fuzzy word equality: exact, or 1 edit apart for longer words. */
    static boolean wordsMatch(String a, String b) {
        if (a.equals(b)) return true;
        String sa = skeleton(a), sb = skeleton(b);
        if (sa.length() >= 2 && sa.equals(sb)
                && a.charAt(0) == b.charAt(0)) return true;
        if (Math.min(a.length(), b.length()) < 5) return false;
        if (Math.abs(a.length() - b.length()) > 1) return false;
        int i = 0, j = 0, edits = 0;
        while (i < a.length() && j < b.length()) {
            if (a.charAt(i) == b.charAt(j)) { i++; j++; }
            else {
                if (++edits > 1) return false;
                if (a.length() > b.length()) i++;
                else if (b.length() > a.length()) j++;
                else { i++; j++; }
            }
        }
        return edits + (a.length() - i) + (b.length() - j) <= 1;
    }
    /** Urdu-script Hindi (Whisper output) -> roman sound key. Urdu
     *  spelling drops most short vowels, so skeleton matching below
     *  compares consonant frames too (ghar == ghr). */
    static String urduToRoman(String w) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            // word-initial vowel pairs: او = o (اوگی = ogi), ای = e
            if (i == 0 && c == '\u0627' && i + 1 < w.length()
                    && w.charAt(i + 1) == '\u0648') { out.append("o"); i++; continue; }
            if (i == 0 && c == '\u0627' && i + 1 < w.length()
                    && (w.charAt(i + 1) == '\u06CC' || w.charAt(i + 1) == '\u064A')) {
                out.append("e"); i++; continue;
            }
            switch (c) {
                case '\u0627': case '\u0622': out.append(i == 0 ? "a" : "aa"); break;
                case '\u0628': out.append("b"); break;
                case '\u067E': out.append("p"); break;
                case '\u062A': case '\u0679': case '\u0637': out.append("t"); break;
                case '\u062B': case '\u0633': case '\u0635': out.append("s"); break;
                case '\u062C': out.append("j"); break;
                case '\u0686': out.append("ch"); break;
                case '\u062D': case '\u06C1': case '\u06BE': out.append("h"); break;
                case '\u062E': out.append("kh"); break;
                case '\u062F': case '\u0688': out.append("d"); break;
                case '\u0630': case '\u0632': case '\u0636': case '\u0638': out.append("j"); break;
                case '\u0631': case '\u0691': out.append("r"); break;
                case '\u0634': out.append("sh"); break;
                case '\u0639': out.append("a"); break;
                case '\u063A': out.append("gh"); break;
                case '\u0641': out.append("f"); break;
                case '\u0642': case '\u06A9': case '\u0643': out.append("k"); break;
                case '\u06AF': out.append("g"); break;
                case '\u0644': out.append("l"); break;
                case '\u0645': out.append("m"); break;
                case '\u0646': case '\u06BA': out.append("n"); break;
                case '\u0648': out.append(i == 0 ? "w" : "o"); break;
                case '\u06CC': case '\u064A': out.append(i == 0 ? "y" : "i"); break;
                case '\u06D2': out.append("e"); break;
                case '\u0626': out.append("i"); break;
                case '\u0624': out.append("o"); break;
                case '\u0621': case '\u0640': break;
                default: if (c < 128) out.append(c); break;
            }
        }
        return out.toString();
    }
    /** Consonant skeleton: vowels removed (Urdu drops short vowels). */
    static String skeleton(String w) {
        return w.replaceAll("[aeiou]", "");
    }
    private static String romanFold(String w) {
        // only touch pure-roman words
        for (char c : w.toCharArray()) if (c > 127) return w;
        w = w.replace("ph", "f").replace("v", "w").replace("z", "j")
             .replace("aa", "a").replace("ee", "i").replace("oo", "u")
             .replace("kh", "k").replace("gh", "g").replace("chh", "ch")
             .replace("th", "t").replace("dh", "d").replace("bh", "b")
             .replace("sh", "s");
        return w;
    }


    // ---------------- Whisper language from the expected line ----------------
    private static final java.util.Set<String> HINGLISH_WORDS =
            new java.util.HashSet<>(java.util.Arrays.asList(
            "hai","hain","nahi","nahin","kya","kyun","kyu","kaise","kab","kahan",
            "aur","mera","meri","mere","tera","teri","uska","uski","iska","iski",
            "ye","yeh","wo","woh","kar","karke","karo","gaya","gayi","gaye",
            "raha","rahi","rahe","tha","thi","bhi","se","ka","ki","ke",
            "ko","ne","par","pe","mein","ab","phir","lekin","agar",
            "matlab","doston","dosto","dekho","suno","batao","hoga","hogi",
            "hua","hui","ho","hota","hoti","chahiye","wala","wali","wale",
            "bahut","bohot","zyada","sab","kuch","koi","ek","teen",
            "aaj","kal","jab","tab","isliye","kyunki","warna","sirf","bina",
            "saath","baad","pehle","andar","bahar","upar","neeche","ghar",
            "ladka","ladki","bhai","didi","mummy","papa","dadi","nani",
            "khel","khaana","khana","paani","pani","raat","subah","shaam",
            "accha","acha","theek","thik","galat","sahi","bada","badi",
            "chota","choti","naya","nayi","purana","pehla","dusra","teesra",
            "aaya","aayi","gaya","mila","mili","bola","boli","dekha","dekhi",
            "suna","suni","kiya","diya","liya","rakha","bana","bani","chal",
            "ruk","jao","aao","bolo","samjho","socho","jaano","maano"));
    private static final java.util.Set<String> ENGLISH_WORDS =
            new java.util.HashSet<>(java.util.Arrays.asList(
            "the","and","you","your","yours","this","that","with","for","have",
            "has","had","will","would","what","when","where","why","how","who",
            "they","them","their","there","here","hello","everyone","welcome",
            "back","today","tomorrow","yesterday","please","thank","thanks",
            "very","much","more","most","only","also","just","like","look",
            "watch","listen","friends","guys","video","channel","subscribe",
            "story","episode","secret","truth","never","always","every",
            "first","second","last","new","old","big","small","good","bad",
            "right","wrong","true","false","because","but","then","than",
            "into","from","about","after","before","over","under","again",
            "once","twice","can","could","should","must","may","might",
            "does","did","done","make","made","take","took","come","came",
            "goes","went","gone","see","saw","seen","know","knew","think",
            "thought","want","need","love","hate","feel","felt","find",
            "found","give","gave","tell","told","ask","asked","try","tried",
            "keep","kept","let","begin","began","show","showed","hear",
            "heard","play","played","run","ran","move","moved","live",
            "lived","bring","brought","happen","happened","write","wrote",
            "sit","sat","stand","stood","lose","lost","pay","paid","meet",
            "met","continue","continued","set","learn","learned","change",
            "changed","lead","led","understand","understood","speak","spoke",
            "allow","allowed","add","added","spend","spent","grow","grew",
            "open","opened","walk","walked","win","won","teach","taught",
            "offer","offered","remember","remembered","consider","appear",
            "appeared","buy","bought","wait","waited","serve","served",
            "die","died","send","sent","build","built","stay","stayed",
            "fall","fell","cut","reach","reached","kill","killed","remain",
            "remained","suggest","raise","pass","passed","sell","sold",
            "require","report","decide","decided","pull","pulled"));
    /** Whisper language for the expected line: "hi" for Hindi (any
     *  Devanagari/Urdu script) and Hinglish (Roman Hindi words),
     *  "en" only for a clearly English Roman line. Default is "hi",
     *  never "auto"/"en": Bilal's lines are Hindi/Hinglish, and
     *  auto-detect on short Hindi lines produced garbage. */
    public static String whisperLanguage(String expectedLine) {
        if (expectedLine == null || expectedLine.trim().isEmpty()) return "hi";
        for (char c : expectedLine.toCharArray()) {
            if (c >= '\u0900' && c <= '\u097F') return "hi"; // Devanagari
            if (c >= '\u0600' && c <= '\u06FF') return "hi"; // Urdu script Hindi
        }
        int hindi = 0, english = 0;
        for (String raw : expectedLine.toLowerCase().split("[^a-z]+")) {
            if (raw.isEmpty()) continue;
            if (HINGLISH_WORDS.contains(raw)) hindi++;
            else if (ENGLISH_WORDS.contains(raw)) english++;
        }
        if (hindi > 0) return "hi";
        if (english >= 1) return "en";
        return "hi"; // no signal: Hindi default, never auto/en
    }

    // ---------------- matching ----------------
    public static final class Match {
        public int matched;
        public int total;
        public boolean endReached;
        public boolean pass;
        public double similarity; // 0..1 fuzzy
        public int percent;       // similarity as %
    }
    /** Both texts -> one script (Roman), punctuation/case stripped. */
    public static String normalizeRoman(String s){
        StringBuilder sb=new StringBuilder();
        for(String w:normalizeWords(s)){ if(sb.length()>0)sb.append(' '); sb.append(w); }
        return sb.toString();
    }
    static double wordSimilarity(String a,String b){
        if(wordsMatch(a,b)) return 1.0;
        int la=a.length(),lb=b.length();
        if(la==0||lb==0) return 0;
        int[][] d=new int[la+1][lb+1];
        for(int i=0;i<=la;i++)d[i][0]=i;
        for(int j=0;j<=lb;j++)d[0][j]=j;
        for(int i=1;i<=la;i++)for(int j=1;j<=lb;j++)
            d[i][j]=Math.min(Math.min(d[i-1][j]+1,d[i][j-1]+1),
                    d[i-1][j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1));
        double sim=1.0-(double)d[la][lb]/Math.max(la,lb);
        return sim<0.5?0:sim;
    }

    /** Bilal v29: fuzzy majority match, >50% + end reached = correct. Both sides
     *  normalized to Roman first (Devanagari/Urdu/Roman/Hinglish). */
    public static Match match(String line, String heard) {
        Match m = new Match();
        List<String> want = normalizeWords(line);
        List<String> got = normalizeWords(heard);
        m.total = want.size();
        if (m.total == 0 || got.isEmpty()) { m.pass = false; return m; }
        // fuzzy alignment DP with partial credit per word
        int n=want.size(), g=got.size();
        double[][] dp=new double[n+1][g+1];
        for(int i=n-1;i>=0;i--)for(int j=g-1;j>=0;j--){
            double take=wordSimilarity(want.get(i),got.get(j))+dp[i+1][j+1];
            dp[i][j]=Math.max(take,Math.max(dp[i+1][j],dp[i][j+1]));
        }
        double score=dp[0][0];
        m.matched=(int)Math.round(score);
        int denom=Math.max(n,Math.min(g,n+2));
        m.similarity=score/denom;
        m.percent=(int)Math.round(m.similarity*100);
        int tailFrom = Math.max(0, got.size() - 4);
        for (int i = Math.max(0, want.size() - 2); i < want.size(); i++)
            for (int j = tailFrom; j < got.size(); j++)
                if (wordsMatch(want.get(i), got.get(j))
                        || wordSimilarity(want.get(i), got.get(j)) >= 0.5)
                    m.endReached = true;
        // Bilal v29 majority rule: most words matched + line end
        // reached = correct. Half line (no end) and wholly wrong
        // sentence fail. Supersedes the v24 80% rule.
        m.pass = m.similarity > 0.50 && m.endReached;
        return m;
    }

    private static int lcs(List<String> a, List<String> b) {
        int[][] dp = new int[a.size() + 1][b.size() + 1];
        for (int i = a.size() - 1; i >= 0; i--) {
            for (int j = b.size() - 1; j >= 0; j--) {
                dp[i][j] = wordsMatch(a.get(i), b.get(j))
                        ? dp[i + 1][j + 1] + 1
                        : Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }
        return dp[0][0];
    }

    // ---------------- v3: dictionary-aware match + feedback ----------------
    public static final class Feedback {
        public List<String> matchedWords=new ArrayList<>();
        public List<String> missedWords=new ArrayList<>();
    }
    /** dict: word -> heardAs list. Heard word counts as the dictionary word. */
    public static Match matchDict(String line,String heard,Map<String,List<String>> dict){
        if(dict==null||dict.isEmpty()) return match(line,heard);
        List<String> got=normalizeWords(heard);
        // map heard-as forms back to the taught word
        Map<String,String> back=new HashMap<>();
        for(Map.Entry<String,List<String>> e:dict.entrySet()){
            List<String> w=normalizeWords(e.getKey());
            if(w.isEmpty()) continue;
            for(String h:e.getValue()){
                for(String hw:normalizeWords(h)) back.put(hw,w.get(0));
            }
        }
        StringBuilder sb=new StringBuilder();
        for(String g:got) sb.append(back.containsKey(g)?back.get(g):g).append(' ');
        return match(line,sb.toString());
    }
    public static Feedback feedback(String line,String heard){
        Feedback f=new Feedback();
        List<String> wantRaw=new ArrayList<>();
        for(String w:line.trim().split("\\s+")) if(!w.isEmpty()) wantRaw.add(w);
        List<String> want=normalizeWords(line);
        List<String> got=normalizeWords(heard);
        // LCS alignment to mark matched positions
        int n=want.size(),m=got.size();
        int[][] dp=new int[n+1][m+1];
        for(int i=n-1;i>=0;i--)for(int j=m-1;j>=0;j--)
            dp[i][j]=wordsMatch(want.get(i),got.get(j))?dp[i+1][j+1]+1:Math.max(dp[i+1][j],dp[i][j+1]);
        boolean[] hit=new boolean[n];
        int i=0,j=0;
        while(i<n&&j<m){
            if(wordsMatch(want.get(i),got.get(j))){hit[i]=true;i++;j++;}
            else if(dp[i+1][j]>=dp[i][j+1]) i++; else j++;
        }
        for(int k=0;k<n;k++){
            String raw=k<wantRaw.size()?wantRaw.get(k):want.get(k);
            if(hit[k]) f.matchedWords.add(raw); else f.missedWords.add(raw);
        }
        return f;
    }
    /** gap kind after line idx: 0 sentence, 1 clause, 2 mid */
    public static int gapKind(String line){
        String t=line.trim(); if(t.isEmpty()) return 2;
        char c=t.charAt(t.length()-1);
        if(c=='.'||c=='।'||c=='!'||c=='?') return 0;
        if(c==','||c==';'||c==':') return 1;
        return 2;
    }
    // ---------------- mistake scan ----------------
    public static List<String> mistakeScan(String script){
        List<String> out=new ArrayList<>();
        if(script==null) return out;
        if(script.matches("(?s).*\\d.*")) out.add("अंक (नंबर) हैं — बोलने में शब्द लिखो, जैसे 15 की जगह पंद्रह।");
        if(script.contains("[")||script.contains("]")||script.contains("("))
            out.add("ब्रैकेट वाले नोट हैं — ये बोले नहीं जाएँगे, हटा दो।");
        if(script.contains("http")||script.contains("www.")||script.contains(".com"))
            out.add("लिंक है — लिंक बोलना नहीं है, हटा दो।");
        if(script.matches("(?s).*\\d{1,2}:\\d{2}.*")) out.add("टाइमस्टैम्प जैसा नंबर है — जाँच लो।");
        String[] words=script.trim().split("\\s+");
        for(int i=1;i<words.length;i++){
            String a=words[i-1].toLowerCase(),b=words[i].toLowerCase();
            if(!a.isEmpty()&&a.equals(b)){ out.add("एक ही शब्द दो बार आया है: "+words[i]); break; }
        }
        for(String sent:script.split("[।.!?]")){
            if(wordCount(sent)>35) { out.add("एक वाक्य बहुत लंबा है, बीच में साँस की जगह नहीं है। कॉमा लगाओ।"); break; }
        }
        if(script.matches("(?s).*(?i)(speaker|narrator|voice ?over)\\s*:.*"))
            out.add("स्पीकर का नाम लिखा है — वो बोलना नहीं है।");
        return out;
    }
    private static final String[] HINDI_NUM={"शून्य","एक","दो","तीन","चार","पाँच","छह","सात","आठ","नौ","दस","ग्यारह","बारह","तेरह","चौदह","पंद्रह","सोलह","सत्रह","अठारह","उन्नीस","बीस","इक्कीस","बाईस","तेईस","चौबीस","पच्चीस","छब्बीस","सत्ताईस","अट्ठाईस","उनतीस","तीस","इकतीस","बत्तीस","तैंतीस","चौंतीस","पैंतीस","छत्तीस","सैंतीस","अड़तीस","उनतालीस","चालीस","इकतालीस","बयालीस","तैंतालीस","चवालीस","पैंतालीस","छियालीस","सैंतालीस","अड़तालीस","उनचास","पचास","इक्यावन","बावन","तिरपन","चौवन","पचपन","छप्पन","सत्तावन","अट्ठावन","उनसठ","साठ","इकसठ","बासठ","तिरसठ","चौंसठ","पैंसठ","छियासठ","सड़सठ","अड़सठ","उनहत्तर","सत्तर","इकहत्तर","बहत्तर","तिहत्तर","चौहत्तर","पचहत्तर","छिहत्तर","सतहत्तर","अठहत्तर","उनासी","अस्सी","इक्यासी","बयासी","तिरासी","चौरासी","पचासी","छियासी","सत्तासी","अट्ठासी","नवासी","नब्बे","इक्यानवे","बानवे","तिरानवे","चौरानवे","पचानवे","छियानवे","सत्तानवे","अट्ठानवे","निन्यानवे"};
    public static String hindiNumber(long n){
        if(n<0) return "माइनस "+hindiNumber(-n);
        if(n<100) return HINDI_NUM[(int)n];
        if(n<1000) return HINDI_NUM[(int)(n/100)]+" सौ"+(n%100>0?" "+HINDI_NUM[(int)(n%100)]:"");
        if(n<100000) return hindiNumber(n/1000)+" हज़ार"+(n%1000>0?" "+hindiNumber(n%1000):"");
        if(n<10000000) return hindiNumber(n/100000)+" लाख"+(n%100000>0?" "+hindiNumber(n%100000):"");
        return hindiNumber(n/10000000)+" करोड़"+(n%10000000>0?" "+hindiNumber(n%10000000):"");
    }
    /** Replace digit numbers with Hindi number-words (Devanagari). */
    public static String fixNumbers(String script){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\d[\\d,]*").matcher(script);
        StringBuffer sb=new StringBuffer();
        while(m.find()){
            String num=m.group().replace(",","");
            String rep;
            try{ rep=hindiNumber(Long.parseLong(num)); }catch(Exception e){ rep=m.group(); }
            m.appendReplacement(sb,java.util.regex.Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return sb.toString();
    }
    public static String safeCleanup(String script){
        String s=script;
        s=s.replaceAll("\\[[^\\]]*\\]"," ");
        s=s.replaceAll("\\([^)]*\\)"," ");
        s=s.replaceAll("https?://\\S+"," ");
        s=s.replaceAll("\\s+"," ").trim();
        // remove doubled words
        String[] w=s.split(" ");
        StringBuilder sb=new StringBuilder(); String prev="";
        for(String word:w){
            if(word.equalsIgnoreCase(prev)) continue;
            if(sb.length()>0) sb.append(' ');
            sb.append(word); prev=word;
        }
        return sb.toString();
    }
    // ---------------- director helpers ----------------
    public static List<String> hardWords(String script){
        List<String> out=new ArrayList<>();
        for(String w:script.trim().split("\\s+")){
            String clean=w.replaceAll("[।.,!?;:\"']","");
            if(clean.length()>=9 && !out.contains(clean)) out.add(clean);
            if(out.size()>=8) break;
        }
        return out;
    }
    public static int estSeconds(String script){
        // ~190 words per minute narration pace
        return Math.max(1,(int)Math.round(wordCount(script)*60.0/190.0));
    }
    public static String deliveryTag(int idx,int total,String line){
        if(idx==0) return "हुक — तेज़ और साफ़, पहले तीन सेकंड में पकड़ो";
        if(idx==total-1) return "आख़िरी लाइन — धीरे, वज़न के साथ, लूप के लिए";
        if(line.contains("?")) return "सवाल — आवाज़ थोड़ी उठाओ";
        if(line.contains("!")) return "ज़ोर — एनर्जी बढ़ाओ";
        if(idx==total-2) return "पेऑफ़ — जवाब यहाँ दो, फिर सी टी ए";
        return "सामान्य — एक फ्लो में, बिना रुके";
    }
}
