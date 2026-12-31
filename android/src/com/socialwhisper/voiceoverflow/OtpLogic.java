package com.socialwhisper.voiceoverflow;

/** Pure Java helper rules for Phase 2 Email OTP verification and signed proof validation. */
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

    /** Basic structural check for a server-issued HMAC token: <b64url>.<b64url>. */
    public static boolean hasValidTokenFormat(String token) {
        if (token == null) return false;
        String t = token.trim();
        int dot = t.indexOf('.');
        if (dot < 12 || dot != t.lastIndexOf('.') || t.length() - dot - 1 < 32) return false;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c == '.') continue;
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok) return false;
        }
        return true;
    }

    /** Guard final signup call: when OTP is active, a valid server-issued token is mandatory. */
    public static boolean canCompleteEmailSignup(boolean otpEnabled, String email, String verificationToken) {
        if (email == null || email.trim().isEmpty()) return false;
        if (!otpEnabled) return true;
        return hasValidTokenFormat(verificationToken);
    }

    public static String formatWaitSeconds(long sec) {
        long s = Math.max(0L, sec);
        return s + "s";
    }
}
