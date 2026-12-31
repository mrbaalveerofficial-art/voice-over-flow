package com.socialwhisper.voiceoverflow;

/** Pure Java helper rules for Phase 2 Email OTP verification. */
public final class OtpLogic {
    private OtpLogic() {}

    public static boolean isValidCode(String code) {
        if (code == null) return false;
        String c = code.trim();
        if (c.length() != 6) return false;
        for (int i = 0; i < 6; i++) {
            char ch = c.charAt(i);
            if (ch < '0' || ch > '9') return false;
        }
        return true;
    }

    /** Once the server reports OTP enabled, never allow offline bypass. */
    public static boolean allowOfflineFallbackSignup(boolean cachedOtpEnabled) {
        return !cachedOtpEnabled;
    }

    public static String formatWaitSeconds(long sec) {
        long s = Math.max(0L, sec);
        return s + "s";
    }
}
