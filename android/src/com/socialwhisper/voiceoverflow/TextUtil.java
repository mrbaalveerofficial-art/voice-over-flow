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
        if (word == null || word.isEmpty()) return false;
        int end = word.length() - 1;
        while (end > 0 && "\"')]}”’".indexOf(word.charAt(end)) >= 0) end--;
        char c = word.charAt(end);
        return c == '.' || c == '।' || c == '॥' || c == '!' || c == '?'
                || c == '۔' || c == '؟';
    }
    private static boolean isBoundary(String word) {
        if (word == null || word.isEmpty()) return false;
        int end = word.length() - 1;
        while (end > 0 && "\"')]}”’".indexOf(word.charAt(end)) >= 0) end--;
        char c = word.charAt(end);
        return c == '.' || c == '।' || c == '॥' || c == ',' || c == ';' || c == ':'
                || c == '!' || c == '?' || c == '…' || c == '—'
                || c == '۔' || c == '؟' || c == '،' || c == '؛';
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

    private static char foldDigit(char c) {
        if (c >= '\u0966' && c <= '\u096F') return (char) ('0' + c - '\u0966'); // Devanagari digits
        if (c >= '\u0660' && c <= '\u0669') return (char) ('0' + c - '\u0660'); // Arabic-Indic digits
        if (c >= '\u06F0' && c <= '\u06F9') return (char) ('0' + c - '\u06F0'); // Extended Arabic-Indic (Urdu)
        return c;
    }

    private static boolean isDevanagariMark(char c) {
        return c == 'ं' || c == '्' || c == 'ा' || c == 'ि'
                || c == 'ी' || c == 'ु' || c == 'ू' || c == 'ृ' || c == 'े'
                || c == 'ै' || c == 'ो' || c == 'ौ' || c == 'ः'
                || c == '\u0945' || c == '\u0949' || c == '\u0946' || c == '\u094A'
                || c == '\u0962' || c == '\u0963';
    }

    private static boolean isSilentJoinOrDiacritic(char c) {
        return c == '़' || c == '\u200C' || c == '\u200D'
                || (c >= '\u064B' && c <= '\u065F') || c == '\u0670';
    }

    private static final java.util.regex.Pattern NOISE_TAGS = java.util.regex.Pattern.compile(
            "(?i)(\\[\\s*(music|silence|blank_audio|applause|laughter|noise|sound|inaudible|संगीत|मौन|शोर)\\s*\\]"
                    + "|\\(\\s*(music|silence|blank_audio|applause|laughter|noise|sound|inaudible|संगीत|मौन|शोर)\\s*\\)"
                    + "|[♪♫]+)");

    public static List<String> normalizeWords(String s) {
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        String cleaned = NOISE_TAGS.matcher(s).replaceAll(" ");
        StringBuilder sb = new StringBuilder();
        for (char c : cleaned.toLowerCase(java.util.Locale.ROOT).toCharArray()) {
            c = foldDigit(c);
            if (FOLD.containsKey(c)) c = FOLD.get(c);
            if (isSilentJoinOrDiacritic(c)) continue; // keep words intact (no splitting on ZWJ/nukta/harakat)
            if (Character.isLetterOrDigit(c) || isDevanagariMark(c)) {
                sb.append(c);
            } else {
                sb.append(' ');
            }
        }
        String trimmed = sb.toString().trim();
        if (trimmed.isEmpty()) return out;
        for (String w : trimmed.split("\\s+")) {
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
        String raw = dev ? devanagariToRoman(w) : urdu ? urduToRoman(w) : w;
        // Distinguish Hindi "साथ" (with/together) from "साठ" (60) BEFORE numberKey().
        if (dev && "saath".equals(raw)) {
            if (w.indexOf('ठ') >= 0) return "#60";
            return "sath";
        }
        // Check exact numbers & pre-fold aliases BEFORE romanFold so cases like
        // fifteen, zero, three, seven, eight, saat, thi/tha/video stay reachable.
        String num = numberKey(raw);
        if (num != null) return num;
        // Urdu script "میں" transliterates to "min", "ہیں" -> "hin", etc.; guard behind `urdu`
        // so English words like "min", "hin", "pr", "hr", "sb" are never disturbed.
        if (urdu) {
            switch (raw) {
                case "min": return "men";
                case "hin": return "hai";
                case "wh": return "wo";
                case "yh": return "ye";
                case "ge": return "gaye";
                case "hmin": return "hamen";
                case "tmhin": case "tmahin": return "tumhen";
                case "anhin": return "unhen";
                case "inhin": return "inhen";
                case "kch": case "kchh": return "kuch";
                case "sb": return "sab";
                case "gr": return "gar";
                case "fr": return "fir";
                case "tb": return "tab";
                case "jb": return "jab";
                case "pr": return "par";
                case "hr": return "har";
                case "hm": return "ham";
                case "tm": return "tum";
                case "as": return "is";
                case "shih": return "sahi";
                case "sroa": return "suru";
                case "pndrh": return "#15";
                default: break;
            }
        }
        switch (raw) {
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
            case "hun": case "hon": case "hoon": return "hun";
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
            case "voice": case "wais": case "waais": case "wois": return "wais";
            case "over": case "owar": case "ower": return "owar";
            case "flow": case "flo": return "flo";
            case "app": case "aip": case "aep": return "ap";
            case "recording": case "rikording": case "rekording": return "rikording";
            case "studio": case "studiyo": case "istudiyo": return "studio";
            case "namaste": case "namste": return "namaste";
            case "dosto": case "doston": case "dostoon": return "dosto";
            case "clown": case "claun": case "klaun": case "klon": case "klawn": case "klaon": return "klon";
            case "audience": case "odiyans": case "odiyens": case "aadiyans": case "adiyans": case "audiens": case "adins": return "odiyans";
            case "cheez": case "chiz": case "chij": case "cheese": case "cheej": return "chij";
            case "pata": case "pta": case "ptaa": return "pata";
            case "zombozo": case "jombojo": case "zombojo": case "zonbozo": case "jombozo": return "jombojo";
            case "ye": case "yh": case "yah": return "ye";
            case "ham": case "hm": case "hum": return "ham";
            case "tum": case "tm": return "tum";
            case "nmst": case "nmste": return "namaste";
            default: break;
        }
        String r = romanFold(raw);
        switch (r) {
            case "x": return "eks";
            case "eliyan": return "eliyan";
            case "oggy": case "ogi": case "oji": return "ogi";
            case "sabskraib": return "sabskraib";
            case "chainal": return "chainal";
            case "yeh": case "ye": case "yh": case "yah": return "ye";
            case "mein": case "main": return "men";
            case "gayi": case "gai": case "gyi": return "gai";
            case "hosh": case "hos": return "hos";
            case "hain": case "hai": case "he": return "hai";
            case "hun": case "hon": return "hun";
            case "nahin": case "nahi": case "nhi": return "nahi";
            case "kya": case "kia": return "kya";
            case "kyun": case "kyu": case "kyon": return "kyun";
            case "aur": case "or": return "aur";
            case "bhi": case "bi": return "bhi";
            case "gaya": case "gya": return "gaya";
            case "raha": case "rha": return "raha";
            case "kar": case "kr": case "kro": return "kar";
            case "wideo": case "widio": case "widiyo": case "widion": return "widio";
            case "wais": case "wois": case "woise": return "wais";
            case "owar": case "ower": return "owar";
            case "flo": return "flo";
            case "ap": case "aip": case "aep": return "ap";
            case "rikording": case "rekording": return "rikording";
            case "studio": case "studiyo": return "studio";
            case "namaste": case "namste": case "nmst": case "nmste": return "namaste";
            case "dosto": case "doston": return "dosto";
            case "klon": case "klonh": case "klaon": return "klon";
            case "odiyans": case "odiyens": case "odiens": case "adiyans": case "adins": return "odiyans";
            case "chij": case "chis": return "chij";
            case "jombojo": case "jonbojo": return "jombojo";
            case "apan": case "apne": case "apni": return "apne";
            case "achcha": case "accha": case "acha": return "acha";
            case "ham": case "hm": return "ham";
            case "tum": case "tm": return "tum";
            case "wh": case "woh": case "wo": return "wo";
            case "saat": return "#7";
            case "saath": case "sath": return "sath";
            case "hin": return "hai";
            case "gia": return "gaya";
            case "gie": case "gaye": case "gae": return "gaye";
            case "hoie": case "hoe": case "hue": return "hue";
            case "hoi": case "hui": return "hui";
            case "hoa": case "hua": return "hua";
            case "dia": case "diya": return "diya";
            case "lia": case "liya": return "liya";
            case "nia": case "naya": return "naya";
            case "mire": case "mie": case "mere": return "mere";
            case "tire": case "tere": return "tere";
            case "diko": case "deko": return "deko";
            case "kmat": case "kmt": case "kamate": case "kamat": return "kamat";
            case "kais": case "kaise": case "kese": case "kise": return "kese";
            case "jais": case "jaise": case "jese": case "jise": return "jese";
            case "pais": case "paise": case "pese": case "pise": return "pese";
            case "waise": case "wese": case "wise": return "wese";
            case "ais": case "aise": case "ese": return "ese";
            case "jrori": case "jaruri": case "zaruri": return "jaruri";
            case "jndgi": case "jindagi": case "zindagi": return "jindagi";
            case "kion": return "kyun";
            case "kionk": case "kyonki": case "kyunki": return "kyunki";
            case "sroa": case "suru": return "suru";
            case "pndrh": return "#15";
            case "share": case "seyr": case "seyar": case "seiar": case "sher": return "share";
            case "folo": return "folo";
            default: return r;
        }
    }

    /** Readable display transcript: when Whisper returns phonetic Urdu script for a
     *  non-Urdu line, show clean Romanized phonetics so Hindi/English readers can read it. */
    public static String toReadableHeard(String heard, String expectedLine) {
        if (heard == null || heard.trim().isEmpty()) return "";
        boolean expectedUrdu = false;
        if (expectedLine != null) {
            for (char c : expectedLine.toCharArray()) {
                if (c >= '\u0600' && c <= '\u06FF') { expectedUrdu = true; break; }
            }
        }
        boolean heardUrdu = false;
        for (char c : heard.toCharArray()) {
            if (c >= '\u0600' && c <= '\u06FF') { heardUrdu = true; break; }
        }
        if (!expectedUrdu && heardUrdu) {
            StringBuilder sb = new StringBuilder();
            for (String raw : heard.trim().split("\\s+")) {
                String clean = stripDisplayPunct(raw);
                if (clean.isEmpty()) continue;
                boolean tokenUrdu = false;
                for (char ch : clean.toCharArray()) {
                    if (ch >= '\u0600' && ch <= '\u06FF') { tokenUrdu = true; break; }
                }
                String rom = tokenUrdu ? urduToRoman(clean) : clean.toLowerCase(java.util.Locale.ROOT);
                rom = rom.replaceAll("[^a-zA-Z0-9#]", "");
                if (rom.isEmpty()) continue;
                if (sb.length() > 0) sb.append(' ');
                sb.append(rom);
            }
            return sb.length() > 0 ? sb.toString() : heard.trim();
        }
        return heard.trim();
    }

    /** Numbers: digit, Hindi word and English word all -> same key
     *  (15 = पंद्रह/pandrah = fifteen). Bilal v29. */
    static String numberKey(String r) {
        if (r == null || r.isEmpty()) return null;
        if (r.matches("[0-9]+")) {
            try { return "#" + Long.parseLong(r); } catch (Exception e) { return "#" + r; }
        }
        switch (r) {
            case "shunya": case "shoony": case "shoonya": case "shuny": case "zero": return "#0";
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
            case "chhabis": case "chhabbis": return "#26"; case "sattais": return "#27";
            case "atthais": return "#28"; case "untis": return "#29";
            case "tees": case "tis": case "thirty": return "#30";
            case "chalis": case "chaalis": case "forty": return "#40";
            case "pachas": case "pachaas": case "fifty": return "#50";
            case "sixty": return "#60";
            case "sattar": case "seventy": return "#70";
            case "assi": case "eighty": return "#80";
            case "nabbe": case "ninety": return "#90";
            case "sau": case "hundred": return "#100";
            case "hazar": case "hazaar": case "hajaar": case "thousand": return "#1000";
            case "lakh": case "laakh": return "#100000";
            case "karod": case "crore": return "#10000000";
            case "million": return "#1000000";
            case "billion": return "#1000000000";
            default: return null;
        }
    }
    private static String devanagariToRoman(String w) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            // Common conjunct ज्ञ -> gy
            if (c == '\u091C' && i + 2 < w.length()
                    && w.charAt(i + 1) == '\u094D' && w.charAt(i + 2) == '\u091E') {
                out.append("gy");
                i += 2;
                char next = i + 1 < w.length() ? w.charAt(i + 1) : 0;
                if (next == '\u094D') { i++; }
                else if (matra(next) != null) { out.append(matra(next)); i++; }
                else if (i + 1 < w.length()) out.append('a');
                continue;
            }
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
            if (c == '\u0950') { out.append("om"); continue; }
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
            case '\u0930': return "r"; case '\u0932': case '\u0933': return "l";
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
            case '\u0905': case '\u0972': return "a"; case '\u0906': return "aa";
            case '\u0907': return "i"; case '\u0908': return "ee";
            case '\u0909': return "u"; case '\u090A': return "oo";
            case '\u090B': return "ri";
            case '\u090D': case '\u090E': case '\u090F': return "e"; case '\u0910': return "ai";
            case '\u0911': case '\u0912': case '\u0913': return "o"; case '\u0914': return "au";
            default: return null;
        }
    }
    private static String matra(char c) {
        switch (c) {
            case '\u093E': return "aa"; case '\u093F': return "i";
            case '\u0940': return "ee"; case '\u0941': return "u";
            case '\u0942': return "oo";
            case '\u0945': case '\u0946': case '\u0947': return "e";
            case '\u0948': return "ai";
            case '\u0949': case '\u094A': case '\u094B': return "o";
            case '\u094C': return "au"; case '\u0943': case '\u0962': case '\u0963': return "ri";
            default: return null;
        }
    }
    /** Fuzzy word equality: exact, or 1 edit apart for longer words.
     *  Numbers (#...) require exact equality so #2024 never matches #2025. */
    static boolean wordsMatch(String a, String b) {
        if (a.equals(b)) return true;
        if (a.startsWith("#") || b.startsWith("#")) return false;
        if (a.isEmpty() || b.isEmpty()) return false;
        String sa = skeleton(a), sb = skeleton(b);
        if (sa.length() >= 3 && sa.equals(sb)
                && a.charAt(0) == b.charAt(0)) return true;
        // Urdu drops short vowels, producing vowel-less 2-consonant tokens like "gr" (گھر)
        // vs "gar" (घर). Require one side to have zero vowels so English pairs like bat/but
        // or man/men never false-match.
        if (sa.length() == 2 && sa.equals(sb)
                && a.charAt(0) == b.charAt(0)
                && Math.max(a.length(), b.length()) <= 4
                && (a.equals(sa) || b.equals(sb))) return true;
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
    /** Urdu-script Hindi (Whisper output) -> roman sound key. */
    static String urduToRoman(String w) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (i == 0 && (c == '\u0627' || c == '\u0623') && i + 1 < w.length()
                    && w.charAt(i + 1) == '\u0648') { out.append("o"); i++; continue; }
            if (i == 0 && (c == '\u0627' || c == '\u0625') && i + 1 < w.length()
                    && (w.charAt(i + 1) == '\u06CC' || w.charAt(i + 1) == '\u064A')) {
                out.append("e"); i++; continue;
            }
            switch (c) {
                case '\u0627': case '\u0622': case '\u0623': case '\u0625': case '\u0671':
                    out.append(i == 0 ? "a" : "aa"); break;
                case '\u0628': out.append("b"); break;
                case '\u067E': out.append("p"); break;
                case '\u062A': case '\u0679': case '\u0637': case '\u0629': out.append("t"); break;
                case '\u062B': case '\u0633': case '\u0635': out.append("s"); break;
                case '\u062C': out.append("j"); break;
                case '\u0686': out.append("ch"); break;
                case '\u06BE': out.append("h"); break; // do-chashmi he = aspirate marker (bh, ph, kh, gh, chh)
                case '\u062D': case '\u06C1': case '\u06C3': case '\u06C0': {
                    // Real consonant h (e.g. بہت = bahut, پہلے = pehle, جارہاں = jarahan):
                    // insert dropped short 'a' after a consonant so romanFold doesn't turn bh->b or ph->f.
                    if (i > 0 && i < w.length() - 1 && out.length() > 0
                            && "aeiouh".indexOf(out.charAt(out.length() - 1)) < 0) {
                        out.append("ah");
                    } else {
                        out.append("h");
                    }
                    break;
                }
                case '\u062E': out.append("kh"); break;
                case '\u062F': case '\u0688': out.append("d"); break;
                case '\u0630': case '\u0632': case '\u0636': case '\u0638': case '\u0698': out.append("j"); break;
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
                case '\u06CC': case '\u064A': case '\u0649': out.append(i == 0 ? "y" : "i"); break;
                case '\u06D2': case '\u06D3': out.append("e"); break;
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
             .replace("qu", "kw").replace("ck", "k")
             .replace("aa", "a").replace("ee", "i").replace("oo", "u")
             .replace("au", "o").replace("aw", "o").replace("ow", "o")
             .replace("kh", "k").replace("gh", "g").replace("chh", "ch").replace("chch", "ch")
             .replace("th", "t").replace("dh", "d").replace("bh", "b")
             .replace("sh", "s");
        w = w.replaceAll("c(?=[eiy])", "s")
             .replaceAll("c(?!h)", "k")
             .replaceAll("([a-z])\\1+", "$1");
        if (w.length() >= 5 && w.endsWith("e") && !w.endsWith("ie")) {
            w = w.substring(0, w.length() - 1);
        }
        return w;
    }


    // ---------------- Whisper language from the expected line ----------------
    private static final java.util.Set<String> HINGLISH_WORDS =
            new java.util.HashSet<>(java.util.Arrays.asList(
            "hai","hain","nahi","nahin","kya","kyun","kyu","kaise","kab","kahan",
            "aur","mera","meri","mere","tera","teri","uska","uski","iska","iski",
            "ye","yeh","wo","woh","kar","karke","karo","gaya","gayi","gaye",
            "raha","rahi","rahe","tha","thi","bhi","se","ka","ki","ke",
            "ko","ne","pe","mein","ab","phir","lekin","agar",
            "matlab","doston","dosto","dekho","suno","batao","hoga","hogi",
            "hua","hui","ho","hota","hoti","chahiye","wala","wali","wale",
            "bahut","bohot","zyada","sab","kuch","koi","ek","teen",
            "aaj","kal","jab","isliye","kyunki","warna","sirf","bina",
            "saath","baad","pehle","andar","bahar","upar","neeche","ghar",
            "ladka","ladki","bhai","didi","mummy","papa","dadi","nani",
            "khel","khaana","khana","paani","pani","raat","subah","shaam",
            "accha","acha","theek","thik","galat","sahi","bada","badi",
            "chota","choti","naya","nayi","purana","pehla","dusra","teesra",
            "aaya","aayi","mila","mili","bola","boli","dekha","dekhi",
            "suna","suni","kiya","diya","liya","rakha","bana","bani","chal",
            "ruk","jao","aao","bolo","samjho","socho","jaano","maano",
            "dost","yaar","yar","apna","apni","apne","hamara","humara","tumhara",
            "aap","aapka","aapki","aapko","hum","ham","tum","hamen","tumhen",
            "unhen","inhen","log","logon","baat","cheez","kaam","naam","samay",
            "waqt","duniya","zindagi","paise","paisa","shuru","khatam","bilkul",
            "zaroor","shayad","wahi","yahi","waise","jaise","kitna","itna",
            "magar","hamesha","poora","pura","sara","saara","bas","sakta","sakti",
            "sakte","chuka","chuki","chuke","karega","karegi","karenge","honge",
            "rahega","rahegi","batane","sunne","dekhne","karne","hone","jane",
            "aane","lene","dene","lagta","lagti","lagte","bhai","behen"));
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
            "require","report","decide","decided","pull","pulled",
            "is","are","was","were","be","been","am","it","its","in","on","at",
            "to","of","as","by","we","us","our","my","me","he","she","his","her",
            "not","no","yes","go","one","two","three","four","five","if","so","or","an","a"));
    /** Whisper language for the expected line: "hi" for Hindi (any
     *  Devanagari/Urdu letters) and Hinglish (Roman Hindi majority),
     *  "en" for a clearly English Roman line. Default is "hi". */
    public static String whisperLanguage(String expectedLine) {
        if (expectedLine == null || expectedLine.trim().isEmpty()) return "hi";
        int devLetters = 0, urduLetters = 0, latinLetters = 0;
        for (char c : expectedLine.toCharArray()) {
            if (!Character.isLetter(c)) continue;
            if (c >= '\u0900' && c <= '\u097F') devLetters++;
            else if (c >= '\u0600' && c <= '\u06FF') urduLetters++;
            else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) latinLetters++;
        }
        if (devLetters > 0 && devLetters >= latinLetters / 3) return "hi";
        if (urduLetters > 0 && urduLetters >= latinLetters / 3) return "hi";
        int hindi = 0, english = 0;
        for (String raw : expectedLine.toLowerCase(java.util.Locale.ROOT).split("[^a-z]+")) {
            if (raw.isEmpty()) continue;
            if (HINGLISH_WORDS.contains(raw)) hindi++;
            else if (ENGLISH_WORDS.contains(raw)) english++;
        }
        if (english > hindi && english >= 1) return "en";
        if (hindi > 0) return "hi";
        if (english >= 1) return "en";
        return "hi"; // no signal: Hindi default, never auto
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
    private static int editDist(String a, String b) {
        int la=a.length(), lb=b.length();
        int[][] d=new int[la+1][lb+1];
        for(int i=0;i<=la;i++)d[i][0]=i;
        for(int j=0;j<=lb;j++)d[0][j]=j;
        for(int i=1;i<=la;i++)for(int j=1;j<=lb;j++)
            d[i][j]=Math.min(Math.min(d[i-1][j]+1,d[i][j-1]+1),
                    d[i-1][j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1));
        return d[la][lb];
    }
    static double wordSimilarity(String a,String b){
        if(wordsMatch(a,b)) return 1.0;
        if(a.startsWith("#")||b.startsWith("#")) return 0;
        int la=a.length(),lb=b.length();
        if(la==0||lb==0) return 0;
        if(Math.max(la,lb)<=2) return 0; // avoid ka==ki / do==go false 0.5 overlap
        int[][] d=new int[la+1][lb+1];
        for(int i=0;i<=la;i++)d[i][0]=i;
        for(int j=0;j<=lb;j++)d[0][j]=j;
        for(int i=1;i<=la;i++)for(int j=1;j<=lb;j++)
            d[i][j]=Math.min(Math.min(d[i-1][j]+1,d[i][j-1]+1),
                    d[i-1][j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1));
        double sim=1.0-(double)d[la][lb]/Math.max(la,lb);
        if(sim>=0.55) return sim;
        // Consonant-skeleton fallback for Hindi/Urdu words where Whisper alters vowels
        // plus one consonant (e.g. "kmat"/"kamat", "jrori"/"jaruri").
        String sa=skeleton(a), sb=skeleton(b);
        if(sa.length()>=3 && sb.length()>=3 && sa.charAt(0)==sb.charAt(0)
                && Math.abs(sa.length()-sb.length())<=1 && editDist(sa,sb)<=1) {
            return Math.max(sim, 0.72);
        }
        return 0;
    }

    // ---------- Remote hot-fix config (bounded, offline-safe defaults) ----------
    private static volatile double remotePassThreshold = 0.50;
    private static volatile double remoteNoEndPassThreshold = 0.72;
    private static volatile double remoteFillerPenalty = 0.35;
    private static volatile Map<String, List<String>> remoteAliases = java.util.Collections.emptyMap();

    public static void setRemoteMatchingConfig(double passWithEnd, double passNoEnd,
                                               double fillerPenalty,
                                               Map<String, List<String>> extraAliases) {
        if (Double.isFinite(passWithEnd))
            remotePassThreshold = Math.max(0.35, Math.min(0.75, passWithEnd));
        if (Double.isFinite(passNoEnd))
            remoteNoEndPassThreshold = Math.max(0.50, Math.min(0.90, passNoEnd));
        if (Double.isFinite(fillerPenalty))
            remoteFillerPenalty = Math.max(0.0, Math.min(1.0, fillerPenalty));
        if (extraAliases != null)
            remoteAliases = new java.util.HashMap<>(extraAliases);
    }
    public static double passThreshold() { return remotePassThreshold; }
    public static double noEndPassThreshold() { return remoteNoEndPassThreshold; }
    public static double fillerPenalty() { return remoteFillerPenalty; }
    public static int remoteAliasCount() { return remoteAliases.size(); }

    /** Bilal v29: fuzzy majority match, >50% + end reached = correct. Both sides
     *  normalized to Roman first (Devanagari/Urdu/Roman/Hinglish). */
    public static Match match(String line, String heard) {
        Match m = new Match();
        List<String> want = normalizeWords(line);
        List<String> got = normalizeWords(heard);
        m.total = want.size();
        if (m.total == 0 || got.isEmpty()) { m.pass = false; return m; }
        // Fuzzy alignment DP with partial credit per word, plus 2->1 and 1->2 merge/split handling.
        int n=want.size(), g=got.size();
        double[][] dp=new double[n+1][g+1];
        for(int i=n-1;i>=0;i--)for(int j=g-1;j>=0;j--){
            double take=wordSimilarity(want.get(i),got.get(j))+dp[i+1][j+1];
            // 2 expected words merged into 1 heard token (e.g. "जारहा" / "पताही" / "نہیںہے")
            if(i+1<n && !want.get(i).startsWith("#") && !want.get(i+1).startsWith("#")
                    && !got.get(j).startsWith("#") && got.get(j).length()>=4){
                double ms=wordSimilarity(want.get(i)+want.get(i+1),got.get(j));
                if(ms>=0.72) take=Math.max(take,2.0*ms+dp[i+2][j+1]);
            }
            // 1 expected word split into 2 heard tokens (e.g. "जोम्बो जो" / "ओडि यंस")
            if(j+1<g && !want.get(i).startsWith("#") && !got.get(j).startsWith("#")
                    && !got.get(j+1).startsWith("#") && want.get(i).length()>=4){
                double ms=wordSimilarity(want.get(i),got.get(j)+got.get(j+1));
                if(ms>=0.72) take=Math.max(take,ms+dp[i+1][j+2]);
            }
            dp[i][j]=Math.max(take,Math.max(dp[i+1][j],dp[i][j+1]));
        }
        double score=dp[0][0];
        m.matched=Math.min(n,(int)Math.round(score));
        // Don't unfairly fail an accurate line if Whisper hallucinates 1-2 extra filler words.
        double denom=n + Math.max(0, g - n) * remoteFillerPenalty;
        m.similarity=Math.min(1.0, score/Math.max(1.0, denom));
        m.percent=(int)Math.round(m.similarity*100);
        int tailFrom = Math.max(0, got.size() - (want.size() >= 7 ? 5 : 4));
        int wantTailFrom = Math.max(0, want.size() - (want.size() >= 7 ? 3 : 2));
        for (int i = wantTailFrom; i < want.size(); i++) {
            for (int j = tailFrom; j < got.size(); j++) {
                if (wordsMatch(want.get(i), got.get(j))
                        || (want.get(i).length() >= 4
                            && wordSimilarity(want.get(i), got.get(j)) >= 0.65)) {
                    m.endReached = true;
                }
                if (i + 1 < want.size() && !want.get(i).startsWith("#")
                        && !want.get(i + 1).startsWith("#")
                        && !got.get(j).startsWith("#") && got.get(j).length() >= 4
                        && wordSimilarity(want.get(i) + want.get(i + 1), got.get(j)) >= 0.72) {
                    m.endReached = true;
                }
            }
        }
        // Remote-tunable majority rule (defaults: >=0.50 with end reached, or >=0.68 overall).
        m.pass = (m.similarity >= remotePassThreshold && m.endReached)
                || m.similarity >= remoteNoEndPassThreshold;
        return m;
    }

    // ---------------- v3: dictionary-aware match + feedback ----------------
    public static final class Feedback {
        public List<String> matchedWords=new ArrayList<>();
        public List<String> missedWords=new ArrayList<>();
    }
    private static String applyDict(String heard, Map<String,List<String>> dict){
        if(heard==null||heard.trim().isEmpty()) return heard==null?"":heard;
        Map<String,List<String>> rAliases = remoteAliases;
        if((dict==null||dict.isEmpty()) && (rAliases==null||rAliases.isEmpty())) return heard;
        Map<String,List<String>> merged = new java.util.HashMap<>();
        if(rAliases!=null && !rAliases.isEmpty()) merged.putAll(rAliases);
        if(dict!=null && !dict.isEmpty()) {
            for(Map.Entry<String,List<String>> e:dict.entrySet()){
                if(e.getKey()==null||e.getValue()==null) continue;
                List<String> list = merged.get(e.getKey());
                if(list==null){ merged.put(e.getKey(), new ArrayList<>(e.getValue())); }
                else {
                    List<String> copy = new ArrayList<>(list);
                    copy.addAll(e.getValue());
                    merged.put(e.getKey(), copy);
                }
            }
        }
        dict = merged;
        List<String> got=normalizeWords(heard);
        if(got.isEmpty()) return heard;
        List<String[]> patterns=new ArrayList<>();
        List<String> targets=new ArrayList<>();
        for(Map.Entry<String,List<String>> e:dict.entrySet()){
            if(e.getKey()==null||e.getValue()==null) continue;
            List<String> w=normalizeWords(e.getKey());
            if(w.isEmpty()) continue;
            String target=join(w,0,w.size());
            for(String h:e.getValue()){
                if(h==null) continue;
                List<String> hw=normalizeWords(h);
                if(hw.isEmpty()) continue;
                patterns.add(hw.toArray(new String[0]));
                targets.add(target);
            }
        }
        Integer[] order=new Integer[patterns.size()];
        for(int i=0;i<order.length;i++) order[i]=i;
        java.util.Arrays.sort(order,(a,b)->Integer.compare(patterns.get(b).length,patterns.get(a).length));

        StringBuilder sb=new StringBuilder();
        for(int i=0;i<got.size();){
            String matchedTarget=null; int matchedLen=0;
            for(int oi:order){
                String[] pat=patterns.get(oi);
                if(i+pat.length>got.size()) continue;
                boolean ok=true;
                for(int k=0;k<pat.length;k++){
                    if(!got.get(i+k).equals(pat[k])){ ok=false; break; }
                }
                if(ok){ matchedTarget=targets.get(oi); matchedLen=pat.length; break; }
            }
            if(matchedTarget!=null){
                if(sb.length()>0) sb.append(' ');
                sb.append(matchedTarget);
                i+=matchedLen;
            }else{
                if(sb.length()>0) sb.append(' ');
                sb.append(got.get(i));
                i++;
            }
        }
        return sb.toString();
    }
    /** dict: word -> heardAs list. Supports multi-word phrases via longest-match n-gram replacement. */
    public static Match matchDict(String line,String heard,Map<String,List<String>> dict){
        return match(line, applyDict(heard, dict));
    }
    /** Per-word DP max alignment across two independent ears (e.g. Android SpeechRecognizer
     *  + on-device Whisper). Never passes two unrelated garbage transcripts: requires at least
     *  one ear >= 0.30, endReached from either ear, and combined coverage >= 0.70. */
    public static Match matchCombined(String line, String heardA, String heardB,
                                      Map<String,List<String>> dict) {
        String a = heardA == null ? "" : heardA.trim();
        String b = heardB == null ? "" : heardB.trim();
        Match ma = matchDict(line, a, dict);
        if (b.isEmpty()) return ma;
        Match mb = matchDict(line, b, dict);
        if (a.isEmpty()) return mb;
        Match bestSingle = (mb.pass && !ma.pass) || (mb.pass == ma.pass && mb.percent > ma.percent) ? mb : ma;
        if (bestSingle.pass) return bestSingle;
        if (Math.max(ma.similarity, mb.similarity) < 0.30) return bestSingle;
        List<String> want = normalizeWords(line);
        int n = want.size();
        if (n == 0) return bestSingle;
        double[] wScoreA = alignedWordScores(want, normalizeWords(applyDict(a, dict)));
        double[] wScoreB = alignedWordScores(want, normalizeWords(applyDict(b, dict)));
        double sum = 0;
        for (int i = 0; i < n; i++) sum += Math.max(wScoreA[i], wScoreB[i]);
        Match comb = new Match();
        comb.total = n;
        comb.matched = Math.min(n, (int) Math.round(sum));
        comb.similarity = Math.min(1.0, sum / Math.max(1.0, n));
        comb.percent = (int) Math.round(comb.similarity * 100);
        comb.endReached = ma.endReached || mb.endReached;
        comb.pass = comb.endReached && comb.similarity >= 0.70;
        return comb.pass || comb.percent > bestSingle.percent ? comb : bestSingle;
    }
    private static double[] alignedWordScores(List<String> want, List<String> got) {
        int n = want.size(), g = got.size();
        double[] scores = new double[n];
        if (n == 0 || g == 0) return scores;
        double[][] dp = new double[n + 1][g + 1];
        for (int i = n - 1; i >= 0; i--) for (int j = g - 1; j >= 0; j--) {
            double take = wordSimilarity(want.get(i), got.get(j)) + dp[i + 1][j + 1];
            if (i + 1 < n && !want.get(i).startsWith("#") && !want.get(i + 1).startsWith("#")
                    && !got.get(j).startsWith("#") && got.get(j).length() >= 4) {
                double ms = wordSimilarity(want.get(i) + want.get(i + 1), got.get(j));
                if (ms >= 0.72) take = Math.max(take, 2.0 * ms + dp[i + 2][j + 1]);
            }
            if (j + 1 < g && !want.get(i).startsWith("#") && !got.get(j).startsWith("#")
                    && !got.get(j + 1).startsWith("#") && want.get(i).length() >= 4) {
                double ms = wordSimilarity(want.get(i), got.get(j) + got.get(j + 1));
                if (ms >= 0.72) take = Math.max(take, ms + dp[i + 1][j + 2]);
            }
            dp[i][j] = Math.max(take, Math.max(dp[i + 1][j], dp[i][j + 1]));
        }
        int i = 0, j = 0;
        while (i < n && j < g) {
            double sim = wordSimilarity(want.get(i), got.get(j));
            if (Math.abs(dp[i][j] - (sim + dp[i + 1][j + 1])) < 1e-6) {
                scores[i] = sim; i++; j++;
            } else if (i + 1 < n && !want.get(i).startsWith("#") && !want.get(i + 1).startsWith("#")
                    && !got.get(j).startsWith("#") && got.get(j).length() >= 4
                    && wordSimilarity(want.get(i) + want.get(i + 1), got.get(j)) >= 0.72
                    && Math.abs(dp[i][j] - (2.0 * wordSimilarity(want.get(i) + want.get(i + 1), got.get(j)) + dp[i + 2][j + 1])) < 1e-6) {
                double ms = wordSimilarity(want.get(i) + want.get(i + 1), got.get(j));
                scores[i] = ms; scores[i + 1] = ms; i += 2; j++;
            } else if (j + 1 < g && !want.get(i).startsWith("#") && !got.get(j).startsWith("#")
                    && !got.get(j + 1).startsWith("#") && want.get(i).length() >= 4
                    && wordSimilarity(want.get(i), got.get(j) + got.get(j + 1)) >= 0.72
                    && Math.abs(dp[i][j] - (wordSimilarity(want.get(i), got.get(j) + got.get(j + 1)) + dp[i + 1][j + 2])) < 1e-6) {
                scores[i] = wordSimilarity(want.get(i), got.get(j) + got.get(j + 1)); i++; j += 2;
            } else if (dp[i + 1][j] >= dp[i][j + 1]) i++;
            else j++;
        }
        return scores;
    }
    private static String stripDisplayPunct(String raw){
        if(raw==null) return "";
        return raw.replaceAll("^[।॥.,!?;:\"'“”‘’۔؟،؛()\\[\\]]+|[।॥.,!?;:\"'“”‘’۔؟،؛()\\[\\]]+$", "").trim();
    }
    public static Feedback feedback(String line,String heard){
        return feedback(line, heard, null);
    }
    public static Feedback feedback(String line,String heard,Map<String,List<String>> dict){
        Feedback f=new Feedback();
        if(line==null||line.trim().isEmpty()) return f;
        List<String> wantRaw=new ArrayList<>();
        List<int[]> rawRange=new ArrayList<>();
        List<String> want=new ArrayList<>();
        for(String raw:line.trim().split("\\s+")){
            if(raw.isEmpty()) continue;
            List<String> parts=normalizeWords(raw);
            if(parts.isEmpty()) continue;
            String display=stripDisplayPunct(raw);
            if(display.isEmpty()) display=raw;
            int st=want.size();
            want.addAll(parts);
            wantRaw.add(display);
            rawRange.add(new int[]{st, want.size()});
        }
        List<String> got=normalizeWords(applyDict(heard, dict));
        int n=want.size(),m=got.size();
        double[][] dp=new double[n+1][m+1];
        for(int i=n-1;i>=0;i--)for(int j=m-1;j>=0;j--){
            double sim=wordSimilarity(want.get(i),got.get(j));
            double take=(sim>=0.60?sim:0.0)+dp[i+1][j+1];
            if(i+1<n && !want.get(i).startsWith("#") && !want.get(i+1).startsWith("#")
                    && !got.get(j).startsWith("#") && got.get(j).length()>=4){
                double ms=wordSimilarity(want.get(i)+want.get(i+1),got.get(j));
                if(ms>=0.72) take=Math.max(take,2.0*ms+dp[i+2][j+1]);
            }
            if(j+1<m && !want.get(i).startsWith("#") && !got.get(j).startsWith("#")
                    && !got.get(j+1).startsWith("#") && want.get(i).length()>=4){
                double ms=wordSimilarity(want.get(i),got.get(j)+got.get(j+1));
                if(ms>=0.72) take=Math.max(take,ms+dp[i+1][j+2]);
            }
            dp[i][j]=Math.max(take,Math.max(dp[i+1][j],dp[i][j+1]));
        }
        boolean[] hit=new boolean[n];
        int i=0,j=0;
        while(i<n&&j<m){
            double sim=wordSimilarity(want.get(i),got.get(j));
            if(sim>=0.60 && Math.abs(dp[i][j]-(sim+dp[i+1][j+1]))<1e-6){
                hit[i]=true; i++; j++;
            } else if(i+1<n && !want.get(i).startsWith("#") && !want.get(i+1).startsWith("#")
                    && !got.get(j).startsWith("#") && got.get(j).length()>=4
                    && wordSimilarity(want.get(i)+want.get(i+1),got.get(j))>=0.72
                    && Math.abs(dp[i][j]-(2.0*wordSimilarity(want.get(i)+want.get(i+1),got.get(j))+dp[i+2][j+1]))<1e-6){
                hit[i]=true; hit[i+1]=true; i+=2; j++;
            } else if(j+1<m && !want.get(i).startsWith("#") && !got.get(j).startsWith("#")
                    && !got.get(j+1).startsWith("#") && want.get(i).length()>=4
                    && wordSimilarity(want.get(i),got.get(j)+got.get(j+1))>=0.72
                    && Math.abs(dp[i][j]-(wordSimilarity(want.get(i),got.get(j)+got.get(j+1))+dp[i+1][j+2]))<1e-6){
                hit[i]=true; i++; j+=2;
            } else if(dp[i+1][j]>=dp[i][j+1]) i++;
            else j++;
        }
        for(int r=0;r<wantRaw.size();r++){
            int st=rawRange.get(r)[0], en=rawRange.get(r)[1];
            int hits=0;
            for(int k=st;k<en;k++) if(hit[k]) hits++;
            if(hits*2>=en-st && hits>0) f.matchedWords.add(wantRaw.get(r));
            else f.missedWords.add(wantRaw.get(r));
        }
        return f;
    }
    /** gap kind after line idx: 0 sentence, 1 clause, 2 mid */
    public static int gapKind(String line){
        if(line==null) return 2;
        String t=line.trim(); if(t.isEmpty()) return 2;
        int end=t.length()-1;
        while(end>0 && "\"')]}”’".indexOf(t.charAt(end))>=0) end--;
        char c=t.charAt(end);
        if(c=='.'||c=='।'||c=='॥'||c=='!'||c=='?'||c=='۔'||c=='؟') return 0;
        if(c==','||c==';'||c==':'||c=='،'||c=='؛') return 1;
        return 2;
    }

    // Intentional reduplication (द्विरुक्ति) that must NOT be stripped or flagged as typos.
    private static final java.util.Set<String> REDUPLICATION_OK =
            new java.util.HashSet<>(java.util.Arrays.asList(
            "धीरे","बार","अलग","छोटे","छोटा","छोटी","बड़े","बड़ा","बड़ी","कभी",
            "साथ","हाँ","हा","नहीं","जल्दी","रोज़","रोज","घर","हर","कुछ","कहीं",
            "थोड़ा","थोड़ी","थोड़े","बहुत","अच्छा","अच्छे","नए","नया","नई","पुराने",
            "कदम","पल","दिन","साल","बात","तरह","बार-बार","साफ़","साफ","ठीक","गोल",
            "that","had","very","so","ha","no","yes","blah","bye"));

    private static boolean isAllowedRepeat(String word) {
        String clean = word.replaceAll("[।॥.,!?;:\"'۔؟،؛]+", "").toLowerCase(java.util.Locale.ROOT);
        return REDUPLICATION_OK.contains(clean);
    }

    // ---------------- mistake scan ----------------
    public static List<String> mistakeScan(String script){
        List<String> out=new ArrayList<>();
        if(script==null) return out;
        if(script.matches("(?s).*[0-9\\u0966-\\u096F\\u0660-\\u0669\\u06F0-\\u06F9].*"))
            out.add("अंक (नंबर) हैं — बोलने में शब्द लिखो, जैसे 15 की जगह पंद्रह।");
        if(script.contains("[")||script.contains("]")||script.contains("(")||script.contains(")"))
            out.add("ब्रैकेट वाले नोट हैं — ये बोले नहीं जाएँगे, हटा दो।");
        if(script.matches("(?si).*(https?://|www\\.|\\b\\S+\\.(com|in|org|net)\\b|youtu\\.be).*"))
            out.add("लिंक है — लिंक बोलना नहीं है, हटा दो।");
        if(script.matches("(?s).*\\d{1,2}:\\d{2}.*")) out.add("टाइमस्टैम्प जैसा नंबर है — जाँच लो।");
        String[] words=script.trim().split("\\s+");
        for(int i=1;i<words.length;i++){
            String a=words[i-1].replaceAll("[।॥.,!?;:\"'۔؟،؛]+","").toLowerCase(java.util.Locale.ROOT);
            String b=words[i].replaceAll("[।॥.,!?;:\"'۔؟،؛]+","").toLowerCase(java.util.Locale.ROOT);
            if(!a.isEmpty()&&a.equals(b)&&!isAllowedRepeat(a)){
                out.add("एक ही शब्द दो बार आया है: "+words[i]); break;
            }
        }
        for(String sent:script.split("[।॥.!?۔؟]")){
            if(wordCount(sent)>35) { out.add("एक वाक्य बहुत लंबा है, बीच में साँस की जगह नहीं है। कॉमा लगाओ।"); break; }
        }
        if(script.matches("(?s).*(?i)(speaker|narrator|voice ?over|host|anchor|वक्ता|एंकर|सूत्रधार|होस्ट)\\s*:.*"))
            out.add("स्पीकर का नाम लिखा है — वो बोलना नहीं है।");
        return out;
    }
    private static final String[] HINDI_NUM={"शून्य","एक","दो","तीन","चार","पाँच","छह","सात","आठ","नौ","दस","ग्यारह","बारह","तेरह","चौदह","पंद्रह","सोलह","सत्रह","अठारह","उन्नीस","बीस","इक्कीस","बाईस","तेईस","चौबीस","पच्चीस","छब्बीस","सत्ताईस","अट्ठाईस","उनतीस","तीस","इकतीस","बत्तीस","तैंतीस","चौंतीस","पैंतीस","छत्तीस","सैंतीस","अड़तीस","उनतालीस","चालीस","इकतालीस","बयालीस","तैंतालीस","चवालीस","पैंतालीस","छियालीस","सैंतालीस","अड़तालीस","उनचास","पचास","इक्यावन","बावन","तिरपन","चौवन","पचपन","छप्पन","सत्तावन","अट्ठावन","उनसठ","साठ","इकसठ","बासठ","तिरसठ","चौंसठ","पैंसठ","छियासठ","सड़सठ","अड़सठ","उनहत्तर","सत्तर","इकहत्तर","बहत्तर","तिहत्तर","चौहत्तर","पचहत्तर","छिहत्तर","सतहत्तर","अठहत्तर","उनासी","अस्सी","इक्यासी","बयासी","तिरासी","चौरासी","पचासी","छियासी","सत्तासी","अट्ठासी","नवासी","नब्बे","इक्यानवे","बानवे","तिरानवे","चौरानवे","पचानवे","छियानवे","सत्तानवे","अट्ठानवे","निन्यानवे"};
    public static String hindiNumber(long n){
        if(n==Long.MIN_VALUE) return "माइनस बहुत बड़ी संख्या";
        if(n<0) return "माइनस "+hindiNumber(-n);
        if(n<100) return HINDI_NUM[(int)n];
        if(n<1000) return HINDI_NUM[(int)(n/100)]+" सौ"+(n%100>0?" "+HINDI_NUM[(int)(n%100)]:"");
        if(n<100000) return hindiNumber(n/1000)+" हज़ार"+(n%1000>0?" "+hindiNumber(n%1000):"");
        if(n<10000000) return hindiNumber(n/100000)+" लाख"+(n%100000>0?" "+hindiNumber(n%100000):"");
        return hindiNumber(n/10000000)+" करोड़"+(n%10000000>0?" "+hindiNumber(n%10000000):"");
    }
    /** Replace standalone integer numbers with Hindi number-words (Devanagari).
     *  Preserves trailing commas, decimals (3.5), times (10:30), URLs, and 8+ digit phone numbers. */
    public static String fixNumbers(String script){
        if(script==null) return "";
        StringBuilder norm=new StringBuilder(script.length());
        for(char c:script.toCharArray()) norm.append(foldDigit(c));
        String src=norm.toString();
        java.util.regex.Matcher m=java.util.regex.Pattern
                .compile("(?<![\\w./:])(\\d+(?:,\\d{2,3})*)(?![\\d.:/])")
                .matcher(src);
        StringBuffer sb=new StringBuffer();
        while(m.find()){
            String tok=m.group(1);
            String num=tok.replace(",","");
            String rep=tok;
            if(num.length()<=7){
                try{ rep=hindiNumber(Long.parseLong(num)); }catch(Exception e){ rep=tok; }
            }
            m.appendReplacement(sb,java.util.regex.Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return sb.toString();
    }
    public static String safeCleanup(String script){
        if(script==null) return "";
        String s=script;
        s=s.replaceAll("\\[[^\\]]*\\]"," ");
        s=s.replaceAll("\\([^)]*\\)"," ");
        s=s.replaceAll("(?i)(https?://|www\\.)\\S+(?<![।॥.,!?;:])"," ");
        // Preserve line breaks while normalizing spaces inside each line.
        String[] lines=s.split("\\r?\\n");
        StringBuilder out=new StringBuilder();
        for(String ln:lines){
            String t=ln.replaceAll("[ \\t]+"," ").trim();
            if(t.isEmpty()) continue;
            String[] w=t.split(" ");
            StringBuilder sb=new StringBuilder(); String prev="";
            for(String word:w){
                if(word.equalsIgnoreCase(prev) && !isAllowedRepeat(word)) continue;
                if(sb.length()>0) sb.append(' ');
                sb.append(word); prev=word;
            }
            if(out.length()>0) out.append('\n');
            out.append(sb);
        }
        return out.toString();
    }
    // ---------------- director helpers ----------------
    private static int baseCharCount(String w){
        int n=0;
        for(char c:w.toCharArray()){
            if(isSilentJoinOrDiacritic(c) || isDevanagariMark(c)) continue;
            n++;
        }
        return n;
    }
    public static List<String> hardWords(String script){
        List<String> out=new ArrayList<>();
        if(script==null||script.trim().isEmpty()) return out;
        for(String w:script.trim().split("\\s+")){
            String clean=w.replaceAll("[।॥.,!?;:\"'۔؟،؛()\\[\\]]","");
            boolean hasIndic=false;
            for(char c:clean.toCharArray()) if(c>='\u0900'&&c<='\u097F'){ hasIndic=true; break; }
            int minLen=hasIndic?5:9;
            if(baseCharCount(clean)>=minLen && !out.contains(clean)) out.add(clean);
            if(out.size()>=8) break;
        }
        return out;
    }
    public static int estSeconds(String script){
        int wc=wordCount(script);
        if(wc==0) return 0;
        // ~150 words per minute natural Hindi/multilingual narration pace
        return Math.max(1,(int)Math.round(wc*60.0/150.0));
    }
    public static String deliveryTag(int idx,int total,String line){
        String safe=line==null?"":line;
        if(idx==0) return "हुक — तेज़ और साफ़, पहले तीन सेकंड में पकड़ो";
        if(idx==total-1) return "आख़िरी लाइन — धीरे, वज़न के साथ, लूप के लिए";
        if(safe.contains("?")||safe.contains("؟")) return "सवाल — आवाज़ थोड़ी उठाओ";
        if(safe.contains("!")) return "ज़ोर — एनर्जी बढ़ाओ";
        if(idx==total-2) return "पेऑफ़ — जवाब यहाँ दो, फिर सी टी ए";
        return "सामान्य — एक फ्लो में, बिना रुके";
    }
}
