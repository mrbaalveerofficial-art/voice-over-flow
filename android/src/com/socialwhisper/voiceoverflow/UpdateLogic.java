package com.socialwhisper.voiceoverflow;

/** Pure Java rules for Phase 1 app update popup decisions and URL validation. */
public final class UpdateLogic {
    private UpdateLogic() {}

    public static final long ONE_DAY_MS = 24L * 3600L * 1000L;

    public enum Action { NONE, OPTIONAL, FORCE }

    /**
     * Decide whether to show no popup, an optional popup (with "Later"), or a forced blocking popup.
     * - currentVc >= latestVc -> NONE
     * - forceFlag OR currentVc < minSupportedVc -> FORCE (never suppressed by "Later")
     * - same latestVc deferred within last 24h -> NONE
     * - otherwise -> OPTIONAL
     */
    public static Action decide(int currentVc, int latestVc, int minSupportedVc,
                                boolean forceFlag, int deferredVc, long deferredAtMs, long nowMs) {
        if (currentVc <= 0 || latestVc <= currentVc) return Action.NONE;
        if (forceFlag || (minSupportedVc > 0 && currentVc < minSupportedVc)) return Action.FORCE;
        if (deferredVc == latestVc && deferredAtMs > 0L && (nowMs - deferredAtMs) >= 0L
                && (nowMs - deferredAtMs) < ONE_DAY_MS) {
            return Action.NONE;
        }
        return Action.OPTIONAL;
    }

    /** Only show an update popup when the Owner explicitly published it with a valid APK or Play Store URL. */
    public static Action decidePublished(boolean updatePublished, String playStoreUrl, String updateUrl,
                                         int currentVc, int latestVc, int minSupportedVc,
                                         boolean forceFlag, int deferredVc, long deferredAtMs, long nowMs) {
        if (!updatePublished || resolveTarget(playStoreUrl, updateUrl).isEmpty()) return Action.NONE;
        return decide(currentVc, latestVc, minSupportedVc, forceFlag, deferredVc, deferredAtMs, nowMs);
    }

    public static boolean isValidPlayUrl(String url) {
        if (url == null) return false;
        String u = url.trim();
        if (u.isEmpty()) return false;
        if (u.startsWith("market://")) return u.length() > 12;
        if (u.startsWith("https://")) {
            String rest = u.substring(8);
            int slash = rest.indexOf('/');
            String host = (slash >= 0 ? rest.substring(0, slash) : rest).toLowerCase(java.util.Locale.ROOT);
            return host.equals("play.google.com") || host.endsWith(".play.google.com");
        }
        return false;
    }

    public static boolean isValidHttpsApkUrl(String url) {
        if (url == null) return false;
        String u = url.trim();
        if (!u.startsWith("https://") || u.length() < 12) return false;
        try {
            java.net.URI uri = java.net.URI.create(u);
            return uri.getHost() != null && uri.getHost().contains(".")
                    && uri.getUserInfo() == null && uri.getFragment() == null;
        } catch (IllegalArgumentException invalid) { return false; }
    }

    public static final long MAX_BYTES = 512L * 1024 * 1024;

    public static boolean validDownload(long actual, long total, byte[] head, int len) {
        return actual >= 100000 && actual <= MAX_BYTES && (total < 0 || actual == total)
                && isZipMagic(head, len);
    }

    public static boolean validRelease(String installed, String candidate, int current,
                                       int advertised, long downloaded, boolean sameSigner) {
        return sameSigner && installed != null && installed.equals(candidate)
                && advertised > current && advertised == downloaded;
    }

    /** Returns playStoreUrl when valid, else HTTPS updateUrl when valid, else "". */
    public static String resolveTarget(String playStoreUrl, String updateUrl) {
        if (isValidPlayUrl(playStoreUrl)) return playStoreUrl.trim();
        if (isValidHttpsApkUrl(updateUrl)) return updateUrl.trim();
        return "";
    }

    public static String pickMessage(boolean hindi, String msgHi, String msgEn, String fallback) {
        String primary = hindi ? msgHi : msgEn;
        if (primary != null && !primary.trim().isEmpty()) return primary.trim();
        String other = hindi ? msgEn : msgHi;
        if (other != null && !other.trim().isEmpty()) return other.trim();
        if (fallback != null && !fallback.trim().isEmpty()) return fallback.trim();
        return hindi
                ? "नए सुधार और बेहतर परफ़ॉर्मेंस के लिए ऐप अपडेट करें।"
                : "Update the app for the latest fixes and improvements.";
    }

    /** Returns 0..100 when total > 0, else -1 (indeterminate). */
    public static int computePercent(long downloaded, long total) {
        if (total <= 0L) return -1;
        if (downloaded <= 0L) return 0;
        if (downloaded >= total) return 100;
        return (int) Math.min(100L, (downloaded * 100L) / total);
    }

    public static boolean isZipMagic(byte[] firstBytes, int len) {
        return firstBytes != null && firstBytes.length >= 4 && len >= 4
                && firstBytes[0] == 'P' && firstBytes[1] == 'K'
                && firstBytes[2] == 3 && firstBytes[3] == 4;
    }
}
