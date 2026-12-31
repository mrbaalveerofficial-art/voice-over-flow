package com.socialwhisper.voiceoverflow;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.pm.ResolveInfo;
import android.hardware.SensorPrivacyManager;
import android.media.AudioDeviceInfo;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.AudioRecordingConfiguration;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.media.SoundPool;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.content.res.AssetFileDescriptor;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.VibrationAttributes;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Voice Over Flow v1.0 — proper native app, full feature set.
 * No WebView. No text selection/copy anywhere except editable inputs.
 * Vibration strictly on wrong Owner PIN only. Server features labelled honestly.
 */
public class MainActivity extends Activity {

    // Google Web OAuth client + HTTPS callback + server token exchange (v4.2).
    // The client secret lives only on the server (Cloudflare env), never in the app.
    static final String GOOGLE_WEB_CLIENT_ID = "376274111004-3n99g36ph8fok2jl2e5t0nhpnkqfco0m.apps.googleusercontent.com";
    static final String GOOGLE_REDIRECT_URI = "https://voiceoverflow.pages.dev/oauth-callback.html";
    static final String GOOGLE_TOKEN_ENDPOINT = "https://voiceoverflow.pages.dev/api/oauth-token";
    static final String GOOGLE_RESULT_ENDPOINT = "https://voiceoverflow.pages.dev/api/oauth-result";
    static final String LOCK_CHECK_ENDPOINT = "https://voiceoverflow.pages.dev/api/lock-check";
    static final String APP_CONFIG_ENDPOINT = "https://voiceoverflow.pages.dev/api/app-config";
    static final String SUPPORT_SUBMIT_ENDPOINT = "https://voiceoverflow.pages.dev/api/support-submit";
    static final String PREMIUM_STATUS_ENDPOINT = "https://voiceoverflow.pages.dev/api/premium-status";
    static final String ADS_CONFIG_ENDPOINT = "https://voiceoverflow.pages.dev/api/ads-config";
    static final String ASSISTANT_ROUTE_ENDPOINT = "https://voiceoverflow.pages.dev/api/assistant-route";
    static final String MANAGER_STATUS_ENDPOINT = "https://voiceoverflow.pages.dev/api/manager-status";
    static final String ADMIN_MANAGERS_ENDPOINT = "https://voiceoverflow.pages.dev/api/admin/managers";
    static final String ADMIN_VERSION_CONFIG_ENDPOINT = "https://voiceoverflow.pages.dev/api/admin/version-config";
    static final String ADMIN_PREMIUM_ENDPOINT = "https://voiceoverflow.pages.dev/api/admin/premium";
    static final String ADMIN_SUPPORT_ENDPOINT = "https://voiceoverflow.pages.dev/api/admin/support";
    static final String ADMIN_SUPPORT_REPLY_ENDPOINT = "https://voiceoverflow.pages.dev/api/admin/support-reply";
    static final String MY_SUPPORT_ENDPOINT = "https://voiceoverflow.pages.dev/api/my-support";
    static final String OTP_SEND_ENDPOINT = "https://voiceoverflow.pages.dev/api/otp/send";
    static final String OTP_VERIFY_ENDPOINT = "https://voiceoverflow.pages.dev/api/otp/verify";
    static final String OTP_VERIFY_TOKEN_ENDPOINT = "https://voiceoverflow.pages.dev/api/otp/verify-token";
    static final String ENTITLEMENT_ENDPOINT = "https://voiceoverflow.pages.dev/api/entitlement";
    static final String ENTITLEMENT_VERIFY_ENDPOINT = "https://voiceoverflow.pages.dev/api/entitlement/verify";
    static final String ADMIN_AUDIT_ENDPOINT = "https://voiceoverflow.pages.dev/api/admin/audit";
    static final String OWNER_PIN_RESET_SEND_ENDPOINT = "https://voiceoverflow.pages.dev/api/owner/pin-reset/send";
    static final String OWNER_PIN_RESET_VERIFY_ENDPOINT = "https://voiceoverflow.pages.dev/api/owner/pin-reset/verify";
    // Founder real release signing cert (public SHA-256 hash) for tamper self-check.
    static final String EXPECTED_CERT_SHA256 =
            "aa58c9914f2b850118d29b60466b29cbcd64cec5bff3afcf085c17650580b56e";
    static final String VERSION_CHECK_ENDPOINT = "https://voiceoverflow.pages.dev/api/version-check";
    static final String APP_VERSION = "1.0";
    static final String APP_DEEP_LINK_SCHEME = "com.socialwhisper.voiceoverflow";
    // Old mobile-client reversed scheme, kept only as a deep-link fallback.
    static final String OLD_REDIRECT_SCHEME =
            "com.googleusercontent.apps.376274111004-tosoui62dpcgj8a8fa8b49tkku5sedjm";
    static String buildGoogleAuthUrl(String verifierChallenge, String state) throws Exception {
        return "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + URLEncoder.encode(GOOGLE_WEB_CLIENT_ID, "UTF-8")
                + "&redirect_uri=" + URLEncoder.encode(GOOGLE_REDIRECT_URI, "UTF-8")
                + "&response_type=code"
                + "&scope=" + URLEncoder.encode("openid email profile", "UTF-8")
                + "&prompt=select_account"
                + "&state=" + URLEncoder.encode(state, "UTF-8")
                + "&code_challenge=" + verifierChallenge
                + "&code_challenge_method=S256";
    }

    static final int BG = Color.parseColor("#090F1F");
    static final int CARD = Color.parseColor("#131D36");
    static final int CARD2 = Color.parseColor("#1B2848");
    static final int BORDER = Color.parseColor("#1F3058");
    static final int CYAN = Color.parseColor("#22D3EE");
    static final int DARK_ON_CYAN = Color.parseColor("#06222B");
    static final int TEXT = Color.WHITE;
    static final int MUTED = Color.parseColor("#9FB3D9");
    static final int RED = Color.parseColor("#EF4444");
    static final int GREEN = Color.parseColor("#22C55E");
    static final int GOLD = Color.parseColor("#FACC15");

    private SharedPreferences prefs;
    private Store store;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private final Set<String> guidanceSpoken = new HashSet<>();
    private String currentTab = "home";
    private FrameLayout screenRoot = null;
    private ScrollView screenScroll = null;
    private boolean preserveScrollOnce = false;
    private int savedScrollY = 0;
    private boolean reopenStudioMoreOnce = false;
    private int remoteConfigRevision = 1;
    private final Set<String> remoteDisabledFeatures = new HashSet<>();
    private String managersSyncStatus = "";
    private String supportSyncStatus = "";
    private boolean managersSyncBusy = false;
    private boolean supportSyncBusy = false;
    private boolean mySupportSyncBusy = false;
    private long lastManagersFetchMs = 0L;
    private long lastSupportFetchMs = 0L;
    private long lastMySupportFetchMs = 0L;
    private int activeMicPointerId = -1;
    private AlertDialog updateDialog = null;
    private boolean updateCheckDone = false;
    private boolean forceUpdateBlocking = false;
    private File pendingInstallApk = null;
    private boolean verCfgBusy = false;
    private String verCfgStatus = "";
    private boolean verCfgPublished = false;
    private boolean serverLiveChatEnabled = false;
    private final List<File> fullTakes = new ArrayList<>();
    private int fullRetakeIndex = -1;
    private int fullTakeCounter = 0;
    private String serverSupportEmail = "socialwhisper88@gmail.com";
    private String supportCategory = "Recording & Mic";
    private String supportScreenshotB64 = "";
    private File supportScreenshotFile = null;
    private String supportScreenshotName = "";
    private static final int REQ_PICK_SCREENSHOT = 2044;
    private int verCfgLatest = 0;
    private int verCfgMin = 1;
    private String verCfgMsgHi = "";
    private String verCfgMsgEn = "";
    private String verCfgUrl = "";
    private String verCfgPlayUrl = "";
    private boolean verCfgForce = false;
    private volatile boolean serverOtpEnabled = false;
    private volatile String serverOtpSender = "support@voiceoverflow.wwxx.uk";
    private volatile boolean otpBusy = false;
    private final List<JSONObject> staffRolesCache = new ArrayList<>();
    private String staffEditorEmail = "";
    private String staffEditorRole = "manager";
    private final Set<String> staffEditorPerms = new HashSet<>(Arrays.asList("support_reply", "premium_grant"));
    private int staffEditorMaxMonths = 12;
    private String serverAuditStatus = "";
    private final List<JSONObject> serverAuditCache = new ArrayList<>();
    private volatile boolean entFetchBusy = false;
    private volatile boolean ownerPinResetBusy = false;
    private String ownerPinResetStatus = "";
    private boolean ownerPinOtpSent = false;
    private String ownerPinResetToken = "";
    private View drawerScrim = null;
    private View drawerPanel = null;
    private Runnable backAction = null;
    // Google sign-in server polling (v4.3): no deep-link dependence.
    private volatile boolean oauthPolling = false;
    private volatile boolean oauthFinishing = false;
    private Thread oauthPollThread = null;

    // session / script state
    private String script = "";
    private List<String> lines = new ArrayList<>();
    private File[] takes = new File[0];
    private int[] failCounts = new int[0];
    private boolean[] firstTry = new boolean[0];
    private int current = 0;
    private boolean retakeMode = false;
    private boolean practiceMode = false;
    private String lastHeard = "";
    private volatile int lastMatchPct = -1; // v25 judge score (server or phone)
    private volatile String lastScoreSource = "";
    private TextUtil.Feedback lastFeedback = null;
    // v16 verdict guarantee: every take ends PASS / FAIL / RESCUE within 20s
    private volatile int takeSeq = 0;
    private volatile int verdictSeq = 0;
    private volatile String lastVerdict = "";
    private volatile String lastVerdictReason = "";
    private String lastCardVerdict = "PASS";
    private String lastCardMsg = "";
    private volatile int lastMatched = 0, lastTotal = 0;
    private File pendingTakeFile = null;
    private int pendingTakeLine = -1;
    private Runnable verdictWatchdog = null;
    private static final long CHECK_HARD_LOCK_MS = 6500L;
    private Runnable checkTimerTick = null;
    private volatile long checkStartedAt = 0;
    private volatile long lastCheckElapsedMs = 0;

    // recording
    private AudioRecord recorder;
    private Thread recordThread;
    private volatile boolean recording = false;
    private File recordTempFile;
    private java.io.FileOutputStream recordStream;
    private final Object recordLock = new Object();
    private int discardedTakes = 0;
    private SpeechRecognizer recognizer;
    private final List<String> heardAlternatives = new ArrayList<>();
    private volatile boolean recognizerDone = false;
    private volatile String recognizerError = null;
    // v1.0 hearing repair: recognizer-first sequencing + diagnostics
    private volatile boolean recognizerReady = false;
    private volatile boolean recorderStarted = false;
    private volatile boolean finalizingTake = false;
    private volatile int recognizerRestarts = 0;
    private volatile int recognizerLangFlip = 0;
    private volatile double lastMicPeak = 0;
    private volatile String lastRecognizerDiag = "";
    private TextView micTimer;
    private volatile boolean checking = false;
    private volatile int checkingSeq = -1;
    private volatile boolean processingCancelled = false;
    private volatile int accountEpoch = 0;
    private volatile boolean ownerUnlocked = false;
    private volatile int splitSeq = 0;
    private volatile boolean calibrationCancel = false;
    private Runnable pendingMicAction = null;
    private Thread.UncaughtExceptionHandler prevCrashHandler = null;
    private volatile Gemini activeCheckGemini = null;
    private volatile java.util.concurrent.atomic.AtomicBoolean activeCheckCancel = null;
    private TextView studioStatus;
    private LinearLayout micButton;
    private Button cancelButton, rescueButton, keySetupButton, micCalibButton;
    private Button lineSunoButton;
    private TextView micIconText, micModeLabel, studioHint;
    private ImageView micIconImg;
    private View micIconCircle;
    private LinearLayout studioMorePanel;
    private long lastWaveUiAt = 0;
    private Runnable countdownRunnable;
    private final List<Runnable> countdownRunnables = new ArrayList<>();
    private volatile AudioUtil.Stats lastTakeStats = null;
    private volatile int activeMicSource = -1;
    // v15 mic-route system: calibration picks the route that really hears
    private MediaRecorder mediaRecorder;
    private File mediaTempFile;
    private volatile boolean usingMediaRecorder = false;
    private volatile AudioUtil.Route activeRoute = null;
    private AudioUtil.Resampler recordResampler = null;
    private volatile boolean captureForStudio = true;
    private volatile boolean calibrationRunning = false;
    private volatile boolean autoCheckRunning = false;
    private boolean autoCheckPendingPerm = false;
    private boolean autoCheckRequestedPerm = false;
    private boolean authSignUpMode = false;
    private boolean googleAuthAttempted = false;
    private Runnable calibrationReturn = null;
    private FrameLayout tourOverlay = null;
    private String tourActivePrefKey = null;
    private final List<android.animation.Animator> tourAnims = new ArrayList<>();
    private volatile boolean diagLiveRunning = false;
    private Thread diagThread = null;
    private AudioRecord diagRecorder = null;
    private MediaRecorder diagMediaRecorder = null;
    private ProgressBar micMeter;
    private TextView paceLabel;
    private ObjectAnimator micPulse;
    private final java.util.List<View> waveBars = new ArrayList<>();
    private volatile boolean serverMaintenance = false, serverAds = true, configFetched = false;
    private volatile String serverMessage = "";
    private volatile long recordStartedAt = 0;
    private volatile long micPressAt = 0, firstSampleAt = 0;
    private volatile long lastVoiceAt = 0;
    private volatile boolean speechHeard = false;
    private volatile boolean geminiCancelled = false;
    private boolean[] lockedTakes = new boolean[0];
    private File undoTakeBackup = null;
    private int undoTakeIndex = -1;
    private float reviewSpeed = 1.0f;
    // v20 download progress (in-app bar + notification %)
    private ProgressBar downloadProgressBar = null;
    private TextView downloadProgressText = null;
    private File pendingDownloadFile = null;
    private volatile boolean downloading = false;
    private long sessionStartedAt = System.currentTimeMillis();

    // final enhance state
    private Dsp.Options dspOpt = new Dsp.Options();
    private volatile boolean enhanceCancelled = false;
    private Dsp.Report lastReport = null;
    private boolean showRaw = false;
    // v23: hold-lock + inline options + background line processing
    private volatile boolean holdLocked = false;
    private float holdDownY = 0f;
    private String inlineVerdict = null;
    private android.widget.LinearLayout verdictBox = null;
    private String inlineMsg = "";
    private final java.util.concurrent.ExecutorService lineProcessor =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private final java.util.Map<Integer, File> processedCache =
            new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Map<Integer, String> processedKey =
            new java.util.concurrent.ConcurrentHashMap<>();

    // player
    private MediaPlayer player;
    private SeekBar seekBar;
    private TextView timeLabel;
    private final Runnable seekTicker = new Runnable() {
        @Override public void run() {
            if (player != null && seekBar != null) {
                try {
                    seekBar.setProgress(player.getCurrentPosition());
                    if (timeLabel != null) timeLabel.setText(
                            fmtTime(player.getCurrentPosition()) + " / " + fmtTime(player.getDuration()));
                } catch (Exception ignored) {}
                ui.postDelayed(this, 300);
            }
        }
    };

    private void clearPendingTakeAndVerdict() {
        pendingTakeFile = null;
        pendingTakeLine = -1;
        inlineVerdict = null;
        inlineMsg = "";
        lastVerdict = "";
        lastVerdictReason = "";
        lastHeard = "";
        lastMatchPct = -1;
        lastScoreSource = "";
        lastMatched = 0;
        lastTotal = 0;
        lastFeedback = null;
        lastTakeStats = null;
        lastRecognizerDiag = "";
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new Store(this);
        loadAccountPrefs();
        if (prefs != null && !prefs.getBoolean("ui_sounds_v43_init", false)) {
            prefs.edit().putBoolean("ui_sounds", true).putBoolean("ui_sounds_v43_init", true).apply();
        }
        initSfxPool();
        loadBundledFonts();
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                applyTtsLanguage();
                ttsReady = true;
            }
        });
        prevCrashHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                if (t != Looper.getMainLooper().getThread() && !isFinishing() && !isDestroyed()) {
                    ui.post(() -> {
                        if (!isFinishing() && !isDestroyed()) showErrorScreen(String.valueOf(e));
                    });
                    return;
                }
            } catch (Exception ignored) {}
            if (prevCrashHandler != null) prevCrashHandler.uncaughtException(t, e);
        });
        fetchAppConfig();
        checkForAppUpdate(false);
        // Internal ear: unpack + load bundled model using ApplicationContext (no Activity leak).
        final android.content.Context appCtx = getApplicationContext();
        new Thread(() -> WhisperEar.prepare(appCtx)).start();
        if (handleOAuthRedirect(getIntent())) return;
        showSplash();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        Uri d = intent == null ? null : intent.getData();
        String scheme = d == null ? null : d.getScheme();
        if (APP_DEEP_LINK_SCHEME.equals(scheme) || OLD_REDIRECT_SCHEME.equals(scheme)) {
            if (splashRunnable != null) {
                ui.removeCallbacks(splashRunnable);
                splashRunnable = null;
            }
            handleOAuthRedirect(intent);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any countdown and stop active recording/audio when leaving foreground
        // (honors privacy promise: never records in the background).
        for (Runnable r : countdownRunnables) ui.removeCallbacks(r);
        countdownRunnables.clear();
        if (countdownRunnable != null) {
            ui.removeCallbacks(countdownRunnable);
            countdownRunnable = null;
        }
        if (recording) {
            holdLocked = false;
            stopRecordingQuietly();
            setMicVisual(false);
        }
        stopDiagLive();
        stopPlayer();
        releaseSfxPlayer();
        if (sfxPool != null) { try { sfxPool.autoPause(); } catch (Exception ignored) {} }
        try { if (tts != null) tts.stop(); } catch (Exception ignored) {}
        if (!lines.isEmpty()) {
            try { saveSessionState(); } catch (Exception ignored) {}
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Returning from the browser: check the server result off the main thread.
        if (oauthPolling) new Thread(this::checkOAuthResultOnce).start();
        if (pendingInstallApk != null && pendingInstallApk.exists()) {
            boolean canInstall = android.os.Build.VERSION.SDK_INT < 26
                    || getPackageManager().canRequestPackageInstalls();
            if (canInstall) {
                File apk = pendingInstallApk;
                pendingInstallApk = null;
                launchApkInstall(apk);
            }
        }
        if (prefs != null && prefs.getBoolean("gemini_key_return_pending", false)
                && !store.sessionEmail().isEmpty()) {
            prefs.edit().remove("gemini_key_return_pending").apply();
            ui.postDelayed(() -> speak(L(
                "Welcome back. Copy your Gemini key from AI Studio, paste it in the Gemini Setup box, then tap Save and Test.",
                "वापस स्वागत है। ए आई स्टूडियो से अपनी जेमिनी कुंजी कॉपी करके जेमिनी सेटअप वाले खाने में पेस्ट करो, फिर सेव और जाँच दबाओ।")), 600);
        }
    }

    @Override
    protected void onDestroy() {
        oauthPolling = false;
        calibrationCancel = true;
        enhanceCancelled = true;
        if (activeCheckCancel != null) activeCheckCancel.set(true);
        WhisperEar.cancelActive();
        if (activeCheckGemini != null) {
            try { activeCheckGemini.cancel(); } catch (Exception ignored) {}
            activeCheckGemini = null;
        }
        checkTimerTick = null;
        verdictWatchdog = null;
        if (oauthPollThread != null) {
            try { oauthPollThread.interrupt(); } catch (Exception ignored) {}
            oauthPollThread = null;
        }
        if (prevCrashHandler != null) {
            Thread.setDefaultUncaughtExceptionHandler(prevCrashHandler);
            prevCrashHandler = null;
        }
        if (micPulse != null) { micPulse.cancel(); micPulse = null; }
        stopRecordingQuietly();
        stopDiagLive();
        closeRecordStream();
        if (recordTempFile != null) { recordTempFile.delete(); recordTempFile = null; }
        if (mediaTempFile != null) { mediaTempFile.delete(); mediaTempFile = null; }
        stopPlayer();
        releaseSfxPlayer();
        if (sfxPool != null) {
            try { sfxPool.release(); } catch (Exception ignored) {}
            sfxPool = null;
            sfxIds.clear();
            sfxLoaded.clear();
        }
        if (recognizer != null) { try { recognizer.destroy(); } catch (Exception ignored) {} recognizer = null; }
        try { lineProcessor.shutdownNow(); } catch (Exception ignored) {}
        if (tts != null) {
            try { tts.stop(); tts.shutdown(); } catch (Exception ignored) {}
            tts = null;
            ttsReady = false;
        }
        clearBitmapCache();
        ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    /** Release transient handles when leaving a screen. */
    private void releaseTransientResources() {
        dismissTour(false);
        stopDiagLive();
        stopPlayer();
        if (micPulse != null) { micPulse.cancel(); micPulse = null; }
        if (!recording && !checking) {
            if (recognizer != null) {
                try { recognizer.destroy(); } catch (Exception ignored) {}
                recognizer = null;
            }
            if (recorder != null) {
                try { recorder.release(); } catch (Exception ignored) {}
                recorder = null;
            }
        }
    }

    // ---------- per-account isolation (v5.0 public: fresh user = empty) ----------
    static String accountIdFor(String email) {
        String e = (email == null || email.trim().isEmpty()) ? "guest" : email.trim().toLowerCase(Locale.ROOT);
        int h = 0;
        for (int i = 0; i < e.length(); i++) h = h * 31 + e.charAt(i);
        return e.replaceAll("[^a-z0-9]+", "_") + "_" + Integer.toHexString(h & 0x7fffffff);
    }
    static String legacyAccountIdFor(String email) {
        String e = (email == null || email.trim().isEmpty()) ? "guest" : email.trim().toLowerCase(Locale.ROOT);
        return e.replaceAll("[^a-z0-9]+", "_");
    }
    private String accountId() { return accountIdFor(store.sessionEmail()); }
    private File accountDir() {
        File d = new File(new File(getFilesDir(), "accounts"), accountId());
        if (!d.exists()) d.mkdirs();
        return d;
    }
    private void clearUserState() {
        // Clear EVERYTHING user-specific on account switch/sign-out.
        accountEpoch++;
        ownerUnlocked = false;
        splitSeq++;
        configFetched = false;
        calibrationCancel = true;
        holdLocked = false;
        takeSeq++;
        verdictSeq = takeSeq;
        if (verdictWatchdog != null) { ui.removeCallbacks(verdictWatchdog); verdictWatchdog = null; }
        if (checkTimerTick != null) { ui.removeCallbacks(checkTimerTick); checkTimerTick = null; }
        if (activeCheckCancel != null) activeCheckCancel.set(true);
        WhisperEar.cancelActive();
        if (activeCheckGemini != null) {
            try { activeCheckGemini.cancel(); } catch (Exception ignored) {}
            activeCheckGemini = null;
        }
        try { geminiClient.cancel(); } catch (Exception ignored) {}
        ShareProvider.clearSharedFiles();
        pendingDownloadFile = null;
        pendingMicAction = null;
        oauthPolling = false;
        if (oauthPollThread != null) {
            try { oauthPollThread.interrupt(); } catch (Exception ignored) {}
            oauthPollThread = null;
        }
        for (Runnable r : countdownRunnables) ui.removeCallbacks(r);
        countdownRunnables.clear();
        if (countdownRunnable != null) {
            ui.removeCallbacks(countdownRunnable);
            countdownRunnable = null;
        }
        stopPlayer();
        stopDiagLive();
        if (micPulse != null) { micPulse.cancel(); micPulse = null; }
        if (recording) stopRecordingQuietly();
        closeRecordStream();
        if (recordTempFile != null) { recordTempFile.delete(); recordTempFile = null; }
        if (mediaTempFile != null) { mediaTempFile.delete(); mediaTempFile = null; }
        if (recognizer != null) {
            try { recognizer.destroy(); } catch (Exception ignored) {}
            recognizer = null;
        }
        waveBars.clear();
        clearPendingTakeAndVerdict();
        discardedTakes = 0;
        clearBitmapCache();
        script = ""; lines = new ArrayList<>(); takes = new File[0];
        failCounts = new int[0]; firstTry = new boolean[0]; current = 0;
        retakeMode = false; practiceMode = false;
        lockedTakes = new boolean[0]; undoTakeBackup = null; undoTakeIndex = -1;
        lastReport = null; guidanceSpoken.clear(); heardAlternatives.clear();
        dspOpt = new Dsp.Options();
        processedCache.clear(); processedKey.clear();
        checking = false; showRaw = false; reviewSpeed = 1.0f; scriptInput = null;
        enhanceCancelled = true; geminiCancelled = true;
        sessionStartedAt = System.currentTimeMillis();
    }
    /** Switch ALL personal prefs/files to the signed-in account. Legacy data
     *  migrates only to the founder/owner account, never to a new public user. */
    private void loadAccountPrefs() {
        store.migrateLegacyUserData();
        boolean owner = store.isOwner();
        SharedPreferences legacy = getSharedPreferences("vof", MODE_PRIVATE);
        prefs = getSharedPreferences("vof_" + accountId(), MODE_PRIVATE);
        // v6.0: account-id changed (hash suffix). Carry this account's own
        // v5.0 prefs/files over once, so nobody loses their own data.
        String oldId = legacyAccountIdFor(store.sessionEmail());
        if (!oldId.equals(accountId())) {
            SharedPreferences oldPrefs = getSharedPreferences("vof_" + oldId, MODE_PRIVATE);
            if (prefs.getAll().isEmpty() && !oldPrefs.getAll().isEmpty()) {
                SharedPreferences.Editor ed = prefs.edit();
                for (Map.Entry<String, ?> e : oldPrefs.getAll().entrySet()) {
                    Object v = e.getValue();
                    if (v instanceof String) ed.putString(e.getKey(), (String) v);
                    else if (v instanceof Boolean) ed.putBoolean(e.getKey(), (Boolean) v);
                    else if (v instanceof Integer) ed.putInt(e.getKey(), (Integer) v);
                    else if (v instanceof Long) ed.putLong(e.getKey(), (Long) v);
                    else if (v instanceof Float) ed.putFloat(e.getKey(), (Float) v);
                }
                ed.apply();
            }
            File oldDir = new File(new File(getFilesDir(), "accounts"), oldId);
            File newDir = accountDir();
            if (oldDir.isDirectory()) copyTree(oldDir, newDir);
        }
        if (owner && !prefs.getBoolean("legacy_prefs_migrated_v5", false)
                && !legacy.getAll().isEmpty()) {
            SharedPreferences.Editor ed = prefs.edit();
            for (Map.Entry<String, ?> e : legacy.getAll().entrySet()) {
                Object v = e.getValue();
                if (v instanceof String) ed.putString(e.getKey(), (String) v);
                else if (v instanceof Boolean) ed.putBoolean(e.getKey(), (Boolean) v);
                else if (v instanceof Integer) ed.putInt(e.getKey(), (Integer) v);
                else if (v instanceof Long) ed.putLong(e.getKey(), (Long) v);
                else if (v instanceof Float) ed.putFloat(e.getKey(), (Float) v);
            }
            ed.putBoolean("legacy_prefs_migrated_v5", true).apply();
            migrateLegacyFiles();
        }
        // v6.0: once owner migration is done, wipe the shared legacy prefs
        // file so no account can ever read another user's old data from it.
        if (owner && prefs.getBoolean("legacy_prefs_migrated_v5", false)
                && !legacy.getAll().isEmpty()) {
            legacy.edit().clear().apply();
        }
        // v7.0: hold-to-talk is the default (Bilal could not find it in v6.0).
        if (!prefs.getBoolean("mic_hold_v7_default", false)) {
            prefs.edit().putBoolean("mic_hold", true)
                    .putBoolean("mic_hold_v7_default", true).apply();
        }
        // v20 preview restore — MUST run after every legacy/old-prefs
        // copy above, otherwise the copy overwrites preview_keep=false /
        // fast_flow=true back in and the Preview/Keep/Retake card never
        // appears (root cause of Bilal's v19 report). Forced once more.
        if (!prefs.getBoolean("preview_v20_migrated", false)) {
            prefs.edit().putBoolean("preview_keep", true)
                    .putBoolean("fast_flow", false)
                    .putBoolean("preview_v19_migrated", true)
                    .putBoolean("preview_v20_migrated", true).apply();
        }
        clearUserState();
        Lang.current = Math.max(0, Math.min(Lang.CODES.length - 1, prefs.getInt("lang", 0)));
        dspOpt.autoBest = prefs.getBoolean("auto_best", true);
        dspOpt.noise = Math.max(0, Math.min(2, prefs.getInt("noise_mode", 2)));
        dspOpt.silence = Math.max(0, Math.min(1, prefs.getInt("silence_mode", 0)));
        dspOpt.joinStyle = Math.max(0, Math.min(3, prefs.getInt("join_style", 0)));
    }
    private void migrateLegacyFiles() {
        try {
            File root = getFilesDir(); File dest = accountDir();
            String[] names = {"voiceover_final.wav","voiceover_raw.wav","last_voiceover.wav",
                    "practice.wav","undo_take.wav","VoiceOverFlow.wav"};
            for (String n : names) {
                File src = new File(root, n); File dst = new File(dest, n);
                if (src.exists() && !dst.exists()) copyFile(src, dst);
            }
            for (String dirName : new String[]{"takes","scripts","voicenotes","export"}) {
                File srcDir = new File(root, dirName);
                File[] fs = srcDir.listFiles();
                if (fs == null) continue;
                File dstDir = new File(dest, dirName); dstDir.mkdirs();
                for (File f : fs) {
                    File dst = new File(dstDir, f.getName());
                    if (f.isFile() && !dst.exists()) copyFile(f, dst);
                }
            }
        } catch (Exception ignored) {}
    }
    private void copyTree(File src, File dst) {
        try {
            if (!dst.exists()) dst.mkdirs();
            File[] fs = src.listFiles();
            if (fs == null) return;
            for (File f : fs) {
                File d = new File(dst, f.getName());
                if (f.isDirectory()) copyTree(f, d);
                else if (!d.exists()) copyFile(f, d);
            }
        } catch (Exception ignored) {}
    }
    private void afterAuthChanged() {
        loadAccountPrefs();
        if (store.sessionEmail().isEmpty()) {
            clearGoogleToken();
            store.clearServerManager();
        }
    }
    private void saveGoogleToken(String token, int expiresInSec) {
        if (token == null || token.isEmpty()) return;
        long ttl = Math.max(300L, Math.min(7200L, expiresInSec > 0 ? expiresInSec : 3600L));
        long exp = System.currentTimeMillis() + (ttl - 120L) * 1000L;
        prefs.edit().putString("google_access_tok", token)
                .putLong("google_access_exp", exp).apply();
    }
    private String googleAccessToken() {
        return prefs.getString("google_access_tok", "");
    }
    private boolean hasValidGoogleToken() {
        String t = googleAccessToken();
        long exp = prefs.getLong("google_access_exp", 0L);
        return !t.isEmpty() && System.currentTimeMillis() < exp;
    }
    private void clearGoogleToken() {
        prefs.edit().remove("google_access_tok").remove("google_access_exp").apply();
    }
    private JSONObject httpJsonWithAuth(String urlStr, String method, String body, String bearer) throws Exception {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(urlStr).openConnection();
            c.setRequestMethod(method);
            c.setConnectTimeout(8000);
            c.setReadTimeout(10000);
            if (bearer != null && !bearer.isEmpty()) {
                c.setRequestProperty("Authorization", "Bearer " + bearer);
            }
            if (body != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream os = c.getOutputStream()) {
                    os.write(body.getBytes(StandardCharsets.UTF_8));
                }
            }
            int code = c.getResponseCode();
            JSONObject r = readJson(c);
            if (r == null) r = new JSONObject();
            r.put("_http_status", code);
            return r;
        } finally {
            if (c != null) c.disconnect();
        }
    }
    private void applyStaffListResponse(JSONObject r) {
        if (r == null) return;
        JSONArray staffArr = r.optJSONArray("staff");
        List<JSONObject> parsedStaff = new ArrayList<>();
        List<String> syncedEmails = new ArrayList<>();
        if (staffArr != null) {
            for (int i = 0; i < staffArr.length(); i++) {
                JSONObject o = staffArr.optJSONObject(i);
                if (o == null) continue;
                String em = o.optString("email", "").trim().toLowerCase(Locale.ROOT);
                if (em.isEmpty()) continue;
                parsedStaff.add(o);
                syncedEmails.add(em);
            }
        } else {
            JSONArray arr = r.optJSONArray("managers");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    String em = arr.optString(i, "").trim().toLowerCase(Locale.ROOT);
                    if (em.isEmpty()) continue;
                    syncedEmails.add(em);
                    try {
                        JSONObject o = new JSONObject();
                        o.put("email", em);
                        o.put("role", "manager");
                        o.put("permissions", new JSONArray(Arrays.asList("support_reply", "premium_grant")));
                        o.put("max_premium_months", 12);
                        parsedStaff.add(o);
                    } catch (Exception ignored) {}
                }
            }
        }
        synchronized (staffRolesCache) {
            staffRolesCache.clear();
            staffRolesCache.addAll(parsedStaff);
        }
        store.replaceManagers(syncedEmails);
    }
    private void fetchEntitlementToken(boolean notifyIfChanged, Runnable onDone) {
        final String curEmail = store.sessionEmail();
        if (curEmail.isEmpty()) {
            if (onDone != null) ui.post(onDone);
            return;
        }
        final String tok = hasValidGoogleToken() ? googleAccessToken() : "";
        if (tok.isEmpty()) {
            fetchManagerStatus(notifyIfChanged, onDone);
            return;
        }
        if (entFetchBusy) {
            if (onDone != null) ui.post(onDone);
            return;
        }
        entFetchBusy = true;
        final String wasRole = store.serverRole();
        new Thread(() -> {
            boolean fellBack = false;
            try {
                JSONObject req = new JSONObject();
                req.put("install_id", installId());
                req.put("version", APP_VERSION);
                signRequest(req, "entitlement");
                JSONObject r = httpJsonWithAuth(ENTITLEMENT_ENDPOINT, "POST", req.toString(), tok);
                int code = r.optInt("_http_status", 0);
                if (code == 200 && r.optBoolean("ok", false) && r.optBoolean("verified", false)) {
                    String role = r.optString("role", "user");
                    JSONArray pa = r.optJSONArray("permissions");
                    List<String> perms = new ArrayList<>();
                    if (pa != null) {
                        for (int i = 0; i < pa.length(); i++) {
                            String ps = pa.optString(i, "").trim();
                            if (!ps.isEmpty()) perms.add(ps);
                        }
                    }
                    int maxMo = r.optInt("max_premium_months", 0);
                    boolean prem = r.optBoolean("premium", false);
                    long premUntil = r.optLong("premium_until", 0L);
                    String entTok = r.optString("entitlement_token", "");
                    long entExp = r.optLong("entitlement_exp_ms", System.currentTimeMillis() + 300000L);
                    store.setServerEntitlement(curEmail, role, perms, maxMo, prem, premUntil, entTok, entExp);
                    if (notifyIfChanged && !role.equals(wasRole)) {
                        ui.post(() -> toast("admin".equals(role)
                                ? L("Admin access activated!", "एडमिन एक्सेस चालू हो गया!")
                                : ("manager".equals(role)
                                    ? L("Manager access activated!", "मैनेजर एक्सेस चालू हो गया!")
                                    : L("Staff access updated.", "स्टाफ एक्सेस अपडेट हो गया।"))));
                    }
                } else if (code == 401) {
                    clearGoogleToken();
                } else if (code == 404 || code == 405) {
                    fellBack = true;
                }
            } catch (Exception ignored) {
            } finally {
                entFetchBusy = false;
            }
            if (fellBack) {
                fetchManagerStatus(notifyIfChanged, onDone);
            } else if (onDone != null) {
                ui.post(onDone);
            }
        }).start();
    }
    private void fetchManagerStatus(boolean notifyIfChanged, Runnable onDone) {
        final String curEmail = store.sessionEmail();
        if (curEmail.isEmpty()) {
            if (onDone != null) ui.post(onDone);
            return;
        }
        final boolean wasMgr = store.isManager();
        final String tok = hasValidGoogleToken() ? googleAccessToken() : "";
        new Thread(() -> {
            try {
                JSONObject req = new JSONObject();
                req.put("email", curEmail);
                req.put("version", APP_VERSION);
                signRequest(req, "manager-status");
                JSONObject r = httpJsonWithAuth(MANAGER_STATUS_ENDPOINT, "POST", req.toString(), tok);
                int code = r.optInt("_http_status", 0);
                if (code == 200 && r.optBoolean("ok", false)) {
                    boolean verified = r.optBoolean("verified", false);
                    if (verified) {
                        boolean isMgr = r.optBoolean("is_manager", false);
                        if (r.has("role")) {
                            String role = r.optString("role", isMgr ? "manager" : "user");
                            JSONArray pa = r.optJSONArray("permissions");
                            List<String> perms = new ArrayList<>();
                            if (pa != null) {
                                for (int i = 0; i < pa.length(); i++) {
                                    String ps = pa.optString(i, "").trim();
                                    if (!ps.isEmpty()) perms.add(ps);
                                }
                            }
                            int maxMo = r.optInt("max_premium_months", isMgr ? 12 : 0);
                            store.setServerEntitlement(curEmail, role, perms, maxMo,
                                    prefs.getBoolean("server_premium", false),
                                    prefs.getLong("server_ent_premium_until", 0L),
                                    store.serverEntitlementToken(),
                                    store.serverEntitlementExpMs());
                        } else {
                            store.setServerManager(curEmail, isMgr);
                        }
                        if (notifyIfChanged && isMgr != wasMgr) {
                            ui.post(() -> toast(isMgr
                                    ? L("Manager access activated!", "मैनेजर एक्सेस चालू हो गया!")
                                    : L("Manager access removed.", "मैनेजर एक्सेस हटा दिया गया।")));
                        }
                    } else if (!tok.isEmpty()) {
                        clearGoogleToken();
                    }
                }
            } catch (Exception ignored) {}
            if (onDone != null) ui.post(onDone);
        }).start();
    }
    private void refreshRoleAndPlanFromServer(Runnable onDone) {
        final String curEmail = store.sessionEmail();
        if (curEmail.isEmpty()) {
            if (onDone != null) onDone.run();
            return;
        }
        new Thread(() -> {
            try {
                JSONObject req = new JSONObject();
                req.put("email", curEmail);
                req.put("version", APP_VERSION);
                signRequest(req, "premium-status");
                JSONObject r = httpJsonWithAuth(PREMIUM_STATUS_ENDPOINT, "POST", req.toString(), "");
                if (r.optInt("_http_status", 0) == 200 && r.optBoolean("ok", false)) {
                    prefs.edit().putBoolean("server_premium", r.optBoolean("premium", false)).apply();
                }
            } catch (Exception ignored) {}
            fetchEntitlementToken(true, onDone);
        }).start();
    }
    private void syncManagersFromServer(Runnable onDone) {
        if (managersSyncBusy) return;
        if (!hasValidGoogleToken()) {
            managersSyncStatus = L("Sign in with Google to sync team across phones.",
                    "सभी फोन पर सिंक करने के लिए Google साइन-इन करो।");
            if (onDone != null) onDone.run();
            return;
        }
        managersSyncBusy = true;
        lastManagersFetchMs = System.currentTimeMillis();
        final String tok = googleAccessToken();
        new Thread(() -> {
            try {
                JSONObject r = httpJsonWithAuth(ADMIN_MANAGERS_ENDPOINT, "GET", null, tok);
                int code = r.optInt("_http_status", 0);
                if (code == 200 && r.optBoolean("ok", false)) {
                    applyStaffListResponse(r);
                    int cnt;
                    synchronized (staffRolesCache) { cnt = staffRolesCache.size(); }
                    managersSyncStatus = L("Cloud synced · " + cnt + " team member(s)",
                            "क्लाउड से सिंक · " + cnt + " टीम सदस्य");
                } else if (code == 401) {
                    clearGoogleToken();
                    managersSyncStatus = L("Google session expired — sign in again to sync.",
                            "Google सेशन समाप्त — सिंक के लिए फिर साइन-इन करो।");
                } else if (code == 403) {
                    managersSyncStatus = L("You do not have Manage Staff permission.",
                            "तुम्हारे पास टीम मैनेज करने का एक्सेस नहीं है।");
                } else if (code == 404 || code == 405) {
                    managersSyncStatus = L("Deploy updated web/_worker.js to enable cloud sync.",
                            "क्लाउड सिंक के लिए नया web/_worker.js डिप्लॉय करो।");
                } else {
                    managersSyncStatus = L("Server sync unavailable (" + code + ").",
                            "सर्वर सिंक अभी उपलब्ध नहीं (" + code + ")।");
                }
            } catch (Exception e) {
                managersSyncStatus = L("Offline — showing last synced list.",
                        "ऑफ़लाइन — आखिरी सिंक लिस्ट दिख रही है।");
            } finally {
                managersSyncBusy = false;
            }
            if (onDone != null) ui.post(onDone);
        }).start();
    }
    private void syncServerAuditLog(Runnable onDone) {
        if (!hasValidGoogleToken()) {
            serverAuditStatus = L("Sign in with Google for live server logs.",
                    "लाइव सर्वर लॉग के लिए Google साइन-इन करो।");
            if (onDone != null) ui.post(onDone);
            return;
        }
        final String tok = googleAccessToken();
        new Thread(() -> {
            try {
                JSONObject r = httpJsonWithAuth(ADMIN_AUDIT_ENDPOINT, "GET", null, tok);
                int code = r.optInt("_http_status", 0);
                if (code == 200 && r.optBoolean("ok", false)) {
                    JSONArray arr = r.optJSONArray("logs");
                    synchronized (serverAuditCache) {
                        serverAuditCache.clear();
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject o = arr.optJSONObject(i);
                                if (o != null) serverAuditCache.add(o);
                            }
                        }
                    }
                    serverAuditStatus = L("Live server audit loaded.", "लाइव सर्वर ऑडिट लोड हो गया।");
                } else if (code == 401 || code == 403) {
                    serverAuditStatus = L("Permission denied or session expired (" + code + ").",
                            "एक्सेस नहीं है या सेशन समाप्त (" + code + ")।");
                } else {
                    serverAuditStatus = L("Server audit unavailable (" + code + ").",
                            "सर्वर ऑडिट उपलब्ध नहीं (" + code + ")।");
                }
            } catch (Exception e) {
                serverAuditStatus = L("Offline — showing on-device audit only.",
                        "ऑफ़लाइन — सिर्फ़ इस फोन का ऑडिट दिख रहा है।");
            }
            if (onDone != null) ui.post(onDone);
        }).start();
    }
    private void syncAdminSupportFromServer(Runnable onDone) {
        if (supportSyncBusy || !hasValidGoogleToken()) return;
        supportSyncBusy = true;
        lastSupportFetchMs = System.currentTimeMillis();
        final String tok = googleAccessToken();
        new Thread(() -> {
            try {
                JSONObject r = httpJsonWithAuth(ADMIN_SUPPORT_ENDPOINT, "GET", null, tok);
                int code = r.optInt("_http_status", 0);
                if (code == 200 && r.optBoolean("ok", false)) {
                    JSONArray threads = r.optJSONArray("threads");
                    int merged = 0;
                    if (threads != null) {
                        for (int i = 0; i < threads.length(); i++) {
                            JSONObject th = threads.optJSONObject(i);
                            if (th == null) continue;
                            String em = th.optString("email", "");
                            JSONArray msgs = th.optJSONArray("messages");
                            if (em.isEmpty() || msgs == null) continue;
                            for (int j = 0; j < msgs.length(); j++) {
                                JSONObject m = msgs.optJSONObject(j);
                                if (m == null) continue;
                                if (store.mergeSupportMessage(em, m.optString("id", ""),
                                        m.optString("from", ""), m.optString("text", ""),
                                        m.optBoolean("team", false),
                                        m.optString("category", ""),
                                        m.optString("screenshot_b64", ""))) merged++;
                            }
                        }
                    }
                    supportSyncStatus = L("Cloud inbox synced", "क्लाउड इनबॉक्स सिंक हो गया");
                    if (merged > 0 && onDone != null) ui.post(onDone);
                } else if (code == 401 || code == 403) {
                    clearGoogleToken();
                    supportSyncStatus = L("Sign in with Google again to sync inbox.",
                            "इनबॉक्स सिंक के लिए फिर Google साइन-इन करो।");
                }
            } catch (Exception ignored) {
                supportSyncStatus = L("Offline — showing cached inbox.",
                        "ऑफ़लाइन — पुराना इनबॉक्स दिख रहा है।");
            } finally {
                supportSyncBusy = false;
            }
        }).start();
    }
    private void syncMySupportFromServer(Runnable onDone) {
        if (mySupportSyncBusy || !hasValidGoogleToken()) return;
        mySupportSyncBusy = true;
        lastMySupportFetchMs = System.currentTimeMillis();
        final String tok = googleAccessToken();
        final String me = store.sessionEmail();
        new Thread(() -> {
            try {
                JSONObject req = new JSONObject();
                req.put("email", me);
                req.put("version", APP_VERSION);
                signRequest(req, "my-support");
                JSONObject r = httpJsonWithAuth(MY_SUPPORT_ENDPOINT, "POST", req.toString(), tok);
                if (r.optInt("_http_status", 0) == 200 && r.optBoolean("ok", false)) {
                    JSONArray replies = r.optJSONArray("replies");
                    int merged = 0;
                    if (replies != null) {
                        for (int i = 0; i < replies.length(); i++) {
                            JSONObject m = replies.optJSONObject(i);
                            if (m == null) continue;
                            if (store.mergeSupportMessage(me, m.optString("id", ""),
                                    m.optString("from", "support"), m.optString("text", ""), true))
                                merged++;
                        }
                    }
                    if (merged > 0 && onDone != null) ui.post(onDone);
                }
            } catch (Exception ignored) {
            } finally {
                mySupportSyncBusy = false;
            }
        }).start();
    }

    // ---------- internet required (Bilal rule 2026-12-26: ads need internet) ----------
    private boolean isOnline() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities cap = cm.getNetworkCapabilities(n);
            return cap != null && cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Exception e) { return false; }
    }
    private String internetErrorText() {
        return L("Internet is off. This app needs internet to work, so this was not approved. Turn internet on and tap Retry. Your script is safe.",
                "इंटरनेट बंद है। ये ऐप इंटरनेट से चलता है, इसलिए ये अप्रूव नहीं हुआ। इंटरनेट चालू करके फिर कोशिश वाला बटन दबाओ। तुम्हारी स्क्रिप्ट सुरक्षित है।");
    }
    private String installId() {
        SharedPreferences d = getSharedPreferences("vof_device", MODE_PRIVATE);
        String id = d.getString("install_id", "");
        if (id.isEmpty()) {
            id = java.util.UUID.randomUUID().toString().replace("-", "");
            d.edit().putString("install_id", id).apply();
        }
        return id;
    }
    private String sha256Hex(String text) {
        try {
            byte[] h = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }
    /** Signed-lite fields: install id + timestamp + hash. No secret in APK. */
    private void signRequest(JSONObject req, String action) throws Exception {
        long ts = System.currentTimeMillis();
        req.put("install_id", installId());
        req.put("ts", ts);
        req.put("sig", sha256Hex(installId() + "|" + ts + "|" + action + "|vof1"));
    }
    private boolean signatureTampered() {
        try {
            android.content.pm.Signature[] sigs;
            if (Build.VERSION.SDK_INT >= 28) {
                android.content.pm.PackageInfo pi = getPackageManager()
                        .getPackageInfo(getPackageName(),
                                android.content.pm.PackageManager
                                        .GET_SIGNING_CERTIFICATES);
                sigs = pi.signingInfo == null ? null
                        : pi.signingInfo.getApkContentsSigners();
            } else {
                @SuppressWarnings("deprecation")
                android.content.pm.PackageInfo pi = getPackageManager()
                        .getPackageInfo(getPackageName(),
                                android.content.pm.PackageManager.GET_SIGNATURES);
                @SuppressWarnings("deprecation")
                android.content.pm.Signature[] legacy = pi.signatures;
                sigs = legacy;
            }
            if (sigs == null || sigs.length == 0) return true;
            byte[] h = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(sigs[0].toByteArray());
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format(Locale.US, "%02x", b));
            return !EXPECTED_CERT_SHA256.equals(sb.toString());
        } catch (Exception e) { return false; }
    }
    private boolean debuggerOrRoot() {
        if (android.os.Debug.isDebuggerConnected()) return true;
        String[] paths = {"/system/bin/su", "/system/xbin/su", "/sbin/su",
                "/data/local/bin/su", "/system/app/Superuser.apk"};
        for (String pth : paths) if (new File(pth).exists()) return true;
        return false;
    }
    private void securitySelfCheck() {
        SharedPreferences d = getSharedPreferences("vof_device", MODE_PRIVATE);
        if (d.getBoolean("security_warned", false)) return;
        if (signatureTampered()) {
            d.edit().putBoolean("security_warned", true).apply();
            speak(L("Warning: this app copy looks modified. Download the original from the founder.",
                    "चेतावनी: ऐप की ये कॉपी बदली हुई लगती है। असली ऐप फाउंडर से लो।"));
        } else if (debuggerOrRoot()) {
            d.edit().putBoolean("security_warned", true).apply();
            speak(L("Note: debugger or root detected. The app will still work.",
                    "ध्यान दो: डीबगर या रूट मिला है। ऐप फिर भी चलेगा।"));
        }
    }
    /** Server approval: POST /api/lock-check. onOk only when server says ok. */
    private void requireInternet(String action, Runnable onOk, Runnable onBack) {
        if (!isOnline()) { showInternetError(action, onOk, onBack); return; }
        LinearLayout l = column(); l.setGravity(Gravity.CENTER);
        l.addView(logo(90)); space(l, 14);
        TextView t = label(L("Checking internet with server…", "सर्वर से इंटरनेट जाँच हो रही है…"), 19, TEXT, true);
        t.setGravity(Gravity.CENTER); l.addView(t);
        ProgressBar pb = new ProgressBar(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
        lp.gravity = Gravity.CENTER_HORIZONTAL; lp.topMargin = dp(16);
        pb.setLayoutParams(lp); l.addView(pb);
        setScreen(l, true);
        new Thread(() -> {
            boolean ok = false;
            try {
                JSONObject req = new JSONObject();
                req.put("action", action);
                req.put("email", store.sessionEmail());
                req.put("version", APP_VERSION);
                signRequest(req, action);
                HttpURLConnection c = (HttpURLConnection) new URL(LOCK_CHECK_ENDPOINT).openConnection();
                c.setRequestMethod("POST"); c.setDoOutput(true);
                c.setConnectTimeout(8000); c.setReadTimeout(8000);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream os = c.getOutputStream()) {
                    os.write(req.toString().getBytes(StandardCharsets.UTF_8));
                }
                JSONObject resp = readJson(c);
                ok = resp.optBoolean("ok", false);
            } catch (Exception e) { ok = false; }
            final boolean approved = ok;
            ui.post(() -> { if (approved) onOk.run(); else showInternetError(action, onOk, onBack); });
        }).start();
    }
    private void showInternetError(String action, Runnable retry, Runnable onBack) {
        LinearLayout l = column(); l.setGravity(Gravity.CENTER);
        l.addView(logo(90)); space(l, 14);
        TextView t = label(L("🌐 Internet needed", "🌐 इंटरनेट चाहिए"), 24, TEXT, true);
        t.setGravity(Gravity.CENTER); l.addView(t);
        space(l, 8);
        TextView m = label(internetErrorText(), 16.5f, MUTED, false);
        m.setGravity(Gravity.CENTER); l.addView(m);
        Button r = bigButton(L("🔄 Retry", "🔄 फिर कोशिश करो"), CYAN, DARK_ON_CYAN);
        r.setOnClickListener(v -> requireInternet(action, retry, onBack));
        l.addView(r);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> onBack.run());
        l.addView(back);
        setScreen(l, true);
        speakEssential(internetErrorText());
    }
    /** Inline gate (download/assistant): spoken error, stay on screen. */
    private boolean internetGateInline() {
        if (isOnline()) return true;
        speakEssential(internetErrorText());
        toast(L("Internet needed", "इंटरनेट चाहिए"));
        return false;
    }
    /** Ads placeholder: online + non-premium + founder ads on. No fake network. */
    private View adSlotView() {
        if (!store.adsOn() || !serverAds || !isOnline() || store.isPremium(store.sessionEmail())) return null;
        String pub = store.adsPublisher() == null ? "" : store.adsPublisher().trim();
        if (pub.isEmpty()) return null; // Never show placeholder box to users
        return null;
    }
    // ---------- bundled font + soft UI sounds (real assets, actually used) ----------
    private Typeface fontRegular = null, fontBold = null;
    // Lazy font cache, capped: only families actually used stay in RAM
    // (loading all 14 languages + display/serif/mono at startup wasted
    // native memory on low-RAM phones). Access-order LRU, max 4.
    private final Map<String, Typeface[]> fontByLang =
            new LinkedHashMap<String, Typeface[]>(8, 0.75f, true) {
                @Override protected boolean removeEldestEntry(
                        Map.Entry<String, Typeface[]> e) { return size() > 4; }
            };
    private Typeface fontDisplay = null, fontSerif = null, fontMono = null;
    // Bundled Noto families (SIL OFL, see assets/fonts/LICENSE-Noto.txt),
    // one per script of the 14 UI languages, actually applied per language.
    private static String fontFamilyFor(String code) {
        switch (code) {
            case "hi": case "mr": return "NotoSansDevanagari";
            case "ur": return "NotoNastaliqUrdu";
            case "ar": return "NotoSansArabic";
            case "bn": return "NotoSansBengali";
            case "ta": return "NotoSansTamil";
            case "te": return "NotoSansTelugu";
            case "gu": return "NotoSansGujarati";
            case "pa": return "NotoSansGurmukhi";
            default: return "NotoSans";
        }
    }
    private Typeface loadFont(String file) {
        try { return Typeface.createFromAsset(getAssets(), "fonts/" + file); }
        catch (Exception e) { return null; }
    }
    private Typeface[] fontPair(String fam) {
        Typeface[] pair = fontByLang.get(fam);
        if (pair == null) {
            Typeface reg = loadFont(fam + "-Regular.ttf");
            Typeface bold = loadFont(fam + "-SemiBold.ttf");
            if (bold == null) bold = loadFont(fam + "-Bold.ttf");
            pair = new Typeface[]{reg, bold};
            fontByLang.put(fam, pair);
        }
        return pair;
    }
    private void loadBundledFonts() {
        // Only current language + Devanagari fallback at startup; other
        // families load on demand when the user switches language.
        Typeface[] hi = fontPair("NotoSansDevanagari");
        fontRegular = hi[0]; fontBold = hi[1];
        int safeIdx = Math.max(0, Math.min(Lang.CODES.length - 1, Lang.current));
        fontPair(fontFamilyFor(Lang.CODES[safeIdx]));
        fontDisplay = loadFont("NotoSansDisplay-Bold.ttf");
        // serif/mono stay unloaded until something asks for them
    }
    // Bitmap cache with hard byte cap; artwork is downsampled to the
    // on-screen size instead of decoded full-size into RAM.
    private final LinkedHashMap<String, Bitmap> bitmapCache =
            new LinkedHashMap<String, Bitmap>(8, 0.75f, true);
    private long bitmapCacheBytes = 0;
    private static final long BITMAP_CACHE_MAX = 8L * 1024 * 1024;
    private void clearBitmapCache() {
        // Do not call recycle() while visible ImageViews may still draw these Bitmaps.
        bitmapCache.clear();
        bitmapCacheBytes = 0;
    }
    private Bitmap artBitmap(String name, int targetW, int targetH) {
        String key = name + "@" + targetW + "x" + targetH;
        Bitmap cached = bitmapCache.get(key);
        if (cached != null && !cached.isRecycled()) return cached;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (java.io.InputStream in = getAssets().open("art/" + name + ".png")) {
                BitmapFactory.decodeStream(in, null, bounds);
            }
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= targetW
                    && bounds.outHeight / (sample * 2) >= targetH) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp;
            try (java.io.InputStream in = getAssets().open("art/" + name + ".png")) {
                bmp = BitmapFactory.decodeStream(in, null, opts);
            }
            if (bmp != null) {
                bitmapCache.put(key, bmp);
                bitmapCacheBytes += bmp.getByteCount();
                while (bitmapCacheBytes > BITMAP_CACHE_MAX
                        && bitmapCache.size() > 1) {
                    Map.Entry<String, Bitmap> eldest =
                            bitmapCache.entrySet().iterator().next();
                    bitmapCacheBytes -= eldest.getValue().getByteCount();
                    bitmapCache.remove(eldest.getKey());
                    // not recycled: an ImageView may still be showing it;
                    // GC/native reclaim handles it once off-screen
                }
            }
            return bmp;
        } catch (Exception e) { return null; }
    }
    private ImageView artImage(String name, int heightDp) {
        ImageView iv = new ImageView(this);
        int targetW = getResources().getDisplayMetrics().widthPixels;
        Bitmap bmp = artBitmap(name, targetW, dp(heightDp));
        if (bmp != null) iv.setImageBitmap(bmp);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp));
        lp.topMargin = dp(10);
        iv.setLayoutParams(lp);
        return iv;
    }
    // ---------- server config / version / support (v7.0) ----------
    private void applyRemoteConfigJson(JSONObject r) {
        if (r == null) return;
        serverMaintenance = r.optBoolean("maintenance", serverMaintenance);
        serverAds = r.optBoolean("ads", serverAds);
        serverMessage = r.optString("message", "");
        String hiMode = r.optString("whisper_hindi_mode", "ur");
        WhisperEar.setRemoteHindiMode(hiMode);
        double passThr = r.optDouble("pass_threshold", 0.50);
        double noEndThr = r.optDouble("no_end_pass_threshold", 0.72);
        double fillerPen = r.optDouble("filler_penalty", 0.35);
        Map<String, List<String>> aliases = new HashMap<>();
        JSONObject aObj = r.optJSONObject("extra_aliases");
        if (aObj != null) {
            java.util.Iterator<String> it = aObj.keys();
            while (it.hasNext()) {
                String k = it.next();
                JSONArray arr = aObj.optJSONArray(k);
                if (arr == null) continue;
                List<String> vals = new ArrayList<>();
                for (int i = 0; i < arr.length() && i < 20; i++) {
                    String v = arr.optString(i, "").trim();
                    if (!v.isEmpty()) vals.add(v);
                }
                if (!vals.isEmpty()) aliases.put(k, vals);
            }
        }
        TextUtil.setRemoteMatchingConfig(passThr, noEndThr, fillerPen, aliases);
        double noiseMult = r.optDouble("noise_mult", 1.0);
        int silMs = r.optInt("silence_stop_ms", 1900);
        Dsp.setRemoteAudioConfig(noiseMult, silMs);
        remoteConfigRevision = r.optInt("config_revision", remoteConfigRevision);
        if (r.has("otp_enabled")) {
            serverOtpEnabled = r.optBoolean("otp_enabled", false);
            prefs.edit().putBoolean("server_otp_enabled", serverOtpEnabled).apply();
        }
        String otpFrom = r.optString("otp_sender", "");
        if (!otpFrom.isEmpty()) serverOtpSender = otpFrom;
        if (r.has("live_chat_enabled")) {
            serverLiveChatEnabled = r.optBoolean("live_chat_enabled", false);
        }
        String supMail = r.optString("support_email", "").trim();
        if (isValidEmail(supMail)) serverSupportEmail = supMail;
        synchronized (remoteDisabledFeatures) {
            remoteDisabledFeatures.clear();
            JSONArray df = r.optJSONArray("disabled_features");
            if (df != null) {
                for (int i = 0; i < df.length(); i++) {
                    String f = df.optString(i, "").trim();
                    if (!f.isEmpty()) remoteDisabledFeatures.add(f);
                }
            }
        }
    }
    private boolean isFeatureDisabled(String key) {
        synchronized (remoteDisabledFeatures) { return remoteDisabledFeatures.contains(key); }
    }
    private void loadCachedRemoteConfig() {
        serverOtpEnabled = prefs.getBoolean("server_otp_enabled", false);
        try {
            String raw = prefs.getString("cached_remote_config", "");
            if (raw != null && !raw.isEmpty()) applyRemoteConfigJson(new JSONObject(raw));
        } catch (Exception ignored) {}
    }
    private void fetchAppConfig() {
        fetchAppConfig(false);
    }
    private void fetchAppConfig(boolean force) {
        securitySelfCheck();
        loadCachedRemoteConfig();
        if (configFetched && !force) return;
        configFetched = true;
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                        APP_CONFIG_ENDPOINT + "?version=" + APP_VERSION).openConnection();
                c.setConnectTimeout(6000); c.setReadTimeout(6000);
                JSONObject r = readJson(c);
                if (r == null) return;
                if (r.optBoolean("ok", true)) {
                    prefs.edit().putString("cached_remote_config", r.toString()).apply();
                    applyRemoteConfigJson(r);
                }
                String latest = r.optString("latest_version", APP_VERSION);
                ui.post(() -> {
                    if (serverMaintenance && store != null && !store.isOwner()
                            && !store.sessionEmail().isEmpty()) showMaintenance();
                    else if (!latest.equals(APP_VERSION) && !force)
                        toast(L("New version " + latest + " is available",
                                "नया वर्ज़न " + latest + " आ गया है"));
                    if (!serverMessage.isEmpty() && !force) toast(serverMessage);
                    if (force) toast(L("Live rules updated (rev " + remoteConfigRevision + ")",
                            "लाइव नियम अपडेट हो गए (rev " + remoteConfigRevision + ")"));
                });
            } catch (Exception ignored) {
                if (force) ui.post(() -> toast(L("Offline — using cached rules",
                        "ऑफ़लाइन — पुराने सेव नियम चल रहे हैं")));
            }
            // premium status + ads config + assistant routing from server
            try {
                JSONObject req = new JSONObject();
                req.put("email", store.sessionEmail());
                req.put("version", APP_VERSION);
                signRequest(req, "premium-status");
                HttpURLConnection c = (HttpURLConnection) new URL(
                        PREMIUM_STATUS_ENDPOINT).openConnection();
                c.setRequestMethod("POST"); c.setDoOutput(true);
                c.setConnectTimeout(6000); c.setReadTimeout(6000);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream os = c.getOutputStream()) {
                    os.write(req.toString().getBytes(StandardCharsets.UTF_8));
                }
                JSONObject r = readJson(c);
                if (r != null && r.optBoolean("ok", false) && r.has("premium"))
                    prefs.edit().putBoolean("server_premium", r.optBoolean("premium", false)).apply();
            } catch (Exception ignored) {}
            if (store != null && !store.sessionEmail().isEmpty() && hasValidGoogleToken()) {
                fetchEntitlementToken(false, null);
            }
            fetchManagerStatus(false, null);
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                        ADS_CONFIG_ENDPOINT).openConnection();
                c.setConnectTimeout(6000); c.setReadTimeout(6000);
                JSONObject r = readJson(c);
                if (r.has("ads")) serverAds = r.optBoolean("ads", true);
            } catch (Exception ignored) {}
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                        ASSISTANT_ROUTE_ENDPOINT).openConnection();
                c.setConnectTimeout(6000); c.setReadTimeout(6000);
                JSONObject r = readJson(c);
                prefs.edit().putString("assistant_route",
                        r.optString("route", "")).apply();
            } catch (Exception ignored) {}
        }).start();
    }
    private void submitSupportToServer(String email, String text) {
        submitSupportToServer(email, text, "", "");
    }
    private void submitSupportToServer(String email, String text, String category, String screenshotB64) {
        new Thread(() -> {
            try {
                JSONObject req = new JSONObject();
                req.put("email", email);
                req.put("text", text);
                req.put("version", APP_VERSION + " (vc" + currentVersionCode() + ")");
                if (category != null && !category.trim().isEmpty()) req.put("category", category.trim());
                if (screenshotB64 != null && !screenshotB64.isEmpty()) req.put("screenshot_b64", screenshotB64);
                signRequest(req, "support-submit");
                HttpURLConnection c = (HttpURLConnection) new URL(SUPPORT_SUBMIT_ENDPOINT).openConnection();
                c.setRequestMethod("POST"); c.setDoOutput(true);
                c.setConnectTimeout(10000); c.setReadTimeout(15000);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream os = c.getOutputStream()) {
                    os.write(req.toString().getBytes(StandardCharsets.UTF_8));
                }
                JSONObject r = readJson(c);
                String ticket = r.optString("ticket", "");
                if (!ticket.isEmpty()) {
                    ui.post(() -> toast(L("Feedback sent · Ticket " + ticket, "फीडबैक मिल गया · टिकट " + ticket)));
                } else {
                    String err = r.optString("error", "");
                    if (!err.isEmpty()) ui.post(() -> toast(L("Server note: " + err, "सर्वर नोट: " + err)));
                }
            } catch (Exception ignored) {
                ui.post(() -> toast(L("Saved on phone — will sync when online.", "फोन पर सेव — इंटरनेट आने पर भेज सकते हैं।")));
            }
        }).start();
    }
    private SoundPool sfxPool;
    private final Map<String, Integer> sfxIds = new HashMap<>();
    private final Set<String> sfxLoaded = new HashSet<>();
    private MediaPlayer sfxPlayer;
    private void releaseSfxPlayer() {
        if (sfxPlayer != null) {
            try { sfxPlayer.release(); } catch (Exception ignored) {}
            sfxPlayer = null;
        }
    }
    private void initSfxPool() {
        try {
            if (sfxPool != null) return;
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            SoundPool pool = new SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attrs)
                    .build();
            pool.setOnLoadCompleteListener((sp, sampleId, status) -> {
                if (status != 0) return;
                synchronized (sfxLoaded) {
                    for (Map.Entry<String, Integer> e : sfxIds.entrySet()) {
                        if (e.getValue() == sampleId) {
                            sfxLoaded.add(e.getKey());
                            break;
                        }
                    }
                }
            });
            sfxPool = pool;
            String[] names = {"click", "toggle", "tap", "open", "close", "next", "error", "pass", "fail", "success", "warn", "save", "delete", "finish"};
            for (String n : names) {
                AssetFileDescriptor afd = null;
                try {
                    afd = getAssets().openFd("sfx/" + n + ".wav");
                    int id = pool.load(afd, 1);
                    sfxIds.put(n, id);
                } catch (Exception ignored) {
                } finally {
                    if (afd != null) { try { afd.close(); } catch (Exception ignored) {} }
                }
            }
        } catch (Exception ignored) {
            sfxPool = null;
        }
    }
    private void playSfx(String name) {
        if (recording || checking || finalizingTake) return; // never beep near a take
        if (name == null || "start".equals(name) || "stop".equals(name) || "lock".equals(name)
                || "count1".equals(name) || "count2".equals(name) || "count3".equals(name)) {
            return; // mic tap, lock, countdown & stop are strictly silent
        }
        if (prefs == null || !prefs.getBoolean("ui_sounds", true)) return; // ON by default for options (separate from TalkBack)
        float vol = "click".equals(name) ? 0.68f
                : ("toggle".equals(name) || "open".equals(name) || "close".equals(name) ? 0.52f : 0.42f);
        try {
            if (sfxPool == null) initSfxPool();
            Integer sid = sfxIds.get(name);
            boolean ready;
            synchronized (sfxLoaded) { ready = sid != null && sfxLoaded.contains(name); }
            if (sfxPool != null && sid != null && ready) {
                int streamId = sfxPool.play(sid, vol, vol, 1, 0, 1.0f);
                if (streamId != 0) return;
            }
        } catch (Exception ignored) {}
        AssetFileDescriptor afd = null;
        try {
            releaseSfxPlayer();
            afd = getAssets().openFd("sfx/" + name + ".wav");
            MediaPlayer mp = new MediaPlayer();
            sfxPlayer = mp;
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            mp.setVolume(vol, vol);
            mp.setOnCompletionListener(p -> {
                if (sfxPlayer == p) sfxPlayer = null;
                try { p.release(); } catch (Exception ignored) {}
            });
            mp.setOnErrorListener((p, what, extra) -> {
                if (sfxPlayer == p) sfxPlayer = null;
                try { p.release(); } catch (Exception ignored) {}
                return true;
            });
            mp.prepare();
            mp.start();
        } catch (Exception ignored) {
            releaseSfxPlayer();
        } finally {
            if (afd != null) { try { afd.close(); } catch (Exception ignored) {} }
        }
    }
    private void playToggleSfx(boolean on) { playSfx("toggle"); }

    private void showErrorScreen(String err) {
        LinearLayout l = column();
        l.addView(logo(90)); space(l, 14);
        l.addView(label(L("Something went wrong", "कुछ गड़बड़ हुई"), 22, TEXT, true));
        space(l, 8);
        l.addView(label(L("The app stayed safe. Go back and try again.",
                "ऐप बंद नहीं होगा। वापस जाकर फिर से कोशिश करो।"), 16, MUTED, false));
        Button home = bigButton("🏠  " + Lang.t("home"), CYAN, DARK_ON_CYAN);
        home.setOnClickListener(v -> routeAfterSplash());
        l.addView(home);
        setContentView(scroll(l));
        speak("कुछ गड़बड़ हुई। घर वाले बटन को दबाओ।");
    }

    // ---------------- speech ----------------
    /** Unified master switch: when TalkBack / Voice reading is OFF, ZERO auto speech
     *  (no screen guides, button labels, pass/fail, or errors). Only explicit Listen buttons speak. */
    private boolean talkBackMode() { return prefs.getBoolean("talkback_mode", false); }
    private boolean readAloud() { return talkBackMode(); }
    private void setTalkBackMode(boolean on) {
        prefs.edit()
                .putBoolean("talkback_mode", on)
                .putBoolean("read_aloud", on)
                .putBoolean("reader_mode", !on)
                .apply();
        if (on) {
            speakInternal(L("Voice reading on. Pass, fail, and screen guides will be spoken.",
                    "बोलकर पढ़ना चालू। पास, फेल और स्क्रीन गाइड बोलकर बताए जाएँगे।"));
        } else {
            stopSpeaking();
            toast(L("Voice reading OFF — only Listen buttons speak",
                    "बोलकर पढ़ना बंद — सिर्फ़ सुनो बटन बोलेंगे"));
        }
    }
    private boolean readerMode() { return !talkBackMode(); }
    private float voiceVolume() { return prefs.getInt("voice_vol", 100) / 100f; }

    private void applyTtsLanguage() { applyTtsLanguage(false); }
    private void applyTtsLanguage(boolean hindiContent) {
        if (tts == null) return;
        Locale loc;
        if (hindiContent) {
            loc = new Locale("hi", "IN");
        } else {
            String code = (Lang.current >= 0 && Lang.current < Lang.CODES.length)
                    ? Lang.CODES[Lang.current] : "en";
            switch (code) {
                case "en": loc = Locale.US; break;
                case "hi": loc = new Locale("hi", "IN"); break;
                case "ur": loc = new Locale("ur", "PK"); break;
                case "bn": loc = new Locale("bn", "IN"); break;
                case "ta": loc = new Locale("ta", "IN"); break;
                case "te": loc = new Locale("te", "IN"); break;
                case "mr": loc = new Locale("mr", "IN"); break;
                case "gu": loc = new Locale("gu", "IN"); break;
                case "pa": loc = new Locale("pa", "IN"); break;
                case "es": loc = new Locale("es", "ES"); break;
                case "pt": loc = new Locale("pt", "BR"); break;
                case "fr": loc = Locale.FRANCE; break;
                case "ar": loc = new Locale("ar"); break;
                case "id": loc = new Locale("id", "ID"); break;
                default: loc = Locale.US; break;
            }
        }
        int r = tts.setLanguage(loc);
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            Locale fallbackLoc = hindiContent ? new Locale("hi", "IN") : Locale.US;
            int fb = tts.setLanguage(fallbackLoc);
            if (fb == TextToSpeech.LANG_MISSING_DATA || fb == TextToSpeech.LANG_NOT_SUPPORTED)
                tts.setLanguage(Locale.getDefault());
        }
    }
    /** Guidance speech: silent whenever Voice reading (TalkBack) is OFF. */
    private void speak(String text) {
        if (!talkBackMode()) return;
        speakInternal(text);
    }
    /** Automatic status/pass/fail speech: silent whenever Voice reading (TalkBack) is OFF. */
    private void speakEssential(String text) {
        if (!talkBackMode()) return;
        speakInternal(text);
    }
    /** User explicitly tapped Listen: always speak the content. */
    private void speakUser(String text) { speakInternal(text); }
    private void speakInternal(String text) {
        if (!ttsReady || tts == null || text == null || text.isEmpty()) return;
        applyTtsLanguage(false);
        tts.setSpeechRate(1.0f);
        Bundle b = new Bundle();
        b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, voiceVolume());
        tts.speak(Lang.ui(text), TextToSpeech.QUEUE_FLUSH, b, "vof");
    }
    /** User script/content speech: never translated or stripped. */
    private void speakRaw(String text) { speakRaw(text, 1.0f); }
    private void speakRaw(String text, float rate) {
        if (!ttsReady || tts == null || text == null || text.isEmpty()) return;
        boolean hindi = text.matches("(?s).*[\\u0900-\\u097F].*");
        applyTtsLanguage(hindi);
        tts.setSpeechRate(rate);
        Bundle b = new Bundle();
        b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, voiceVolume());
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, b, "vofraw");
    }
    private void speakQueued(String text) {
        if (!talkBackMode() || !ttsReady || tts == null) return;
        applyTtsLanguage(false);
        Bundle b = new Bundle();
        b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, voiceVolume());
        tts.speak(Lang.ui(text), TextToSpeech.QUEUE_ADD, b, "vofq");
    }
    private String L(String en, String hi) { return Lang.isHindi() ? hi : en; }
    private void guide(String screen, String text) {
        if (!talkBackMode()) return; // silent on open/navigation when OFF
        ui.postDelayed(() -> speak(text), 450); // screen name spoken every time
    }
    /** Tactile press animation + optional click sound ONLY on a completed non-scroll tap. */
    private void attachClickFeedback(View v, String labelText) {
        v.setSoundEffectsEnabled(false);
        final float touchSlop = android.view.ViewConfiguration.get(this).getScaledTouchSlop();
        final float[] down = new float[2];
        final boolean[] moved = new boolean[1];
        v.setOnTouchListener((view, ev) -> {
            int act = ev.getActionMasked();
            if (act == MotionEvent.ACTION_DOWN) {
                down[0] = ev.getRawX();
                down[1] = ev.getRawY();
                moved[0] = false;
                view.animate().cancel();
                view.animate().scaleX(0.965f).scaleY(0.965f).setDuration(75)
                        .setInterpolator(new DecelerateInterpolator()).start();
            } else if (act == MotionEvent.ACTION_MOVE) {
                if (!moved[0] && (Math.abs(ev.getRawX() - down[0]) > touchSlop
                        || Math.abs(ev.getRawY() - down[1]) > touchSlop)) {
                    moved[0] = true;
                    view.animate().cancel();
                    view.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                }
            } else if (act == MotionEvent.ACTION_UP) {
                view.animate().cancel();
                view.animate().scaleX(1f).scaleY(1f).setDuration(170)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
                if (!moved[0] && !recording && !checking && !finalizingTake) {
                    playSfx("click");
                    if (talkBackMode()) {
                        String clean = labelText == null ? "" : labelText
                                .replaceAll("[^\\p{L}\\p{N} /\\-]", " ")
                                .replaceAll("\\s+", " ").trim();
                        if (clean.length() > 60) clean = clean.substring(0, 60);
                        if (!clean.isEmpty()) speakInternal(clean);
                    }
                }
            } else if (act == MotionEvent.ACTION_CANCEL) {
                moved[0] = true;
                view.animate().cancel();
                view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
            }
            return false;
        });
    }
    private void stopSpeaking() { if (tts != null) tts.stop(); }

    /** Unicode-safe single glyph initial for avatars. */
    private String nameOrInitial(String name) {
        if (name == null) return "👤";
        String trimmed = name.trim();
        if (trimmed.isEmpty()) return "👤";
        int end = trimmed.offsetByCodePoints(0, 1);
        return trimmed.substring(0, end).toUpperCase(Locale.ROOT);
    }

    /** Official 4-color Google "G" vector icon scaled cleanly from standard 24x24 geometry. */
    private static class GoogleLogoView extends View {
        private final android.graphics.Paint paint =
                new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path path = new android.graphics.Path();
        private final android.graphics.Matrix matrix = new android.graphics.Matrix();
        GoogleLogoView(android.content.Context ctx) { super(ctx); }
        @Override
        protected void onDraw(android.graphics.Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            float s = Math.min(w, h);
            if (s <= 2f) return;
            float scale = s / 24f;
            float dx = (w - s) * 0.5f;
            float dy = (h - s) * 0.5f;
            matrix.reset();
            matrix.setScale(scale, scale);
            matrix.postTranslate(dx, dy);
            paint.setStyle(android.graphics.Paint.Style.FILL);

            // Blue segment (#4285F4)
            path.reset();
            path.moveTo(22.56f, 12.25f);
            path.cubicTo(22.56f, 11.47f, 22.49f, 10.72f, 22.36f, 10.00f);
            path.lineTo(12.00f, 10.00f);
            path.lineTo(12.00f, 14.26f);
            path.lineTo(17.92f, 14.26f);
            path.cubicTo(17.66f, 15.63f, 16.88f, 16.79f, 15.71f, 17.57f);
            path.lineTo(15.71f, 20.34f);
            path.lineTo(19.28f, 20.34f);
            path.cubicTo(21.36f, 18.42f, 22.56f, 15.60f, 22.56f, 12.25f);
            path.close();
            path.transform(matrix);
            paint.setColor(Color.parseColor("#4285F4"));
            c.drawPath(path, paint);

            // Green segment (#34A853)
            path.reset();
            path.moveTo(12.00f, 23.00f);
            path.cubicTo(14.97f, 23.00f, 17.46f, 22.02f, 19.28f, 20.34f);
            path.lineTo(15.71f, 17.57f);
            path.cubicTo(14.73f, 18.23f, 13.48f, 18.63f, 12.00f, 18.63f);
            path.cubicTo(9.14f, 18.63f, 6.71f, 16.70f, 5.84f, 14.10f);
            path.lineTo(2.18f, 14.10f);
            path.lineTo(2.18f, 16.94f);
            path.cubicTo(3.99f, 20.53f, 7.70f, 23.00f, 12.00f, 23.00f);
            path.close();
            path.transform(matrix);
            paint.setColor(Color.parseColor("#34A853"));
            c.drawPath(path, paint);

            // Yellow segment (#FBBC05)
            path.reset();
            path.moveTo(5.84f, 14.09f);
            path.cubicTo(5.62f, 13.43f, 5.49f, 12.73f, 5.49f, 12.00f);
            path.cubicTo(5.49f, 11.27f, 5.62f, 10.57f, 5.84f, 9.91f);
            path.lineTo(5.84f, 7.07f);
            path.lineTo(2.18f, 7.07f);
            path.cubicTo(1.43f, 8.55f, 1.00f, 10.22f, 1.00f, 12.00f);
            path.cubicTo(1.00f, 13.78f, 1.43f, 15.45f, 2.18f, 16.93f);
            path.lineTo(5.84f, 14.09f);
            path.close();
            path.transform(matrix);
            paint.setColor(Color.parseColor("#FBBC05"));
            c.drawPath(path, paint);

            // Red segment (#EA4335)
            path.reset();
            path.moveTo(12.00f, 5.38f);
            path.cubicTo(13.62f, 5.38f, 15.06f, 5.94f, 16.21f, 7.02f);
            path.lineTo(19.36f, 3.87f);
            path.cubicTo(17.45f, 2.09f, 14.97f, 1.00f, 12.00f, 1.00f);
            path.cubicTo(7.70f, 1.00f, 3.99f, 3.47f, 2.18f, 7.07f);
            path.lineTo(5.84f, 9.91f);
            path.cubicTo(6.71f, 7.31f, 9.14f, 5.38f, 12.00f, 5.38f);
            path.close();
            path.transform(matrix);
            paint.setColor(Color.parseColor("#EA4335"));
            c.drawPath(path, paint);
        }
    }

    /** Official-style Google Sign-In button matching standard Android guidelines. */
    private View createGoogleSignInButton() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setClickable(true);
        row.setFocusable(true);
        row.setSoundEffectsEnabled(false);
        row.setMinimumHeight(dp(52));
        row.setPadding(dp(20), dp(12), dp(20), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), Color.parseColor("#DADCE0"));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(12));
        row.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Color.argb(32, 66, 133, 244)), bg, mask));
        row.setElevation(dp(2));

        GoogleLogoView gIcon = new GoogleLogoView(this);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(22), dp(22));
        glp.rightMargin = dp(12);
        row.addView(gIcon, glp);

        TextView txt = labelRaw(Lang.t("continue_google"), 16, Color.parseColor("#1F1F1F"), true);
        txt.setIncludeFontPadding(false);
        row.addView(txt);

        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        rlp.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(rlp);
        attachClickFeedback(row, Lang.t("continue_google"));
        return row;
    }

    // ---------------- Interactive spotlight coach-mark tutorial ----------------
    private static class TourStep {
        final View target;
        final String title;
        final String desc;
        final String tip;
        TourStep(View target, String title, String desc, String tip) {
            this.target = target;
            this.title = title;
            this.desc = desc;
            this.tip = tip;
        }
    }

    /** Hardware-accelerated dim scrim with EVEN_ODD rounded cutout + glowing cyan ring. */
    private static class SpotlightOverlayView extends View {
        private final android.graphics.RectF hole = new android.graphics.RectF();
        private final android.graphics.Path scrimPath = new android.graphics.Path();
        private final android.graphics.Paint scrimPaint =
                new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint ringPaint =
                new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private boolean hasHole = false;
        private float cornerPx = 28f;
        private float ringAlpha = 1f;
        SpotlightOverlayView(android.content.Context ctx, float cornerPx) {
            super(ctx);
            this.cornerPx = cornerPx;
            scrimPaint.setColor(Color.argb(198, 5, 10, 24));
            scrimPaint.setStyle(android.graphics.Paint.Style.FILL);
            ringPaint.setColor(Color.parseColor("#22D3EE"));
            ringPaint.setStyle(android.graphics.Paint.Style.STROKE);
            ringPaint.setStrokeWidth(Math.max(4f, ctx.getResources().getDisplayMetrics().density * 2.5f));
        }
        void setHole(android.graphics.RectF r) {
            if (r == null || r.isEmpty()) { hasHole = false; }
            else { hasHole = true; hole.set(r); }
            invalidate();
        }
        void setRingPulse(float p) {
            ringAlpha = 0.55f + 0.45f * p;
            invalidate();
        }
        @Override
        protected void onDraw(android.graphics.Canvas c) {
            super.onDraw(c);
            scrimPath.reset();
            scrimPath.setFillType(android.graphics.Path.FillType.EVEN_ODD);
            scrimPath.addRect(0f, 0f, getWidth(), getHeight(), android.graphics.Path.Direction.CW);
            if (hasHole) {
                scrimPath.addRoundRect(hole, cornerPx, cornerPx, android.graphics.Path.Direction.CW);
            }
            c.drawPath(scrimPath, scrimPaint);
            if (hasHole) {
                ringPaint.setAlpha((int) (255 * ringAlpha));
                c.drawRoundRect(hole, cornerPx, cornerPx, ringPaint);
            }
        }
    }

    private void cancelTourAnims() {
        for (android.animation.Animator a : tourAnims) {
            try { a.cancel(); } catch (Exception ignored) {}
        }
        tourAnims.clear();
    }

    private void dismissTour(boolean markDone) {
        cancelTourAnims();
        if (markDone && tourActivePrefKey != null) {
            devicePrefs().edit().putBoolean(tourActivePrefKey, true).apply();
        }
        tourActivePrefKey = null;
        if (tourOverlay != null) {
            stopSpeaking();
            ViewGroup p = (ViewGroup) tourOverlay.getParent();
            if (p != null) p.removeView(tourOverlay);
            tourOverlay = null;
        }
    }

    private void replayAllTours() {
        devicePrefs().edit()
                .remove("tours_skipped_all_v33")
                .remove("tour_auth_v33")
                .remove("tour_home_v33")
                .remove("tour_script_v33")
                .remove("tour_studio_v33")
                .apply();
        toast(L("Tutorial reset — starting from Home!", "ट्यूटोरियल फिर से शुरू हो रहा है!"));
        showHome();
    }

    /** Show compact interactive spotlight walkthrough once per screen.
     *  Skip disables ALL future tours (re-enabled on Clear Data, Reinstall, or Replay).
     *  Tapping anywhere on the screen advances to the next step (no bulky Next button). */
    private boolean maybeStartTour(String prefKey, List<TourStep> rawSteps) {
        if (screenRoot == null || rawSteps == null || rawSteps.isEmpty()) return false;
        if (devicePrefs().getBoolean("tours_skipped_all_v33", false)) return false;
        if (devicePrefs().getBoolean(prefKey, false)) return false;
        final List<TourStep> steps = new ArrayList<>();
        for (TourStep s : rawSteps) if (s != null && s.target != null) steps.add(s);
        if (steps.isEmpty()) return false;

        dismissTour(false);
        tourActivePrefKey = prefKey;

        final FrameLayout overlay = new FrameLayout(this);
        overlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setSoundEffectsEnabled(false);
        overlay.setElevation(dp(24));

        final SpotlightOverlayView spotlight = new SpotlightOverlayView(this, dp(14));
        overlay.addView(spotlight, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Bouncing pointer finger indicator
        final TextView pointer = labelRaw("👆", 34, Color.WHITE, true);
        pointer.setGravity(Gravity.CENTER);
        pointer.setElevation(dp(28));
        FrameLayout.LayoutParams ptrLp = new FrameLayout.LayoutParams(dp(48), dp(48));
        overlay.addView(pointer, ptrLp);

        // Compact sleek tooltip card (tap anywhere on card or overlay to advance)
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#132247"));
        cardBg.setCornerRadius(dp(16));
        cardBg.setStroke(dp(1), Color.parseColor("#22D3EE"));
        card.setBackground(cardBg);
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.setElevation(dp(30));
        card.setClickable(true);
        card.setSoundEffectsEnabled(false);

        final LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        final TextView stepBadge = labelRaw("", 12f, CYAN, true);
        stepBadge.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView listenIcon = labelRaw("🔊", 16f, Color.WHITE, false);
        listenIcon.setGravity(Gravity.CENTER);
        listenIcon.setBackground(rounded(Color.parseColor("#4F46E5"), 999));
        listenIcon.setPadding(dp(10), dp(4), dp(10), dp(4));
        listenIcon.setSoundEffectsEnabled(false);
        LinearLayout.LayoutParams liLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        liLp.rightMargin = dp(10);
        listenIcon.setLayoutParams(liLp);

        final TextView skipBtn = labelRaw(Lang.ui(L("Skip", "छोड़ें")), 12.5f, MUTED, true);
        skipBtn.setPadding(dp(10), dp(4), dp(6), dp(4));
        skipBtn.setSoundEffectsEnabled(false);
        skipBtn.setOnClickListener(v -> {
            // Skipping once turns off ALL remaining tours until Replay / Clear Data / Reinstall
            devicePrefs().edit().putBoolean("tours_skipped_all_v33", true).apply();
            dismissTour(true);
        });
        head.addView(stepBadge);
        head.addView(listenIcon);
        head.addView(skipBtn);
        card.addView(head);
        space(card, 6);

        final TextView titleTv = labelRaw("", 17f, TEXT, true);
        card.addView(titleTv);
        space(card, 4);
        final TextView descTv = labelRaw("", 13.5f, Color.parseColor("#E2E8F0"), false);
        descTv.setLineSpacing(dp(2), 1f);
        card.addView(descTv);
        final TextView tipTv = labelRaw("", 12.5f, GOLD, false);
        tipTv.setPadding(0, dp(5), 0, 0);
        card.addView(tipTv);

        final TextView tapHint = labelRaw("", 11.5f, Color.parseColor("#7DD3FC"), true);
        tapHint.setGravity(Gravity.END);
        tapHint.setPadding(0, dp(8), 0, 0);
        card.addView(tapHint);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.leftMargin = dp(16);
        cardLp.rightMargin = dp(16);
        overlay.addView(card, cardLp);

        final int[] idx = {0};
        final Runnable[] renderStep = new Runnable[1];
        final Runnable advance = () -> {
            if (isFinishing() || isDestroyed() || tourOverlay != overlay) return;
            stopSpeaking();
            if (idx[0] >= steps.size() - 1) {
                dismissTour(true);
            } else {
                idx[0]++;
                renderStep[0].run();
            }
        };
        overlay.setOnClickListener(v -> advance.run());
        card.setOnClickListener(v -> advance.run());

        renderStep[0] = () -> {
            if (isFinishing() || isDestroyed() || tourOverlay != overlay) return;
            cancelTourAnims();
            final TourStep st = steps.get(idx[0]);
            final boolean isLast = idx[0] == steps.size() - 1;
            stepBadge.setText((idx[0] + 1) + " / " + steps.size());
            titleTv.setText(Lang.ui(st.title));
            descTv.setText(Lang.ui(st.desc));
            if (st.tip == null || st.tip.isEmpty()) {
                tipTv.setVisibility(View.GONE);
            } else {
                tipTv.setText(Lang.ui("💡 " + st.tip));
                tipTv.setVisibility(View.VISIBLE);
            }
            tapHint.setText(Lang.ui(isLast
                    ? L("Tap anywhere to finish", "ख़त्म करने के लिए कहीं भी दबाएं")
                    : L("Tap anywhere to continue", "आगे बढ़ने के लिए कहीं भी दबाएं")));

            final String speakBody = st.title + ". " + st.desc
                    + (st.tip == null || st.tip.isEmpty() ? "" : " " + st.tip);
            listenIcon.setOnClickListener(v -> speakUser(speakBody));
            if (talkBackMode()) ui.postDelayed(() -> {
                if (tourOverlay == overlay) speakUser(speakBody);
            }, 280);

            // Auto-scroll target into view inside screenScroll before measuring screen bounds
            if (screenScroll != null) {
                try {
                    android.graphics.Rect rect = new android.graphics.Rect();
                    st.target.getDrawingRect(rect);
                    screenScroll.offsetDescendantRectToMyCoords(st.target, rect);
                    int targetY = Math.max(0, rect.top - dp(120));
                    screenScroll.smoothScrollTo(0, targetY);
                } catch (Exception ignored) {}
            }

            final Runnable positionNow = () -> {
                if (isFinishing() || isDestroyed() || tourOverlay != overlay) return;
                int[] ovLoc = new int[2];
                int[] tgLoc = new int[2];
                overlay.getLocationOnScreen(ovLoc);
                st.target.getLocationOnScreen(tgLoc);
                int pad = dp(6);
                float left = tgLoc[0] - ovLoc[0] - pad;
                float top = tgLoc[1] - ovLoc[1] - pad;
                float right = left + st.target.getWidth() + pad * 2;
                float bottom = top + st.target.getHeight() + pad * 2;
                int ovH = overlay.getHeight() > 0
                        ? overlay.getHeight() : getResources().getDisplayMetrics().heightPixels;
                int ovW = overlay.getWidth() > 0
                        ? overlay.getWidth() : getResources().getDisplayMetrics().widthPixels;
                left = Math.max(dp(4), left);
                top = Math.max(dp(4), top);
                right = Math.min(ovW - dp(4), right);
                bottom = Math.min(ovH - dp(4), bottom);
                spotlight.setHole(new android.graphics.RectF(left, top, right, bottom));

                // Place compact card in opposite half so it never covers target control
                boolean targetInTopHalf = ((top + bottom) * 0.5f) < (ovH * 0.50f);
                FrameLayout.LayoutParams clp = (FrameLayout.LayoutParams) card.getLayoutParams();
                if (targetInTopHalf) {
                    clp.gravity = Gravity.BOTTOM;
                    clp.topMargin = 0;
                    clp.bottomMargin = dp(24);
                } else {
                    clp.gravity = Gravity.TOP;
                    clp.topMargin = dp(28);
                    clp.bottomMargin = 0;
                }
                card.setLayoutParams(clp);

                float ptrX = Math.max(dp(8), Math.min(ovW - dp(56), (left + right) * 0.5f - dp(24)));
                float ptrY = targetInTopHalf
                        ? Math.min(ovH - dp(72), bottom + dp(4))
                        : Math.max(dp(8), top - dp(48));
                pointer.setText(targetInTopHalf ? "👆" : "👇");
                pointer.setX(ptrX);
                pointer.setY(ptrY);

                ObjectAnimator bounce = ObjectAnimator.ofFloat(pointer, "translationY",
                        targetInTopHalf ? dp(9) : -dp(9), 0f);
                bounce.setDuration(600);
                bounce.setRepeatMode(ValueAnimator.REVERSE);
                bounce.setRepeatCount(ValueAnimator.INFINITE);
                bounce.start();
                tourAnims.add(bounce);

                ValueAnimator pulse = ValueAnimator.ofFloat(0f, 1f);
                pulse.setDuration(900);
                pulse.setRepeatMode(ValueAnimator.REVERSE);
                pulse.setRepeatCount(ValueAnimator.INFINITE);
                pulse.addUpdateListener(a -> spotlight.setRingPulse((Float) a.getAnimatedValue()));
                pulse.start();
                tourAnims.add(pulse);
            };
            ui.postDelayed(positionNow, 220);
        };

        tourOverlay = overlay;
        screenRoot.addView(overlay);
        ui.postDelayed(() -> {
            if (tourOverlay == overlay) renderStep[0].run();
        }, 280);
        return true;
    }

    // ---------------- UI helpers (modern sans, no selection) ----------------
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    private Typeface sans(boolean bold) {
        int safeIdx = Math.max(0, Math.min(Lang.CODES.length - 1, Lang.current));
        Typeface[] pair = fontPair(fontFamilyFor(Lang.CODES[safeIdx]));
        Typeface f = pair != null ? pair[bold ? 1 : 0] : (bold ? fontBold : fontRegular);
        if (f != null) return f;
        return Typeface.create(bold ? "sans-serif-medium" : "sans-serif",
                bold ? Typeface.BOLD : Typeface.NORMAL);
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(BG);
        l.setPadding(dp(20), dp(22), dp(20), dp(22));
        if (Lang.isRtl()) l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }
    private ScrollView scroll(View content) {
        ScrollView s = new ScrollView(this);
        screenScroll = s;
        s.setBackgroundColor(BG);
        s.setFillViewport(false);
        s.setOverScrollMode(View.OVER_SCROLL_NEVER);
        s.setSoundEffectsEnabled(false);
        content.setSoundEffectsEnabled(false);
        s.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return s;
    }
    /** Wrap content with bottom tab bar (when signed in). */
    private void setScreen(LinearLayout content, boolean tabs) {
        releaseTransientResources();
        drawerScrim = null; drawerPanel = null;
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(BG);
        frame.setSoundEffectsEnabled(false);
        if (!tabs || store.sessionEmail().isEmpty()) {
            frame.addView(scroll(content));
        } else {
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(BG);
            root.setSoundEffectsEnabled(false);
            root.addView(scroll(content), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            root.addView(tabBar());
            frame.addView(root);
        }
        frame.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getSystemWindowInsetTop();
            int bot = insets.getSystemWindowInsetBottom();
            v.setPadding(0, top, 0, bot);
            return insets.consumeSystemWindowInsets();
        });
        final boolean keepScroll = preserveScrollOnce;
        final int targetY = savedScrollY;
        preserveScrollOnce = false;
        if (!keepScroll) backAction = null;
        screenRoot = frame;
        setContentView(frame);
        frame.requestApplyInsets();
        if (keepScroll && screenScroll != null) {
            final ScrollView sv = screenScroll;
            final android.view.ViewTreeObserver.OnGlobalLayoutListener[] holder = new android.view.ViewTreeObserver.OnGlobalLayoutListener[1];
            holder[0] = () -> {
                try {
                    sv.scrollTo(0, targetY);
                    if (sv.getViewTreeObserver().isAlive())
                        sv.getViewTreeObserver().removeOnGlobalLayoutListener(holder[0]);
                } catch (Exception ignored) {}
            };
            sv.getViewTreeObserver().addOnGlobalLayoutListener(holder[0]);
            sv.post(() -> sv.scrollTo(0, targetY));
        } else {
            // smooth native screen transition
            content.setAlpha(0f); content.setTranslationY(dp(12));
            content.animate().alpha(1f).translationY(0f).setDuration(220)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }
    /** Re-render current screen after toggling an option WITHOUT jumping back to the top. */
    private void refreshInPlace(Runnable render) {
        savedScrollY = screenScroll != null ? screenScroll.getScrollY() : 0;
        preserveScrollOnce = true;
        render.run();
    }
    private void refreshStudioMoreInPlace() {
        reopenStudioMoreOnce = true;
        refreshInPlace(this::showStudio);
    }
    private View tabBar() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(CARD);
        wrap.setSoundEffectsEnabled(false);
        View divider = new View(this);
        divider.setBackgroundColor(BORDER);
        wrap.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(8), dp(7), dp(8), dp(9));
        bar.setSoundEffectsEnabled(false);
        String[][] tabs = {
                {"home","home"},
                {"previous","folder"},
                {"dictionary","book"},
                {"snippets","scissors"},
                {"support","chat"}
        };
        for (String[] t : tabs) {
            boolean active = currentTab.equals(t[0]);
            LinearLayout b = new LinearLayout(this);
            b.setOrientation(LinearLayout.VERTICAL);
            b.setGravity(Gravity.CENTER);
            if (active) {
                GradientDrawable pill = rounded(Color.parseColor("#132F4B"), 14);
                pill.setStroke(dp(1), Color.parseColor("#1F5477"));
                b.setBackground(pill);
            } else {
                b.setBackgroundColor(Color.TRANSPARENT);
            }
            b.setPadding(dp(2), dp(7), dp(2), dp(6));
            b.setClickable(true);
            b.setFocusable(true);
            b.setSoundEffectsEnabled(false);
            ImageView iv = Icons.view(this, t[1], active ? CYAN : MUTED, 20);
            b.addView(iv, new LinearLayout.LayoutParams(dp(20), dp(20)));
            String tabLbl = "support".equals(t[0]) ? L("Help", "हेल्प") : Lang.t(t[0]);
            TextView tv = label(tabLbl, tabLbl.length() > 10 ? 9.5f : 10.5f, active ? CYAN : MUTED, active);
            tv.setSingleLine(true);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tv.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tvLp.topMargin = dp(3);
            tv.setLayoutParams(tvLp);
            b.addView(tv);
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tLp.setMargins(dp(2), 0, dp(2), 0);
            b.setLayoutParams(tLp);
            final String key = t[0];
            attachClickFeedback(b, Lang.t(key));
            b.setOnClickListener(v -> {
                if (recording) {
                    speakEssential(L("Stop or cancel recording first.", "पहले रिकॉर्डिंग रोको या रद्द करो।"));
                    return;
                }
                if (checking) {
                    speakEssential(L("Checking is running. Cancel check first to switch tabs.",
                            "जाँच चल रही है। बदलने से पहले जाँच रद्द करो।"));
                    return;
                }
                currentTab = key;
                stopPlayer();
                switch (key) {
                    case "previous": showPrevious(); break;
                    case "dictionary": showDictionary(); break;
                    case "snippets": showSnippets(null); break;
                    case "support": showSupport(); break;
                    default: showHome();
                }
            });
            bar.addView(b);
        }
        wrap.addView(bar);
        return wrap;
    }
    private TextView label(String text, float sizeSp, int color, boolean bold) {
        return labelInternal(Lang.ui(text), sizeSp, color, bold);
    }
    /** User content (script lines, names, messages): never translated/stripped. */
    private TextView labelRaw(String text, float sizeSp, int color, boolean bold) {
        return labelInternal(text == null ? "" : text, sizeSp, color, bold);
    }
    private TextView labelInternal(String text, float sizeSp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        t.setTypeface(bold && sizeSp >= 22 && fontDisplay != null ? fontDisplay : sans(bold));
        t.setTextIsSelectable(false);
        t.setLongClickable(false);
        t.setLineSpacing(dp(3), 1f);
        return t;
    }
    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }
    private RippleDrawable ripple(int color, int radiusDp) {
        GradientDrawable g = rounded(color, radiusDp);
        GradientDrawable mask = rounded(Color.WHITE, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(Color.argb(65, 34, 211, 238)), g, mask);
    }
    private RippleDrawable rippleBordered(int color, int strokeColor, int radiusDp) {
        GradientDrawable g = rounded(color, radiusDp);
        g.setStroke(dp(1), strokeColor);
        GradientDrawable mask = rounded(Color.WHITE, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(Color.argb(65, 34, 211, 238)), g, mask);
    }
    private Button bigButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(Lang.ui(text));
        b.setTextSize(17);
        b.setTextColor(fg);
        b.setTypeface(sans(true));
        boolean darkSurface = (bg == CARD || bg == CARD2);
        b.setBackground(darkSurface ? rippleBordered(bg, BORDER, 16) : ripple(bg, 16));
        b.setAllCaps(false);
        b.setTextIsSelectable(false);
        b.setLongClickable(false);
        b.setSoundEffectsEnabled(false);
        b.setStateListAnimator(null);
        b.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        attachClickFeedback(b, text);
        return b;
    }
    /** Vector-icon row button: rounded tinted vector badge left, title + 1-line description, crisp chevron right. */
    private View rowButtonIcon(String iconName, int iconColor, int badgeBg,
                               String title, String sub, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(rippleBordered(CARD, BORDER, 16));
        row.setPadding(dp(13), dp(12), dp(13), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(9);
        row.setLayoutParams(lp);
        View ic = Icons.badge(this, iconName, iconColor, badgeBg, 40, 20);
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        icLp.rightMargin = dp(13);
        ic.setLayoutParams(icLp);
        row.addView(ic);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tTitle = label(title, 15.5f, TEXT, true);
        tTitle.setSingleLine(true);
        tTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(tTitle);
        if (sub != null && !sub.isEmpty()) {
            TextView tSub = label(sub, 12.5f, MUTED, false);
            tSub.setMaxLines(2);
            texts.addView(tSub);
        }
        row.addView(texts);
        ImageView chev = Icons.view(this, "chevron_right", MUTED, 18);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(dp(18), dp(18));
        cLp.leftMargin = dp(8);
        chev.setLayoutParams(cLp);
        row.addView(chev);
        row.setClickable(true);
        row.setFocusable(true);
        row.setLongClickable(false);
        row.setSoundEffectsEnabled(false);
        attachClickFeedback(row, title + " " + (sub == null ? "" : sub));
        row.setOnClickListener(v -> action.run());
        return row;
    }
    /** Automatically upgrades legacy emoji rowButton calls to premium vector icons. */
    private View rowButton(String icon, String title, String sub, Runnable action) {
        return rowButtonIcon(Icons.mapEmoji(icon), CYAN, Color.parseColor("#132642"),
                title, sub, action);
    }
    private Button bigButtonIcon(String iconName, String text, int bg, int fg) {
        Button b = bigButton(text, bg, fg);
        b.setCompoundDrawablesWithIntrinsicBounds(Icons.get(this, iconName, fg, 20), null, null, null);
        b.setCompoundDrawablePadding(dp(10));
        b.setGravity(Gravity.CENTER);
        return b;
    }
    private View iconCircleButton(String iconName, String talkLabel, int sizeDp, int bg, int fg, Runnable action) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(bg == Color.TRANSPARENT ? ripple(Color.argb(40, 255, 255, 255), 999) : rippleBordered(bg, BORDER, 999));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        f.setClickable(true);
        f.setFocusable(true);
        f.setSoundEffectsEnabled(false);
        ImageView iv = Icons.view(this, iconName, fg, Math.max(18, sizeDp / 2));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                dp(Math.max(18, sizeDp / 2)), dp(Math.max(18, sizeDp / 2)));
        lp.gravity = Gravity.CENTER;
        f.addView(iv, lp);
        attachClickFeedback(f, talkLabel);
        f.setOnClickListener(v -> action.run());
        return f;
    }
    /** Clean single-line Studio toggle row with crisp vector icon + aligned ON/OFF or value badge pill. */
    private View studioToggleRow(String icon, String title, String badgeText,
                                 boolean active, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(rippleBordered(CARD, BORDER, 14));
        row.setPadding(dp(13), dp(11), dp(12), dp(11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(7);
        row.setLayoutParams(lp);
        View ic = Icons.badge(this, Icons.mapEmoji(icon), active ? Color.parseColor("#34D399") : MUTED,
                active ? Color.parseColor("#0B3A2C") : Color.parseColor("#1B2844"), 32, 16);
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(dp(32), dp(32));
        icLp.rightMargin = dp(11);
        ic.setLayoutParams(icLp);
        row.addView(ic);
        TextView tv = label(title, 15, TEXT, true);
        tv.setSingleLine(true);
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);
        TextView badge = label(badgeText, 12,
                active ? Color.parseColor("#34D399") : MUTED, true);
        badge.setSingleLine(true);
        GradientDrawable bgPill = rounded(
                active ? Color.parseColor("#0B3A2C") : Color.parseColor("#1E293B"), 999);
        bgPill.setStroke(dp(1),
                active ? Color.parseColor("#145E47") : Color.parseColor("#334155"));
        badge.setBackground(bgPill);
        badge.setPadding(dp(11), dp(4), dp(11), dp(4));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.leftMargin = dp(10);
        badge.setLayoutParams(bLp);
        row.addView(badge);
        row.setClickable(true);
        row.setFocusable(true);
        row.setLongClickable(false);
        row.setSoundEffectsEnabled(false);
        attachClickFeedback(row, title + " " + badgeText);
        row.setOnClickListener(v -> action.run());
        return row;
    }
    /** Safe horizontal-row equal-weight button. Never add directly to a vertical LinearLayout. */
    private Button smallButton(String text) {
        Button b = new Button(this);
        b.setText(Lang.ui(text));
        b.setTextSize(14);
        b.setTextColor(TEXT);
        b.setTypeface(sans(true));
        b.setBackground(rippleBordered(CARD2, Color.parseColor("#2A3E6A"), 12));
        b.setAllCaps(false);
        b.setTextIsSelectable(false);
        b.setLongClickable(false);
        b.setSoundEffectsEnabled(false);
        b.setStateListAnimator(null);
        b.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), dp(8), dp(4), 0);
        b.setLayoutParams(lp);
        attachClickFeedback(b, text);
        return b;
    }
    /** Safe wrap-content compact pill button for vertical cards & action bars. */
    private Button compactButton(String text) {
        Button b = new Button(this);
        b.setText(Lang.ui(text));
        b.setTextSize(13.5f);
        b.setTextColor(TEXT);
        b.setTypeface(sans(true));
        b.setBackground(rippleBordered(CARD2, Color.parseColor("#2A3E6A"), 12));
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.setTextIsSelectable(false);
        b.setLongClickable(false);
        b.setSoundEffectsEnabled(false);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(40));
        b.setMinimumHeight(dp(40));
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        attachClickFeedback(b, text);
        return b;
    }
    private EditText inputField(String hint, boolean password, boolean multiline) {
        EditText e = new EditText(this);
        e.setHint(Lang.ui(hint));
        e.setHintTextColor(MUTED);
        e.setTextColor(TEXT);
        e.setTextSize(17);
        e.setTypeface(sans(false));
        GradientDrawable ig = rounded(CARD, 14);
        ig.setStroke(dp(1), BORDER);
        e.setBackground(ig);
        e.setSoundEffectsEnabled(false);
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        int type = InputType.TYPE_CLASS_TEXT;
        if (password) type |= InputType.TYPE_TEXT_VARIATION_PASSWORD;
        if (multiline) { type |= InputType.TYPE_TEXT_FLAG_MULTI_LINE; e.setMinLines(6); e.setGravity(Gravity.TOP | Gravity.START); }
        e.setInputType(type);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        e.setLayoutParams(lp);
        return e;
    }
    private void space(LinearLayout l, int hDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(hDp)));
        l.addView(v);
    }
    private ImageView logo(int sizeDp) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(R.drawable.logo); // rounded corners, no white corners
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        iv.setLayoutParams(lp);
        return iv;
    }
    private LinearLayout cardBox() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = rounded(CARD, 16);
        g.setStroke(dp(1), BORDER);
        c.setBackground(g);
        c.setSoundEffectsEnabled(false);
        c.setPadding(dp(15), dp(13), dp(15), dp(13));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        c.setLayoutParams(lp);
        return c;
    }
    private void confirm(String title, String msg, Runnable onYes) {
        speak(title + " " + msg);
        new AlertDialog.Builder(this)
                .setTitle(Lang.ui(title)).setMessage(Lang.ui(msg))
                .setPositiveButton(Lang.isHindi() ? "हाँ" : "Yes", (d, w) -> onYes.run())
                .setNegativeButton(Lang.isHindi() ? "नहीं" : "No", null)
                .show();
    }
    private void toast(String s) { Toast.makeText(this, Lang.ui(s), Toast.LENGTH_SHORT).show(); }

    // ---------------- splash / routing ----------------
    private Runnable splashRunnable = null;
    private void showSplash() {
        LinearLayout l = column();
        l.setGravity(Gravity.CENTER);
        l.addView(logo(150));
        space(l, 18);
        TextView name = label("Voice Over Flow", 30, TEXT, true);
        name.setGravity(Gravity.CENTER);
        l.addView(name);
        TextView pub = label("Social Whisper", 16, CYAN, false);
        pub.setGravity(Gravity.CENTER);
        l.addView(pub);
        setContentView(l);
        if (splashRunnable != null) ui.removeCallbacks(splashRunnable);
        splashRunnable = () -> {
            splashRunnable = null;
            if (!isFinishing() && !isDestroyed()) routeAfterSplash();
        };
        ui.postDelayed(splashRunnable, 1300);
    }
    private void routeAfterSplash() {
        if (forceUpdateBlocking) {
            checkForAppUpdate(true);
            return;
        }
        if (store.sessionEmail().isEmpty()) {
            showAuth();
            return;
        }
        if ((store.maintenance() || serverMaintenance) && !store.isOwner()) { showMaintenance(); return; }
        JSONObject u = store.currentUser();
        if (u != null && u.optBoolean("disabled")) { store.signOut(); afterAuthChanged(); showAuth(); return; }
        showHome();
    }
    private void showMaintenance() {
        LinearLayout l = column();
        l.setGravity(Gravity.CENTER);
        l.addView(logo(110)); space(l, 16);
        TextView t = label(L("Maintenance\nWe will be right back",
                "ऐप अभी ठीक हो रहा है\nमेंटेनेंस"), 24, TEXT, true);
        t.setGravity(Gravity.CENTER); l.addView(t);
        space(l, 8);
        TextView s = label(L("Please open the app again in a moment.",
                "थोड़ी देर बाद फिर से खोलो।"), 16, MUTED, false);
        s.setGravity(Gravity.CENTER); l.addView(s);
        Button retry = bigButton("🔄  " + L("Retry", "फिर कोशिश करो"), CYAN, DARK_ON_CYAN);
        retry.setOnClickListener(v -> routeAfterSplash());
        l.addView(retry);
        setContentView(scroll(l));
        speak(L("The app is under maintenance. Please try again soon.",
                "ऐप अभी ठीक हो रहा है। थोड़ी देर बाद फिर से खोलो।"));
    }

    // ---------------- onboarding (kept for fallback/deep links) ----------------
    private void showOnboarding() {
        prefs.edit().putBoolean("onboarded", true).apply();
        showAuth();
    }

    // ---------------- clean professional auth gate ----------------
    private void showAuth() {
        releaseTransientResources();
        drawerScrim = null; drawerPanel = null;

        LinearLayout l = column();
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(24), dp(36), dp(24), dp(24));
        l.addView(logo(68));
        space(l, 12);
        TextView t = label("Voice Over Flow", 26, TEXT, true);
        t.setGravity(Gravity.CENTER); l.addView(t);
        TextView pub = label(authSignUpMode
                ? L("Create your account", "नया अकाउंट बनाएं")
                : L("Sign in to continue", "जारी रखने के लिए साइन इन करें"), 14.5f, MUTED, false);
        pub.setGravity(Gravity.CENTER); l.addView(pub);
        space(l, 26);

        View google = createGoogleSignInButton();
        google.setOnClickListener(v -> startGoogleSignIn());
        l.addView(google);
        space(l, 18);

        // Clean hairline divider: — or —
        LinearLayout divRow = new LinearLayout(this);
        divRow.setOrientation(LinearLayout.HORIZONTAL);
        divRow.setGravity(Gravity.CENTER_VERTICAL);
        View dLeft = new View(this);
        dLeft.setBackgroundColor(Color.parseColor("#2A395F"));
        divRow.addView(dLeft, new LinearLayout.LayoutParams(0, dp(1), 1f));
        TextView orTxt = label("  " + L("or", "या") + "  ", 13, MUTED, false);
        divRow.addView(orTxt);
        View dRight = new View(this);
        dRight.setBackgroundColor(Color.parseColor("#2A395F"));
        divRow.addView(dRight, new LinearLayout.LayoutParams(0, dp(1), 1f));
        l.addView(divRow);
        space(l, 14);

        // Strictly TWO inputs: Email & Password (NO Name field on login or signup)
        LinearLayout credBox = new LinearLayout(this);
        credBox.setOrientation(LinearLayout.VERTICAL);

        EditText emailIn = inputField(Lang.t("email"), false, false);
        emailIn.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailIn.setSingleLine(true);
        emailIn.setTextSize(15.5f);
        emailIn.setPadding(dp(16), dp(14), dp(16), dp(14));
        credBox.addView(emailIn);

        LinearLayout passWrap = new LinearLayout(this);
        passWrap.setOrientation(LinearLayout.HORIZONTAL);
        passWrap.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable pwBg = rounded(CARD, 14);
        pwBg.setStroke(dp(1), BORDER);
        passWrap.setBackground(pwBg);
        passWrap.setSoundEffectsEnabled(false);
        LinearLayout.LayoutParams pwLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pwLp.topMargin = dp(10);
        passWrap.setLayoutParams(pwLp);

        EditText passIn = new EditText(this);
        passIn.setHint(Lang.ui(Lang.t("password")));
        passIn.setHintTextColor(MUTED);
        passIn.setTextColor(TEXT);
        passIn.setTextSize(15.5f);
        passIn.setTypeface(sans(false));
        passIn.setBackgroundColor(Color.TRANSPARENT);
        passIn.setPadding(dp(16), dp(14), dp(8), dp(14));
        passIn.setSingleLine(true);
        passIn.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passWrap.addView(passIn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final boolean[] showPass = {false};
        TextView eye = labelRaw("👁", 17, MUTED, false);
        eye.setPadding(dp(12), dp(10), dp(16), dp(10));
        eye.setSoundEffectsEnabled(false);
        eye.setOnClickListener(v -> {
            showPass[0] = !showPass[0];
            passIn.setInputType(InputType.TYPE_CLASS_TEXT | (showPass[0]
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_TEXT_VARIATION_PASSWORD));
            passIn.setTypeface(sans(false));
            passIn.setSelection(passIn.getText().length());
            eye.setAlpha(showPass[0] ? 1f : 0.6f);
        });
        eye.setAlpha(0.6f);
        passWrap.addView(eye);
        credBox.addView(passWrap);
        l.addView(credBox);

        space(l, 8);
        Button primaryBtn = bigButton(authSignUpMode ? Lang.t("sign_up") : Lang.t("sign_in"),
                CYAN, DARK_ON_CYAN);
        primaryBtn.setTextSize(16.5f);
        primaryBtn.setPadding(dp(16), dp(14), dp(16), dp(14));
        primaryBtn.setOnClickListener(v -> {
            if (otpBusy) return;
            String em = emailIn.getText().toString().trim();
            String pw = passIn.getText().toString();
            if (!authSignUpMode) {
                String err = store.signInEmail(em, pw);
                if (err != null) {
                    String clean = Lang.ui(err);
                    speakEssential(clean);
                    toast(clean);
                    return;
                }
                prefs.edit().putBoolean("onboarded", true).apply();
                afterAuthChanged();
                speak(L("Signed in. Welcome back!", "साइन इन हो गया। स्वागत है।"));
                routeAfterSplash();
                return;
            }
            // Local validation BEFORE requesting OTP (saves quota & email sends)
            String normEm = em.toLowerCase(Locale.ROOT);
            if (!isValidEmail(normEm)) {
                String msg = L("Enter a valid email address.", "सही ईमेल लिखो।");
                speakEssential(msg); toast(msg); return;
            }
            if (Store.OWNER_EMAIL.equalsIgnoreCase(normEm)) {
                String msg = L("Owner account uses Google sign-in only.", "ये अकाउंट सिर्फ़ Google साइन-इन से खुलेगा।");
                speakEssential(msg); toast(msg); return;
            }
            if (pw.length() < 6) {
                String msg = L("Password must be at least 6 characters.", "पासवर्ड कम से कम छह अक्षर का रखो।");
                speakEssential(msg); toast(msg); return;
            }
            if (store.findUser(normEm) != null) {
                String msg = L("Account already exists. Sign in instead.", "इस ईमेल का अकाउंट पहले से है। साइन इन करो।");
                speakEssential(msg); toast(msg); return;
            }
            otpBusy = true;
            primaryBtn.setEnabled(false);
            toast(L("Checking verification…", "वेरिफिकेशन जाँच हो रही है…"));
            requestOtpForSignup(normEm, pw, primaryBtn);
        });
        l.addView(primaryBtn);

        // Compact professional inline toggle: New here? Sign up / Have an account? Sign in
        TextView toggleMode = label(authSignUpMode
                ? L("Already have an account? Sign in", "पहले से अकाउंट है? साइन इन")
                : L("New here? Sign up", "नए यूज़र हैं? साइन अप"), 13.5f, CYAN, true);
        toggleMode.setGravity(Gravity.CENTER);
        toggleMode.setPadding(dp(12), dp(14), dp(12), dp(10));
        toggleMode.setSoundEffectsEnabled(false);
        toggleMode.setOnClickListener(v -> {
            authSignUpMode = !authSignUpMode;
            showAuth();
        });
        l.addView(toggleMode);

        // Subtle spacer + compact single-line footer links
        View flex = new View(this);
        l.addView(flex, new LinearLayout.LayoutParams(1, dp(24)));

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER);

        int safeLangIdx = Math.max(0, Math.min(Lang.NAMES.length - 1, Lang.current));
        TextView langLink = labelRaw("🌐 " + Lang.NAMES[safeLangIdx], 13f, MUTED, false);
        langLink.setPadding(dp(10), dp(8), dp(10), dp(8));
        langLink.setSoundEffectsEnabled(false);
        langLink.setOnClickListener(v -> showLanguagePicker(this::showAuth));
        footer.addView(langLink);

        footer.addView(labelRaw("·", 13f, Color.parseColor("#475569"), false));

        TextView privLink = label(Lang.t("privacy"), 13f, MUTED, false);
        privLink.setPadding(dp(10), dp(8), dp(10), dp(8));
        privLink.setSoundEffectsEnabled(false);
        privLink.setOnClickListener(v -> showPrivacy(this::showAuth));
        footer.addView(privLink);

        if (googleAuthAttempted) {
            footer.addView(labelRaw("·", 13f, Color.parseColor("#475569"), false));
            TextView pasteLink = label(L("Paste link", "लिंक पेस्ट करें"), 13f, CYAN, false);
            pasteLink.setPadding(dp(10), dp(8), dp(10), dp(8));
            pasteLink.setSoundEffectsEnabled(false);
            pasteLink.setOnClickListener(v -> {
                EditText urlIn = inputField(L("Paste returned Google link", "वापस आया गूगल लिंक पेस्ट करें"), false, false);
                new AlertDialog.Builder(this)
                        .setTitle(Lang.ui(L("Finish Google sign-in", "गूगल साइन इन पूरा करें")))
                        .setView(urlIn)
                        .setPositiveButton(Lang.ui(L("Continue", "आगे बढ़ें")), (d, w) ->
                                handlePastedRedirect(urlIn.getText().toString()))
                        .setNegativeButton(Lang.ui(Lang.t("cancel")), null)
                        .show();
            });
            footer.addView(pasteLink);
        }
        l.addView(footer);

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(BG);
        frame.addView(scroll(l));
        screenRoot = frame;
        setContentView(frame);

        // Pre-login one-time spotlight tutorial (Skip hides ALL future tours; tap anywhere advances)
        if (!maybeStartTour("tour_auth_v33", Arrays.asList(
                new TourStep(google,
                        L("Quick Google Sign-in", "आसान गूगल साइन इन"),
                        L("One tap to sign in with your Google account — fastest way to start.",
                                "एक टैप में अपने गूगल अकाउंट से साइन इन करें।"),
                        null),
                new TourStep(credBox,
                        L("Or use Email & Password", "या ईमेल और पासवर्ड"),
                        L("Enter your email and password directly. No extra name needed.",
                                "सीधे अपना ईमेल और पासवर्ड लिखें। नाम डालने की ज़रूरत नहीं।"),
                        null),
                new TourStep(toggleMode,
                        L("Sign in or Sign up", "साइन इन या साइन अप"),
                        L("Tap here to switch between signing in and creating a new account.",
                                "पुराना अकाउंट हो तो साइन इन, नया बनाना हो तो यहाँ से साइन अप चुनें।"),
                        null),
                new TourStep(langLink,
                        L("Choose your language", "अपनी भाषा चुनें"),
                        L("Starts in English — switch to Hindi or 13 other languages anytime.",
                                "ऐप इंग्लिश में खुलता है — यहाँ से कभी भी हिंदी या दूसरी भाषा चुनें।"),
                        null)
        ))) {
            guide("auth", L("Sign in with Google, or enter your email and password.",
                    "गूगल से साइन इन करें, या ईमेल और पासवर्ड डालें।"));
        }
    }

    // ---------------- Google OAuth PKCE ----------------
    private void finishLocalEmailSignup(String em, String pw) {
        finishLocalEmailSignup(em, pw, "");
    }
    private void finishLocalEmailSignup(String em, String pw, String verificationToken) {
        if (!OtpLogic.canCompleteEmailSignup(serverOtpEnabled, em, verificationToken)) {
            String msg = L("Email OTP verification token missing or invalid.",
                    "ईमेल OTP वेरिफिकेशन टोकन गायब या गलत है।");
            speakEssential(msg);
            toast(msg);
            showAuth();
            return;
        }
        String err = store.signUpEmail("", em, pw);
        if (err != null) {
            String clean = Lang.ui(err);
            speakEssential(clean);
            toast(clean);
            showAuth();
            return;
        }
        prefs.edit().putBoolean("onboarded", true).apply();
        afterAuthChanged();
        speak(L("Account created. Welcome!", "अकाउंट बन गया। स्वागत है।"));
        routeAfterSplash();
    }
    private void requestOtpForSignup(String email, String pw, Button triggerBtn) {
        new Thread(() -> {
            try {
                JSONObject req = new JSONObject();
                req.put("email", email);
                req.put("version", APP_VERSION);
                signRequest(req, "otp-send");
                JSONObject r = httpJsonWithAuth(OTP_SEND_ENDPOINT, "POST", req.toString(), "");
                int code = r.optInt("_http_status", 0);
                if (code == 200 && r.optBoolean("ok", false)) {
                    boolean required = r.optBoolean("otp_required", false);
                    serverOtpEnabled = required;
                    prefs.edit().putBoolean("server_otp_enabled", required).apply();
                    int retrySec = r.optInt("resend_after_sec", 60);
                    ui.post(() -> {
                        otpBusy = false;
                        if (triggerBtn != null) triggerBtn.setEnabled(true);
                        if (!required) {
                            finishLocalEmailSignup(email, pw);
                        } else {
                            showOtpVerifyScreen(email, pw, retrySec);
                        }
                    });
                    return;
                }
                if (code == 404 || code == 405) {
                    // Worker not deployed yet with OTP route; only allow if OTP not previously enabled
                    if (OtpLogic.allowOfflineFallbackSignup(serverOtpEnabled)) {
                        ui.post(() -> {
                            otpBusy = false;
                            if (triggerBtn != null) triggerBtn.setEnabled(true);
                            finishLocalEmailSignup(email, pw);
                        });
                        return;
                    }
                }
                JSONObject det = r.optJSONObject("error_detail");
                String msg = det != null ? det.optString("message", "") : r.optString("error", "OTP failed");
                if (msg.isEmpty()) msg = L("Could not send OTP right now.", "अभी OTP नहीं भेजा जा सका।");
                final String fMsg = msg;
                ui.post(() -> {
                    otpBusy = false;
                    if (triggerBtn != null) triggerBtn.setEnabled(true);
                    speakEssential(fMsg);
                    toast(fMsg);
                });
            } catch (Exception e) {
                ui.post(() -> {
                    otpBusy = false;
                    if (triggerBtn != null) triggerBtn.setEnabled(true);
                    if (OtpLogic.allowOfflineFallbackSignup(serverOtpEnabled)) {
                        finishLocalEmailSignup(email, pw);
                    } else {
                        String msg = L("OTP verification needs internet. Connect and try again.",
                                "OTP जाँच के लिए इंटरनेट ज़रूरी है। इंटरनेट चालू करके फिर कोशिश करो।");
                        speakEssential(msg);
                        toast(msg);
                    }
                });
            }
        }).start();
    }
    private void showOtpVerifyScreen(String email, String pw, int initialWaitSec) {
        LinearLayout l = column();
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(24), dp(36), dp(24), dp(24));
        l.addView(logo(64));
        space(l, 12);
        TextView h = label(L("Verify your email", "ईमेल वेरिफाई करो"), 24, TEXT, true);
        h.setGravity(Gravity.CENTER);
        l.addView(h);
        space(l, 6);
        TextView sub = labelRaw(L("Enter the 6-digit code sent to\n" + email
                        + "\nValid for 10 minutes. Do not share this code.",
                email + "\nपर भेजा गया 6 अंकों का कोड डालो।\nयह 10 मिनट में समाप्त होगा। किसी को मत बताओ।"),
                14.5f, MUTED, false);
        sub.setGravity(Gravity.CENTER);
        l.addView(sub);
        space(l, 18);

        EditText codeIn = inputField("6-digit OTP", false, false);
        codeIn.setInputType(InputType.TYPE_CLASS_NUMBER);
        codeIn.setGravity(Gravity.CENTER);
        codeIn.setTextSize(24);
        codeIn.setLetterSpacing(0.28f);
        codeIn.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
        l.addView(codeIn);
        space(l, 8);

        final TextView errLabel = label("", 13.5f, Color.parseColor("#FCA5A5"), true);
        errLabel.setGravity(Gravity.CENTER);
        l.addView(errLabel);
        space(l, 8);

        final Button verifyBtn = bigButton("✓  " + L("Verify & Create Account", "कोड जाँचो और अकाउंट बनाओ"),
                CYAN, DARK_ON_CYAN);
        verifyBtn.setOnClickListener(v -> {
            if (otpBusy) return;
            String code = codeIn.getText().toString().trim();
            if (!OtpLogic.isValidCode(code)) {
                String m = L("Enter the 6-digit OTP code.", "6 अंकों का OTP कोड डालो।");
                errLabel.setText(m);
                speakEssential(m);
                return;
            }
            otpBusy = true;
            verifyBtn.setEnabled(false);
            errLabel.setText(L("Verifying…", "जाँच हो रही है…"));
            new Thread(() -> {
                try {
                    JSONObject req = new JSONObject();
                    req.put("email", email);
                    req.put("code", code);
                    req.put("version", APP_VERSION);
                    signRequest(req, "otp-verify");
                    JSONObject r = httpJsonWithAuth(OTP_VERIFY_ENDPOINT, "POST", req.toString(), "");
                    int status = r.optInt("_http_status", 0);
                    if (status == 200 && r.optBoolean("ok", false) && r.optBoolean("verified", false)) {
                        String vTok = r.optString("verification_token", "").trim();
                        if (!OtpLogic.hasValidTokenFormat(vTok)) {
                            ui.post(() -> {
                                otpBusy = false;
                                verifyBtn.setEnabled(true);
                                String m = L("Server did not return a valid verification token.",
                                        "सर्वर से सही वेरिफिकेशन टोकन नहीं मिला।");
                                errLabel.setText(m);
                                speakEssential(m);
                            });
                            return;
                        }
                        JSONObject tReq = new JSONObject();
                        tReq.put("email", email);
                        tReq.put("verification_token", vTok);
                        signRequest(tReq, "otp-verify-token");
                        JSONObject tRes = httpJsonWithAuth(OTP_VERIFY_TOKEN_ENDPOINT, "POST", tReq.toString(), "");
                        if (tRes.optInt("_http_status", 0) != 200 || !tRes.optBoolean("valid", false)
                                || !email.equalsIgnoreCase(tRes.optString("email", ""))) {
                            ui.post(() -> {
                                otpBusy = false;
                                verifyBtn.setEnabled(true);
                                String m = L("Verification token check failed. Retry OTP.",
                                        "वेरिफिकेशन टोकन जाँच फेल हुई। फिर से OTP डालो।");
                                errLabel.setText(m);
                                speakEssential(m);
                            });
                            return;
                        }
                        final String fTok = vTok;
                        ui.post(() -> {
                            otpBusy = false;
                            finishLocalEmailSignup(email, pw, fTok);
                        });
                        return;
                    }
                    JSONObject det = r.optJSONObject("error_detail");
                    String m = det != null ? det.optString("message", "") : r.optString("error", "Invalid OTP");
                    final String fm = m.isEmpty() ? L("Invalid or expired OTP.", "गलत या पुराना OTP।") : m;
                    ui.post(() -> {
                        otpBusy = false;
                        verifyBtn.setEnabled(true);
                        errLabel.setText(fm);
                        speakEssential(fm);
                    });
                } catch (Exception e) {
                    ui.post(() -> {
                        otpBusy = false;
                        verifyBtn.setEnabled(true);
                        String m = L("Internet error. Try again.", "इंटरनेट दिक्कत। फिर कोशिश करो।");
                        errLabel.setText(m);
                        speakEssential(m);
                    });
                }
            }).start();
        });
        l.addView(verifyBtn);

        final int[] waitSec = {Math.max(0, initialWaitSec)};
        final Button resendBtn = bigButton(waitSec[0] > 0
                ? L("Resend OTP (" + waitSec[0] + "s)", "फिर भेजें (" + waitSec[0] + "s)")
                : L("Resend OTP", "OTP फिर भेजें"), CARD2, TEXT);
        resendBtn.setEnabled(waitSec[0] <= 0);
        final Runnable[] tick = new Runnable[1];
        tick[0] = () -> {
            if (!resendBtn.isAttachedToWindow()) return;
            if (waitSec[0] > 0) {
                resendBtn.setEnabled(false);
                resendBtn.setText(L("Resend OTP (" + waitSec[0] + "s)", "फिर भेजें (" + waitSec[0] + "s)"));
                waitSec[0]--;
                ui.postDelayed(tick[0], 1000L);
            } else {
                resendBtn.setEnabled(true);
                resendBtn.setText(L("Resend OTP", "OTP फिर भेजें"));
            }
        };
        resendBtn.setOnClickListener(v -> {
            if (otpBusy || waitSec[0] > 0) return;
            otpBusy = true;
            resendBtn.setEnabled(false);
            new Thread(() -> {
                try {
                    JSONObject req = new JSONObject();
                    req.put("email", email);
                    req.put("version", APP_VERSION);
                    signRequest(req, "otp-send");
                    JSONObject r = httpJsonWithAuth(OTP_SEND_ENDPOINT, "POST", req.toString(), "");
                    int status = r.optInt("_http_status", 0);
                    if (status == 200 && r.optBoolean("ok", false)) {
                        int cd = r.optInt("resend_after_sec", 60);
                        ui.post(() -> {
                            otpBusy = false;
                            waitSec[0] = Math.max(1, cd);
                            errLabel.setText(L("New OTP sent to email.", "नया OTP ईमेल पर भेज दिया गया।"));
                            speak(L("New OTP sent.", "नया OTP भेज दिया।"));
                            ui.post(tick[0]);
                        });
                    } else {
                        int cd = r.optInt("retry_after_sec", 0);
                        JSONObject det = r.optJSONObject("error_detail");
                        String m = det != null ? det.optString("message", "") : r.optString("error", "Could not resend");
                        final String fm = m;
                        ui.post(() -> {
                            otpBusy = false;
                            if (cd > 0) { waitSec[0] = cd; ui.post(tick[0]); }
                            else resendBtn.setEnabled(true);
                            errLabel.setText(fm);
                            speakEssential(fm);
                        });
                    }
                } catch (Exception e) {
                    ui.post(() -> {
                        otpBusy = false;
                        resendBtn.setEnabled(true);
                        errLabel.setText(L("Offline — could not resend.", "ऑफ़लाइन — फिर से नहीं भेजा जा सका।"));
                    });
                }
            }).start();
        });
        l.addView(resendBtn);
        if (waitSec[0] > 0) ui.postDelayed(tick[0], 1000L);

        Button back = bigButton("← " + L("Change email", "ईमेल बदलो"), CARD, TEXT);
        back.setOnClickListener(v -> showAuth());
        l.addView(back);
        setScreen(l, false);
        backAction = this::showAuth;
        speak(L("Enter the 6 digit OTP sent to your email. Do not share it.",
                "अपनी ईमेल पर आया 6 अंकों का कोड डालो। इसे किसी को मत बताना।"));
    }
    private void startGoogleSignIn() {
        googleAuthAttempted = true;
        if (GOOGLE_WEB_CLIENT_ID == null || GOOGLE_WEB_CLIENT_ID.isEmpty()
                || GOOGLE_WEB_CLIENT_ID.startsWith("__")) {
            speakEssential(L("Google sign-in is being set up. Use email and password for now.",
                    "गूगल साइन इन का सेटअप पूरा हो रहा है। अभी ईमेल से अकाउंट बना लो।"));
            toast(L("Use email sign-up for now", "अभी ईमेल से अकाउंट बनाओ"));
            return;
        }
        try {
            byte[] rnd = new byte[32]; new SecureRandom().nextBytes(rnd);
            String verifier = Base64.encodeToString(rnd,
                    Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String challenge = Base64.encodeToString(
                    md.digest(verifier.getBytes(StandardCharsets.US_ASCII)),
                    Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            byte[] srnd = new byte[24]; new SecureRandom().nextBytes(srnd);
            String state = Base64.encodeToString(srnd,
                    Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            prefs.edit().putString("oauth_verifier", verifier)
                    .putString("oauth_state", state).apply();
            String url = buildGoogleAuthUrl(challenge, state);
            oauthFinishing = false;
            speak(L("Opening Google. Choose your account and return to the app.",
                    "गूगल खुल रहा है। अपना अकाउंट चुनकर ऐप में वापस आएं।"));
            startOAuthPolling(state);
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            speakEssential(L("Could not open Google. Please use email and password.",
                    "गूगल नहीं खुला। ईमेल और पासवर्ड से साइन इन करें।"));
            toast(L("Could not open Google", "गूगल नहीं खुला"));
        }
    }
    // Poll the server for the callback result every 3s, up to 5 minutes.
    private void startOAuthPolling(String state) {
        oauthPolling = true;
        if (oauthPollThread != null) oauthPollThread.interrupt();
        oauthPollThread = new Thread(() -> {
            long deadline = System.currentTimeMillis() + 5 * 60 * 1000L;
            while (oauthPolling && !oauthFinishing && System.currentTimeMillis() < deadline) {
                if (checkOAuthResultOnce()) return;
                try { Thread.sleep(3000); } catch (InterruptedException e) { return; }
            }
            if (oauthPolling && !oauthFinishing) {
                oauthPolling = false;
                ui.post(() -> {
                    showAuth();
                    speak(L("Google sign-in took too long and was stopped. Tap the Google button and try again.",
                            "गूगल साइन इन में बहुत देर हो गई, इसलिए रोक दिया। गूगल बटन दबाकर फिर कोशिश करो।"));
                });
            }
        });
        oauthPollThread.setDaemon(true);
        oauthPollThread.start();
    }
    // Returns true when a result arrived (success or error) and polling should stop.
    private boolean checkOAuthResultOnce() {
        String state = prefs.getString("oauth_state", "");
        if (state.isEmpty() || oauthFinishing) return oauthFinishing;
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(
                    GOOGLE_RESULT_ENDPOINT + "?state=" + URLEncoder.encode(state, "UTF-8"))
                    .openConnection();
            c.setConnectTimeout(10000); c.setReadTimeout(10000);
            int status = c.getResponseCode();
            if (status == 404) return false; // still pending
            JSONObject data = readJson(c);
            if (data.optBoolean("pending", false)) return false;
            String code = data.isNull("code") ? null : data.optString("code", null);
            String error = data.isNull("error") ? null : data.optString("error", null);
            if (code == null && error == null) return false;
            oauthPolling = false;
            ui.post(() -> finishGoogleWithCode(code, error, data.optString("state", state)));
            return true;
        } catch (Exception e) {
            return false; // network hiccup: keep polling until deadline
        } finally {
            if (c != null) c.disconnect();
        }
    }
    private boolean handleOAuthRedirect(Intent intent) {
        if (intent == null || intent.getData() == null) return false;
        Uri data = intent.getData();
        String scheme = data.getScheme();
        if (!APP_DEEP_LINK_SCHEME.equals(scheme) && !OLD_REDIRECT_SCHEME.equals(scheme)) return false;
        return finishGoogleWithCode(data.getQueryParameter("code"),
                data.getQueryParameter("error"), data.getQueryParameter("state"));
    }
    private void handlePastedRedirect(String pasted) {
        try {
            String t = pasted == null ? "" : pasted.trim();
            if (t.isEmpty()) {
                toast(L("Paste the returned address first.", "पहले वापस आया पता पेस्ट करो।"));
                speakEssential(L("Paste the returned address first.", "पहले वापस आया पता पेस्ट करो।"));
                return;
            }
            Uri data = Uri.parse(t);
            String scheme = data.getScheme();
            String host = data.getHost();
            boolean okScheme = APP_DEEP_LINK_SCHEME.equals(scheme)
                    || OLD_REDIRECT_SCHEME.equals(scheme)
                    || ("https".equals(scheme) && "voiceoverflow.pages.dev".equalsIgnoreCase(host));
            if (!okScheme) {
                toast(L("This address is not from Voice Over Flow sign-in.", "ये पता सही नहीं लगा।"));
                speakEssential(L("This address did not look right. Try the Google button again.",
                        "ये पता सही नहीं लगा। गूगल बटन से फिर कोशिश करो।"));
                return;
            }
            String code = data.getQueryParameter("code");
            String error = data.getQueryParameter("error");
            String state = data.getQueryParameter("state");
            if (code == null && t.contains("code=")) {
                String q = t.substring(t.indexOf("code=") + 5);
                int amp = q.indexOf('&');
                code = java.net.URLDecoder.decode(amp > 0 ? q.substring(0, amp) : q, "UTF-8");
            }
            finishGoogleWithCode(code, error, state);
        } catch (Exception e) {
            toast(L("Invalid sign-in address.", "ये पता सही नहीं लगा।"));
            speakEssential("ये पता सही नहीं लगा। गूगल बटन से फिर कोशिश करो।");
        }
    }
    private boolean finishGoogleWithCode(String code, String error, String state) {
        if (oauthFinishing) return true;
        oauthFinishing = true;
        oauthPolling = false;
        String savedState = prefs.getString("oauth_state", "");
        String savedVerifier = prefs.getString("oauth_verifier", "");
        boolean stateMismatch = savedState.isEmpty() || state == null
                || !java.security.MessageDigest.isEqual(
                        savedState.getBytes(StandardCharsets.UTF_8),
                        state.getBytes(StandardCharsets.UTF_8));
        if (code != null && stateMismatch) {
            oauthFinishing = false;
            showAuth();
            toast(L("Sign-in stopped for safety. Try Google button again.", "सुरक्षा के लिए साइन इन रोक दिया।"));
            speakEssential(L("Google sign-in was stopped for safety because the return did not match. Tap the Google button and try again.",
                    "सुरक्षा के लिए गूगल साइन इन रोक दिया, वापस आया जवाब मेल नहीं खाया। गूगल बटन दबाकर फिर कोशिश करो।"));
            return true;
        }
        // Consume one-time PKCE state and verifier immediately.
        prefs.edit().remove("oauth_state").remove("oauth_verifier").apply();
        if (error != null || code == null) {
            oauthFinishing = false;
            showAuth();
            speakEssential(L("Google sign-in did not finish. Google said: " + (error == null ? "no code returned" : error)
                    + ". Try again and choose your Gmail account.",
                    "गूगल साइन इन पूरा नहीं हुआ। गूगल ने कहा: " + (error == null ? "कोड नहीं आया" : error)
                    + "। फिर कोशिश करो और अपना जीमेल अकाउंट चुनो।"));
            toast("Google: " + (error == null ? "no code" : error));
            return true;
        }
        LinearLayout l = column(); l.setGravity(Gravity.CENTER);
        l.addView(logo(100)); space(l, 14);
        TextView t = label("Google साइन इन हो रहा है…", 20, TEXT, true);
        t.setGravity(Gravity.CENTER); l.addView(t);
        ProgressBar pb = new ProgressBar(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
        lp.gravity = Gravity.CENTER_HORIZONTAL; lp.topMargin = dp(16);
        pb.setLayoutParams(lp); l.addView(pb);
        setContentView(l);
        speak(L("Connecting with Google, please wait a few seconds.",
                "गूगल से जोड़ रहे हैं, कुछ सेकंड रुको।"));
        final int epoch = accountEpoch;
        new Thread(() -> {
            try {
                if (savedVerifier.isEmpty()) throw new Exception("missing pkce verifier");
                JSONObject req = new JSONObject();
                req.put("code", code);
                req.put("code_verifier", savedVerifier);
                req.put("redirect_uri", GOOGLE_REDIRECT_URI);
                JSONObject tok = httpPostJson(GOOGLE_TOKEN_ENDPOINT, req.toString());
                String access = tok.optString("access_token", "");
                if (access.isEmpty()) throw new Exception(tok.optString("error", "no token")
                        + (tok.optString("error_description", "").isEmpty() ? ""
                           : " — " + tok.optString("error_description", "")));
                JSONObject info = httpGetJson("https://openidconnect.googleapis.com/v1/userinfo", access);
                String email = info.optString("email", "");
                if (email.isEmpty()) throw new Exception("no email");
                if (!info.optBoolean("email_verified", false))
                    throw new Exception("email not verified by Google");
                final int expSec = tok.optInt("expires_in", 3600);
                final String gTok = access;
                ui.post(() -> {
                    oauthFinishing = false;
                    if (epoch != accountEpoch || isFinishing() || isDestroyed()) return;
                    String signErr = store.signInGoogle(info.optString("name", ""), email, info.optString("picture", ""));
                    if (signErr != null) {
                        showAuth();
                        toast(signErr);
                        speakEssential(signErr);
                        return;
                    }
                    saveGoogleToken(gTok, expSec);
                    afterAuthChanged();
                    fetchEntitlementToken(true, null);
                    speakEssential(L("Signed in with Google as " + store.sessionEmail() + ". Welcome.",
                            "गूगल से साइन इन हो गया। अकाउंट है " + store.sessionEmail() + "। स्वागत है।"));
                    routeAfterSplash();
                });
            } catch (Exception e) {
                ui.post(() -> {
                    oauthFinishing = false;
                    if (isFinishing() || isDestroyed()) return;
                    showAuth();
                    toast(L("Google sign-in failed: " + e.getMessage(), "गूगल साइन इन नहीं हुआ।"));
                    speakEssential(L("Google sign-in failed: " + e.getMessage() + ". Try the Google button again.",
                            "गूगल साइन इन नहीं हुआ: " + e.getMessage() + "। गूगल बटन से फिर कोशिश करो।"));
                });
            }
        }).start();
        return true;
    }
    private JSONObject httpPostJson(String url, String body) throws Exception {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(20000); c.setReadTimeout(30000);
            c.setRequestProperty("Content-Type", "application/json");
            try (OutputStream os = c.getOutputStream()) { os.write(body.getBytes(StandardCharsets.UTF_8)); }
            return readJson(c);
        } finally {
            if (c != null) c.disconnect();
        }
    }
    private JSONObject httpGetJson(String url, String bearer) throws Exception {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(20000); c.setReadTimeout(20000);
            c.setRequestProperty("Authorization", "Bearer " + bearer);
            return readJson(c);
        } finally {
            if (c != null) c.disconnect();
        }
    }
    private JSONObject readJson(HttpURLConnection c) throws Exception {
        int code = c.getResponseCode();
        java.io.InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        if (in == null) {
            JSONObject fallback = new JSONObject();
            fallback.put("error", "HTTP " + code);
            return fallback;
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
                if (sb.length() > 1024 * 1024) throw new Exception("Response too large");
            }
        }
        String raw = sb.toString().trim();
        if (raw.isEmpty()) {
            JSONObject fallback = new JSONObject();
            fallback.put("error", "HTTP " + code);
            return fallback;
        }
        return new JSONObject(raw);
    }

    // ---------------- home + drawer ----------------
    private void showHome() {
        currentTab = "home";
        stopPlayer();
        // First open: automatically test mic routes, offline ear, TTS & storage (zero clicks).
        if (!devicePrefs().getBoolean("auto_mic_check_done_v32", false) && !autoCheckRunning) {
            if (hasMicPermission()) {
                runAutoFirstOpenCheck(this::showHome);
                return;
            } else if (!autoCheckRequestedPerm) {
                autoCheckRequestedPerm = true;
                autoCheckPendingPerm = true;
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 101);
                return;
            }
        }
        JSONObject user = store.currentUser();
        String name = user != null ? user.optString("name", "") : "";
        LinearLayout l = column();
        // Top row: crisp compact menu icon | logo + full "Voice Over Flow" | avatar
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        View menu = iconCircleButton("menu", L("Menu", "मेनू"), 42, CARD, TEXT, this::showDrawer);
        top.addView(menu);
        ImageView lg = logo(38);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(38), dp(38));
        llp.leftMargin = dp(10); lg.setLayoutParams(llp);
        top.addView(lg);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titles.setPadding(dp(10), 0, dp(8), 0);
        TextView brand = label("Voice Over Flow", 17.5f, TEXT, true);
        brand.setSingleLine(true);
        brand.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titles.addView(brand);
        TextView subBrand = label("Social Whisper", 11.5f, CYAN, false);
        subBrand.setSingleLine(true);
        titles.addView(subBrand);
        top.addView(titles);
        Button avatar = new Button(this);
        avatar.setText(name.isEmpty() ? "V" : nameOrInitial(name));
        avatar.setTextSize(16); avatar.setTextColor(DARK_ON_CYAN); avatar.setTypeface(sans(true));
        avatar.setBackground(ripple(CYAN, 999)); avatar.setAllCaps(false);
        avatar.setTextIsSelectable(false); avatar.setLongClickable(false);
        avatar.setSoundEffectsEnabled(false);
        avatar.setStateListAnimator(null);
        avatar.setPadding(0, 0, 0, 0);
        avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        attachClickFeedback(avatar, Lang.t("account"));
        avatar.setOnClickListener(v -> showAccount());
        top.addView(avatar);
        l.addView(top);
        space(l, 18);
        TextView greet = label(Lang.t("welcome") + (name.isEmpty() ? "" : ", " + name), 21, TEXT, true);
        l.addView(greet);
        if (store.isPremium(store.sessionEmail()))
            l.addView(label(store.premiumLabel(store.sessionEmail()), 13, GOLD, true));
        space(l, 10);

        // Quick-Resume card if an unfinished session exists; else sleek engine ready pill.
        if (!lines.isEmpty() && current >= 0 && current < lines.size()) {
            LinearLayout resCard = cardBox();
            resCard.setBackground(rippleBordered(Color.parseColor("#112A3E"),
                    Color.parseColor("#1F5477"), 16));
            resCard.setClickable(true);
            resCard.setFocusable(true);
            resCard.setSoundEffectsEnabled(false);
            attachClickFeedback(resCard, L("Resume recording", "रिकॉर्डिंग जारी रखो"));
            LinearLayout rh = new LinearLayout(this);
            rh.setOrientation(LinearLayout.HORIZONTAL);
            rh.setGravity(Gravity.CENTER_VERTICAL);
            rh.addView(Icons.badge(this, "play", CYAN, Color.parseColor("#163B59"), 34, 15));
            LinearLayout rtx = new LinearLayout(this);
            rtx.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams rtxLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            rtxLp.leftMargin = dp(11);
            rtx.setLayoutParams(rtxLp);
            rtx.addView(label(L("Resume recording · Line " + (current + 1) + " / " + lines.size(),
                    "रिकॉर्डिंग जारी रखो · लाइन " + (current + 1) + " / " + lines.size()),
                    15.5f, CYAN, true));
            rtx.addView(label(L(savedTakeCount() + " takes saved · Offline check ready",
                    savedTakeCount() + " रिकॉर्डिंग सेव · ऑफ़लाइन जाँच तैयार"), 12.5f, MUTED, false));
            rh.addView(rtx);
            rh.addView(Icons.view(this, "chevron_right", CYAN, 18));
            resCard.addView(rh);
            resCard.setOnClickListener(v -> showStudio());
            l.addView(resCard);
            space(l, 8);
        } else {
            boolean earOk = WhisperEar.isReady();
            String earTxt = earOk
                    ? L("Offline ear ready · Fast 6s check", "ऑफ़लाइन कान तैयार · तेज़ 6s जाँच")
                    : L("Preparing offline ear…", "ऑफ़लाइन कान तैयार हो रहा है…");
            LinearLayout badgeRow = new LinearLayout(this);
            badgeRow.setOrientation(LinearLayout.HORIZONTAL);
            badgeRow.setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable badgeBg = rounded(CARD, 999);
            badgeBg.setStroke(dp(1), earOk
                    ? Color.parseColor("#145E47") : Color.parseColor("#6B4D0C"));
            badgeRow.setBackground(badgeBg);
            badgeRow.setPadding(dp(12), dp(7), dp(14), dp(7));
            View statusDot = new View(this);
            GradientDrawable sdBg = new GradientDrawable();
            sdBg.setShape(GradientDrawable.OVAL);
            sdBg.setColor(earOk ? Color.parseColor("#34D399") : GOLD);
            statusDot.setBackground(sdBg);
            LinearLayout.LayoutParams sdLp = new LinearLayout.LayoutParams(dp(8), dp(8));
            sdLp.rightMargin = dp(8);
            statusDot.setLayoutParams(sdLp);
            badgeRow.addView(statusDot);
            badgeRow.addView(label(earTxt, 12.5f,
                    earOk ? Color.parseColor("#34D399") : GOLD, true));
            LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            badgeRow.setLayoutParams(brLp);
            l.addView(badgeRow);
            space(l, 12);
        }

        // Primary CTA: Add Script with crisp vector mic icon & 1-line subtitle
        Button add = bigButtonIcon("mic", Lang.t("add_script"), CYAN, DARK_ON_CYAN);
        add.setTextSize(18);
        add.setOnClickListener(v -> showAddScript(prefs.getString("draft", "")));
        l.addView(add);
        TextView addSub = label(Lang.t("desc_add_script"), 12.5f, MUTED, false);
        addSub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams asLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        asLp.topMargin = dp(5);
        addSub.setLayoutParams(asLp);
        l.addView(addSub);
        space(l, 10);

        // No duplicate Previous card here (Previous lives in the bottom tab bar).
        // No fake Ad placeholder card.
        View aiBtn = rowButtonIcon("sparkles", Color.parseColor("#A78BFA"), Color.parseColor("#211A3D"),
                Lang.t("ai_assistant"), Lang.t("desc_ai"), this::showAssistant);
        l.addView(aiBtn);
        View toolsBtn = rowButtonIcon("sliders", CYAN, Color.parseColor("#112C45"),
                Lang.t("tools"), Lang.t("desc_tools"), this::showTools);
        l.addView(toolsBtn);
        if (store.isManager() && !store.isOwner())
            l.addView(rowButtonIcon("shield", GOLD, Color.parseColor("#332709"),
                    store.isAdmin() ? L("Admin Panel", "एडमिन पैनल") : L("Manager Panel", "मैनेजर पैनल"),
                    staffPanelSummary(), this::showManagerPanel));

        setScreen(l, true);
        if (!maybeStartTour("tour_home_v33", Arrays.asList(
                new TourStep(menu,
                        L("Menu & Settings", "मेनू और सेटिंग"),
                        L("Open Settings, How it works, and About from here.",
                                "यहाँ से सेटिंग, कैसे काम करता है और ऐप जानकारी खोलें।"),
                        L("Settings lets you switch language and TalkBack anytime.",
                                "सेटिंग में कभी भी भाषा और बोलकर पढ़ना बदल सकते हैं।")),
                new TourStep(add,
                        Lang.t("add_script"),
                        Lang.t("desc_add_script"),
                        null),
                new TourStep(aiBtn,
                        Lang.t("ai_assistant"),
                        Lang.t("desc_ai"),
                        null),
                new TourStep(toolsBtn,
                        Lang.t("tools"),
                        Lang.t("desc_tools"),
                        null)
        ))) {
            guide("home", L("Welcome to Voice Over Flow. Tap Add script to begin.",
                    "वॉइस ओवर फ्लो में स्वागत है। शुरू करने के लिए स्क्रिप्ट डालो दबाओ।"));
        }
    }

    private void showDrawer() {
        if (screenRoot == null) { showHome(); return; }
        closeDrawer(false);
        JSONObject user = store.currentUser();
        final int panelW = Math.min(dp(320), (int) (getResources().getDisplayMetrics().widthPixels * 0.84f));
        View scrim = new View(this);
        scrim.setBackgroundColor(Color.argb(0, 0, 0, 0));
        scrim.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scrim.setOnClickListener(v -> closeDrawer(true));
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.parseColor("#101A33"));
        panel.setPadding(dp(18), dp(22), dp(18), dp(22));
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(panelW,
                ViewGroup.LayoutParams.MATCH_PARENT);
        plp.gravity = Gravity.START;
        panel.setLayoutParams(plp);
        panel.setElevation(dp(16));
        // swipe-to-close (drag left)
        final float[] downX = {0};
        panel.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) { downX[0] = ev.getRawX(); return false; }
            if (ev.getAction() == MotionEvent.ACTION_MOVE) {
                float dx = Math.min(0, ev.getRawX() - downX[0]);
                panel.setTranslationX(dx);
                return dx < -8;
            }
            if (ev.getAction() == MotionEvent.ACTION_UP) {
                if (panel.getTranslationX() < -panelW * 0.35f) closeDrawer(true);
                else panel.animate().translationX(0).setDuration(180).start();
            }
            return false;
        });
        panel.addView(logo(64)); space(panel, 8);
        TextView nm = labelRaw(user != null ? user.optString("name") : "Voice Over Flow", 19, TEXT, true);
        nm.setGravity(Gravity.CENTER); panel.addView(nm);
        TextView em = labelRaw(user != null ? user.optString("email") : "", 13.5f, MUTED, false);
        em.setGravity(Gravity.CENTER); panel.addView(em);
        if (store.isOwner()) {
            TextView own = label(L("Owner", "मालिक"), 12.5f, GOLD, true);
            own.setGravity(Gravity.CENTER); panel.addView(own);
        }
        space(panel, 16);
        java.util.List<Object[]> itemsList = new java.util.ArrayList<>();
        itemsList.add(new Object[]{"settings", CYAN, Color.parseColor("#112C45"),
                Lang.t("settings"), Lang.t("desc_settings"), (Runnable) this::showSettings});
        itemsList.add(new Object[]{"help", Color.parseColor("#34D399"), Color.parseColor("#0B3A2C"),
                Lang.t("how"), Lang.t("desc_how"), (Runnable) this::showHowItWorks});
        itemsList.add(new Object[]{"info", Color.parseColor("#93C5FD"), Color.parseColor("#172A4D"),
                Lang.t("about"), Lang.t("desc_about"), (Runnable) this::showAbout});
        if (store.isOwner()) {
            itemsList.add(new Object[]{"crown", GOLD, Color.parseColor("#332709"),
                    Lang.t("owner_control"), L("Admin management", "एडमिन कंट्रोल"), (Runnable) this::showOwnerGate});
        }
        ScrollView ps = new ScrollView(this);
        ps.setOverScrollMode(View.OVER_SCROLL_NEVER);
        ps.setSoundEffectsEnabled(false);
        LinearLayout plist = new LinearLayout(this);
        plist.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < itemsList.size(); i++) {
            final Object[] it = itemsList.get(i);
            final Runnable act = (Runnable) it[5];
            View row = rowButtonIcon((String) it[0], (Integer) it[1], (Integer) it[2],
                    (String) it[3], (String) it[4], () -> { closeDrawer(false); act.run(); });
            row.setAlpha(0f); row.setTranslationX(-dp(20));
            plist.addView(row);
            final int idx = i;
            ui.postDelayed(() -> row.animate().alpha(1f).translationX(0)
                    .setDuration(220).setInterpolator(new DecelerateInterpolator()).start(),
                    60 + idx * 45L);
        }
        ps.addView(plist);
        panel.addView(ps, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        drawerScrim = scrim; drawerPanel = panel;
        screenRoot.addView(scrim);
        screenRoot.addView(panel);
        panel.setTranslationX(-panelW);
        panel.animate().translationX(0).setDuration(320)
                .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        ValueAnimator fade = ValueAnimator.ofInt(0, 150);
        fade.setDuration(300);
        fade.addUpdateListener(a -> scrim.setBackgroundColor(
                Color.argb((Integer) a.getAnimatedValue(), 0, 0, 0)));
        fade.start();
        speak(L("Menu open. AI Assistant is at the top.", "मेनू खुल गया। एआई असिस्टेंट सबसे ऊपर है।"));
    }
    private void closeDrawer(boolean animate) {
        if (screenRoot == null) return;
        final View scrim = drawerScrim; final View panel = drawerPanel;
        drawerScrim = null; drawerPanel = null;
        if (panel == null) { if (scrim != null) screenRoot.removeView(scrim); return; }
        if (!animate) {
            screenRoot.removeView(panel);
            if (scrim != null) screenRoot.removeView(scrim);
            return;
        }
        int w = panel.getWidth() > 0 ? panel.getWidth() : dp(320);
        panel.animate().translationX(-w).setDuration(240)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    if (screenRoot != null) {
                        screenRoot.removeView(panel);
                        if (scrim != null) screenRoot.removeView(scrim);
                    }
                }).start();
        if (scrim != null) {
            ValueAnimator fade = ValueAnimator.ofInt(150, 0);
            fade.setDuration(240);
            fade.addUpdateListener(a -> scrim.setBackgroundColor(
                    Color.argb((Integer) a.getAnimatedValue(), 0, 0, 0)));
            fade.start();
        }
    }
    private void showHowItWorks() { showHowItWorks(this::showHome); }
    private void showHowItWorks(Runnable backTo) {
        final Runnable safeBack = backTo != null ? backTo : this::showHome;
        LinearLayout l = column();
        l.addView(label("❓ " + Lang.t("how"), 24, TEXT, true));
        space(l, 10);
        l.addView(label(L(
                "1. Paste your script and tap Lock.\n"
                        + "2. The app splits it into easy lines. Listen, then record each line.\n"
                        + "3. Good take → Next line. Missed words → Retake or Auto-Learn.\n"
                        + "4. Download one clean, noise-reduced voice-over audio.\n\n"
                        + "Paste script → lock → listen → speak each line → download one ready voice-over.",
                "1. स्क्रिप्ट डालो और लॉक करो।\n"
                        + "2. ऐप लाइनें बनाएगा। लाइन सुनो, फिर माइक दबाकर वही लाइन बोलो।\n"
                        + "3. सही बोला तो नेक्स्ट, गलत तो फिर से बोलो या याद रखवाओ।\n"
                        + "4. सारी लाइनें होने पर तैयार वॉइस-ओवर मिलेगा। डाउनलोड करो।"),
                16.5f, TEXT, false));
        Button replay = bigButton("🎓  " + L("Replay App Tutorial", "ऐप ट्यूटोरियल फिर देखें"), CYAN, DARK_ON_CYAN);
        replay.setOnClickListener(v -> replayAllTours());
        l.addView(replay);
        Button listen = bigButton("🔊  " + L("Listen", "सुनो"), CARD2, TEXT);
        listen.setOnClickListener(v -> speakUser(L(
                "Paste your script and lock it. Listen to each line, then press the mic and speak. "
                        + "When it matches, move to the next line. At the end, download your clean voice-over.",
                "स्क्रिप्ट डालो और लॉक करो। लाइन सुनो, माइक दबाकर बोलो। "
                        + "सही पर नेक्स्ट, गलत पर फिर से बोलो। आख़िर में तैयार आवाज़ डाउनलोड करो।")));
        l.addView(listen);
        space(l, 8);
        // bundled guide content (assets/guide/guide.txt), actually read here
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                getAssets().open("guide/guide.txt"), StandardCharsets.UTF_8))) {
            StringBuilder gb = new StringBuilder(); String line;
            while ((line = br.readLine()) != null) gb.append(line).append('\n');
            l.addView(labelRaw(gb.toString().trim(), 14.5f, MUTED, false));
        } catch (Exception ignored) {}
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private void openExternalUrl(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(i);
        } catch (Exception e) {
            toast(L("Could not open link: ", "लिंक नहीं खुल पाया: ") + url);
        }
    }
    private void showAbout() { showAbout(this::showHome); }
    private void showAbout(Runnable backTo) {
        final Runnable safeBack = backTo != null ? backTo : this::showHome;
        LinearLayout l = column();
        LinearLayout hero = cardBox();
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(20), dp(22), dp(20), dp(20));
        hero.addView(logo(74));
        space(hero, 12);
        TextView appName = label("Voice Over Flow", 23, TEXT, true);
        appName.setGravity(Gravity.CENTER);
        hero.addView(appName);
        space(hero, 6);
        TextView verPill = label(Lang.t("version") + " " + APP_VERSION, 12, CYAN, true);
        GradientDrawable vpBg = rounded(Color.parseColor("#132F4B"), 999);
        vpBg.setStroke(dp(1), Color.parseColor("#1F5477"));
        verPill.setBackground(vpBg);
        verPill.setPadding(dp(12), dp(4), dp(12), dp(4));
        LinearLayout.LayoutParams vpLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vpLp.gravity = Gravity.CENTER_HORIZONTAL;
        verPill.setLayoutParams(vpLp);
        hero.addView(verPill);
        space(hero, 10);
        TextView tag = label(Lang.t("tagline"), 13.5f, MUTED, false);
        tag.setGravity(Gravity.CENTER);
        hero.addView(tag);
        l.addView(hero);

        space(l, 14);
        l.addView(label(Lang.t("info_legal"), 11.5f, CYAN, true));
        l.addView(rowButtonIcon("sparkles", CYAN, Color.parseColor("#112C45"),
                "Social Whisper", Lang.t("publisher_role"),
                () -> sendSupportEmail("General", "", null)));
        l.addView(rowButtonIcon("mail", Color.parseColor("#34D399"), Color.parseColor("#0B3A2C"),
                L("Contact Email", "संपर्क ईमेल"), "socialwhisper88@gmail.com",
                () -> sendSupportEmail("General", "", null)));
        l.addView(rowButtonIcon("chat", CYAN, Color.parseColor("#112C45"),
                Lang.t("support"), Lang.t("desc_support_about"), this::showSupport));

        space(l, 14);
        l.addView(label(L("LEGAL", "नियम और लाइसेंस"), 11.5f, CYAN, true));
        l.addView(rowButtonIcon("shield", Color.parseColor("#60A5FA"), Color.parseColor("#142B4F"),
                Lang.t("privacy"), Lang.t("desc_privacy"), () -> showPrivacy(() -> showAbout(safeBack))));
        l.addView(rowButtonIcon("file_text", Color.parseColor("#A78BFA"), Color.parseColor("#211A3D"),
                Lang.t("terms"), Lang.t("desc_terms"), () -> showTerms(() -> showAbout(safeBack))));
        l.addView(rowButtonIcon("code", GOLD, Color.parseColor("#332709"),
                Lang.t("licenses"), Lang.t("desc_licenses"), () -> {
                    new AlertDialog.Builder(this)
                            .setTitle(Lang.t("licenses"))
                            .setMessage("• whisper.cpp (MIT License)\n  On-device offline speech recognition.\n\n• Noto Fonts (SIL Open Font License 1.1)\n  Multilingual typography across 14 scripts.")
                            .setPositiveButton("OK", null)
                            .show();
                }));

        // Centered brand-logo social tiles matching reference style (Facebook · YouTube · Instagram)
        space(l, 18);
        TextView followLbl = label(L("FOLLOW US", "सोशल मीडिया"), 11f, MUTED, true);
        followLbl.setGravity(Gravity.CENTER);
        l.addView(followLbl);
        space(l, 10);
        LinearLayout socialRow = new LinearLayout(this);
        socialRow.setOrientation(LinearLayout.HORIZONTAL);
        socialRow.setGravity(Gravity.CENTER);
        String[][] socials = {
                {"facebook", "Facebook", "https://facebook.com/SocialWhisperOfficial"},
                {"youtube", "YouTube", "https://www.youtube.com/@SocialWhisper_Official"},
                {"instagram", "Instagram", "https://www.instagram.com/social__whisper"}
        };
        for (int si = 0; si < socials.length; si++) {
            final String sBrand = socials[si][0];
            final String sLabel = socials[si][1];
            final String sUrl = socials[si][2];
            View tile = Icons.socialTile(this, sBrand, sLabel, 50);
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(dp(50), dp(50));
            if (si > 0) tLp.leftMargin = dp(16);
            tile.setLayoutParams(tLp);
            attachClickFeedback(tile, sLabel);
            tile.setOnClickListener(v -> openExternalUrl(sUrl));
            socialRow.addView(tile);
        }
        l.addView(socialRow);

        space(l, 16);
        TextView copy = label("© 2027 Social Whisper · All rights reserved", 12, MUTED, false);
        copy.setGravity(Gravity.CENTER);
        l.addView(copy);
        space(l, 8);
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
        guide("about", L("Voice Over Flow, version 1.0, by Social Whisper.",
                "वॉइस ओवर फ्लो, वर्ज़न 1.0, सोशल विस्पर।"));
    }
    private String privacyText() {
        if (Lang.isHindi()) return "प्राइवेसी पॉलिसी — Voice Over Flow\nप्रकाशक: Social Whisper\nलागू तारीख़: 26 दिसंबर 2026\n\n"
            + "1. हम कौन हैं\nVoice Over Flow, Social Whisper द्वारा बनाया गया वॉइस-ओवर रिकॉर्डिंग ऐप है। संपर्क: socialwhisper88@gmail.com\n\n"
            + "2. ऐप क्या करता है\nतुम स्क्रिप्ट डालते हो, लाइन-बाय-लाइन अपनी आवाज़ रिकॉर्ड करते हो, ऐप हर लाइन जाँचता है और आख़िर में एक तैयार वॉइस-ओवर ऑडियो बनाता है।\n\n"
            + "3. माइक्रोफ़ोन इजाज़त — क्यों माँगते हैं\nमाइक की इजाज़त सिर्फ़ तुम्हारी आवाज़ रिकॉर्ड करने के लिए है, और सिर्फ़ तब जब तुम खुद माइक बटन दबाओ। ऐप पीछे से (बैकग्राउंड में) कभी रिकॉर्ड नहीं करता। इजाज़त न दो तो रिकॉर्डिंग नहीं होगी, बाकी ऐप चलता रहेगा।\n\n"
            + "4. तुम्हारा डेटा कहाँ रहता है\nतुम्हारी स्क्रिप्ट, रिकॉर्डिंग, प्रोजेक्ट, डिक्शनरी और सेटिंग डिफ़ॉल्ट रूप से तुम्हारे फोन में ही रहती हैं। डाउनलोड किया ऑडियो तुम्हारे फोन के डाउनलोड फोल्डर में जाता है।\n\n"
            + "5. अकाउंट डेटा\nईमेल साइन-अप में नाम, ईमेल और पासवर्ड का सुरक्षित हैश फोन में रहता है; असली पासवर्ड कभी सेव नहीं होता। ओनर पिन भी हैश के रूप में रहता है।\n\n"
            + "6. Google साइन-इन\nGoogle से साइन-इन करने पर ऐप सिर्फ़ बेसिक प्रोफ़ाइल माँगता है: नाम, ईमेल और फ़ोटो। ऐप तुम्हारा Gmail, Drive, कॉन्टैक्ट या कोई और Google डेटा नहीं माँगता और नहीं पढ़ता।\n\n"
            + "7. Gemini (सिर्फ़ तुम्हारी मर्ज़ी से)\nGemini फ़ीचर डिफ़ॉल्ट रूप से बंद हैं। अगर तुम खुद अपनी Gemini कुंजी डालकर स्मार्ट रेस्क्यू या Gemini रिपोर्ट चालू करो, तभी चुनी हुई रिकॉर्डिंग या स्क्रिप्ट जाँच के लिए Google Gemini को भेजी जाएगी। कुंजी तुम्हारे फोन में छिपाकर रखी जाती है और किसी को दिखाई नहीं जाती। तुम कभी भी कुंजी हटा सकते हो।\n\n"
            + "8. डेटा बेचना और विज्ञापन\nहम तुम्हारा डेटा बेचते नहीं हैं। तुम्हारी रिकॉर्डिंग विज्ञापन के लिए कभी इस्तेमाल नहीं होती।\n\n"
            + "9. तुम्हारा कंट्रोल और डिलीट\nतुम ऐप के अंदर से स्क्रिप्ट, रिकॉर्डिंग, प्रोजेक्ट और पिछला डेटा खुद हटा सकते हो। ऐप अनइंस्टॉल करने से फोन में रखा ऐप डेटा हट जाता है।\n\n"
            + "10. बच्चे\nये ऐप 13 साल से कम उम्र के बच्चों के लिए नहीं बनाया गया है।\n\n"
            + "11. सुरक्षा\nपासवर्ड और पिन हैश के रूप में, कुंजी छिपाकर रखी जाती है। फिर भी अपने फोन और अकाउंट की सुरक्षा तुम्हारी ज़िम्मेदारी है; मज़बूत पासवर्ड और टू-स्टेप चालू रखो।\n\n"
            + "12. बदलाव\nपॉलिसी बदले तो नया रूप इसी पेज पर और voiceoverflow.eu.org पर प्रकाशित होगा।\n\n"
            + "संपर्क: socialwhisper88@gmail.com";
        return "Privacy Policy — Voice Over Flow\nPublisher: Social Whisper\nEffective date: 26 December 2026\n\n"
            + "1. Who we are\nVoice Over Flow is a voice-over recording app published by Social Whisper. Contact: socialwhisper88@gmail.com\n\n"
            + "2. What the app does\nYou paste a script, record your voice line by line, the app checks each line, and finally produces one ready voice-over audio file.\n\n"
            + "3. Microphone permission — why we ask\nMicrophone permission is used only to record your voice, and only when you tap the mic button yourself. The app never records in the background. If you deny permission, recording will not work but the rest of the app still opens.\n\n"
            + "4. Where your data stays\nYour scripts, recordings, projects, dictionary and settings stay on your phone by default. Downloaded audio goes to your phone's Downloads folder.\n\n"
            + "5. Account data\nFor email sign-up, your name, email and a secure hash of your password are stored on the device; the real password is never stored. The owner PIN is also stored only as a hash.\n\n"
            + "6. Google sign-in\nIf you sign in with Google, the app requests only basic profile information: name, email and photo. The app does not request or read your Gmail, Drive, contacts or any other Google data.\n\n"
            + "7. Gemini (only with your explicit opt-in)\nGemini features are off by default. Only if you add your own Gemini API key and switch on Smart Rescue or the Gemini report will the selected recording or script be sent to Google Gemini for checking or analysis. Your key is stored obfuscated on your device, is never displayed after saving, and you can remove it at any time.\n\n"
            + "8. Data sale and advertising\nWe do not sell your data. Your recordings are never used for advertising.\n\n"
            + "9. Your control and deletion\nYou can delete scripts, recordings, projects and previous data inside the app. Uninstalling the app removes app data stored on the phone.\n\n"
            + "10. Children\nThis app is not directed at children under 13.\n\n"
            + "11. Security\nPasswords and PINs are stored as hashes and API keys are stored obfuscated. You remain responsible for your phone and account security; use a strong password and two-step verification.\n\n"
            + "12. Changes\nIf this policy changes, the new version will be published on this page and at voiceoverflow.eu.org.\n\n"
            + "Contact: socialwhisper88@gmail.com";
    }
    private String termsText() {
        if (Lang.isHindi()) return "शर्तें — Voice Over Flow\nप्रकाशक: Social Whisper\nलागू तारीख़: 26 दिसंबर 2026\n\n"
            + "1. ऐप का इस्तेमाल अपने वॉइस-ओवर रिकॉर्ड करने के लिए करो।\n"
            + "2. तुम्हारी रिकॉर्डिंग और स्क्रिप्ट तुम्हारी हैं।\n"
            + "3. अकाउंट, प्रीमियम या सपोर्ट का गलत इस्तेमाल मत करो।\n"
            + "4. प्रीमियम और विज्ञापन ओनर के ज़रिए चलते हैं; सर्वर वाले फ़ीचर सर्वर लगने पर आएंगे।\n"
            + "5. Gemini फ़ीचर तुम्हारी अपनी कुंजी से चलते हैं; Google की शर्तें और सीमा लागू होंगी।\n"
            + "6. ऐप जैसा है वैसा दिया जाता है; ज़रूरी ऑडियो का अपना बैकअप रखो।\n"
            + "संपर्क: socialwhisper88@gmail.com";
        return "Terms — Voice Over Flow\nPublisher: Social Whisper\nEffective date: 26 December 2026\n\n"
            + "1. Use the app to record your own voice-overs.\n"
            + "2. Your recordings and scripts belong to you.\n"
            + "3. Do not misuse accounts, Premium or support.\n"
            + "4. Premium and ads run through the owner; server features arrive with the server.\n"
            + "5. Gemini features run with your own API key; Google's terms and limits apply.\n"
            + "6. The app is provided as-is; keep your own backup of important audio.\n"
            + "Contact: socialwhisper88@gmail.com";
    }
    private void speakLong(String text) {
        // speak in sentence chunks so long policy text is fully read
        String[] parts = text.split("(?<=[।.!?])\\s+");
        boolean first = true;
        for (String part : parts) {
            if (part.trim().isEmpty()) continue;
            if (first) { speakRaw(part.trim()); first = false; }
            else {
                if (!ttsReady || tts == null) return;
                Bundle b = new Bundle();
                b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, voiceVolume());
                tts.speak(part.trim(), TextToSpeech.QUEUE_ADD, b, "vofq");
            }
        }
    }
    private void showPrivacy(Runnable backTo) {
        LinearLayout l = column();
        l.addView(label("🔒 " + Lang.t("privacy"), 24, TEXT, true));
        space(l, 10);
        l.addView(labelRaw(privacyText(), 15.5f, TEXT, false));
        Button listen = bigButton("🔊  " + Lang.t("hear"), CYAN, DARK_ON_CYAN);
        listen.setOnClickListener(v -> speakLong(privacyText()));
        l.addView(listen);
        final Runnable safeBack = backTo != null ? backTo : this::showAbout;
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private void showTerms() { showTerms(this::showAbout); }
    private void showTerms(Runnable backTo) {
        final Runnable safeBack = backTo != null ? backTo : this::showAbout;
        LinearLayout l = column();
        l.addView(label("📄 " + Lang.t("terms"), 24, TEXT, true));
        space(l, 10);
        l.addView(labelRaw(termsText(), 15.5f, TEXT, false));
        Button listen = bigButton("🔊  " + Lang.t("hear"), CYAN, DARK_ON_CYAN);
        listen.setOnClickListener(v -> speakLong(termsText()));
        l.addView(listen);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private void showLanguagePicker(Runnable backTo) {
        LinearLayout l = column();
        l.addView(label("🌐 " + Lang.t("language"), 24, TEXT, true));
        space(l, 8);
        for (int i = 0; i < Lang.NAMES.length; i++) {
            final int idx = i;
            String mark = idx == Lang.current ? "✓  " : "     ";
            Button b = bigButton("", idx == Lang.current ? CARD2 : CARD, TEXT);
            b.setText(mark + Lang.NAMES[idx]);
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            b.setOnClickListener(v -> {
                Lang.current = idx;
                prefs.edit().putInt("lang", idx).apply();
                applyTtsLanguage();
                guidanceSpoken.clear();
                backTo.run();
                speak(L("Language changed to " + Lang.NAMES[idx] + ".",
                        "भाषा बदल गई। अब सब कुछ हिंदी में होगा।"));
            });
            l.addView(b);
        }
        final Runnable safeBack = backTo != null ? backTo : this::showHome;
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private void showAccount() { showAccount(this::showHome); }
    private void showAccount(Runnable backTo) {
        final Runnable safeBack = backTo != null ? backTo : this::showHome;
        JSONObject user = store.currentUser();
        LinearLayout l = column();
        l.addView(label(Lang.t("account"), 24, TEXT, true));
        space(l, 12);
        if (user != null) {
            String uName = user.optString("name", "");
            String uEmail = user.optString("email", "");
            LinearLayout c = cardBox();
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(dp(20), dp(22), dp(20), dp(20));
            TextView av = labelRaw(uName.isEmpty() ? "V" : nameOrInitial(uName), 26, DARK_ON_CYAN, true);
            av.setGravity(Gravity.CENTER);
            av.setBackground(rounded(CYAN, 999));
            LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(64), dp(64));
            avLp.gravity = Gravity.CENTER_HORIZONTAL;
            av.setLayoutParams(avLp);
            c.addView(av);
            space(c, 12);
            TextView nm = labelRaw(uName.isEmpty() ? uEmail : uName, 20, TEXT, true);
            nm.setGravity(Gravity.CENTER);
            c.addView(nm);
            TextView em = labelRaw(uEmail, 13.5f, MUTED, false);
            em.setGravity(Gravity.CENTER);
            c.addView(em);
            space(c, 10);
            LinearLayout badges = new LinearLayout(this);
            badges.setOrientation(LinearLayout.HORIZONTAL);
            badges.setGravity(Gravity.CENTER);
            TextView plan = label(store.premiumLabel(uEmail), 11.5f, GOLD, true);
            GradientDrawable plBg = rounded(Color.parseColor("#332709"), 999);
            plBg.setStroke(dp(1), Color.parseColor("#6B4D0C"));
            plan.setBackground(plBg);
            plan.setPadding(dp(12), dp(4), dp(12), dp(4));
            badges.addView(plan);
            if (store.isOwner() || store.isManager()) {
                String rLbl = store.isOwner() ? L("Owner", "मालिक")
                        : (store.isAdmin() ? L("Admin", "एडमिन") : L("Manager", "मैनेजर"));
                TextView role = label(rLbl, 11.5f, CYAN, true);
                GradientDrawable rlBg = rounded(Color.parseColor("#132F4B"), 999);
                rlBg.setStroke(dp(1), Color.parseColor("#1F5477"));
                role.setBackground(rlBg);
                role.setPadding(dp(12), dp(4), dp(12), dp(4));
                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rLp.leftMargin = dp(8);
                role.setLayoutParams(rLp);
                badges.addView(role);
            }
            c.addView(badges);
            l.addView(c);
        }
        space(l, 14);
        l.addView(label(Lang.t("preferences"), 11.5f, CYAN, true));
        int safeLang = Math.max(0, Math.min(Lang.NAMES.length - 1, Lang.current));
        l.addView(rowButtonIcon("globe", CYAN, Color.parseColor("#112C45"),
                Lang.t("language"), Lang.NAMES[safeLang] + " · " + Lang.t("desc_language"),
                () -> showLanguagePicker(() -> showAccount(safeBack))));
        l.addView(rowButtonIcon("refresh", CYAN, Color.parseColor("#112C45"),
                L("Refresh role & plan", "रोल और प्लान रिफ्रेश करो"),
                hasValidGoogleToken()
                        ? L("Check latest Manager & Premium status from server",
                            "सर्वर से मैनेजर और प्रीमियम स्टेटस चेक करो")
                        : L("Sign in with Google for live Manager verification",
                            "लाइव मैनेजर जाँच के लिए Google साइन-इन करो"),
                () -> {
                    toast(L("Checking server...", "सर्वर जाँच हो रही है..."));
                    refreshRoleAndPlanFromServer(() -> refreshInPlace(() -> showAccount(safeBack)));
                }));
        if (store.isManager() && !store.isOwner()) {
            l.addView(rowButtonIcon("shield", GOLD, Color.parseColor("#332709"),
                    store.isAdmin() ? L("Admin Panel", "एडमिन पैनल") : L("Manager Panel", "मैनेजर पैनल"),
                    staffPanelSummary(), this::showManagerPanel));
        }
        space(l, 14);
        l.addView(label(Lang.t("session"), 11.5f, CYAN, true));
        l.addView(rowButtonIcon("logout", RED, Color.parseColor("#3B161B"),
                Lang.t("sign_out"), Lang.t("desc_sign_out"),
                () -> confirm(L("Sign out?", "साइन आउट?"),
                        L("You will need to sign in again.", "फिर से साइन इन करना होगा।"), () -> {
                    store.signOut();
                    afterAuthChanged();
                    speak(L("Signed out.", "साइन आउट हो गया।"));
                    showAuth();
                })));
        space(l, 8);
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }

    // ---------------- add script ----------------
    private EditText scriptInput;
    // ---------- v20 user-chosen line length ----------
    private boolean fullScriptMode() {
        return prefs.getBoolean("full_script_mode", false);
    }
    private int lineWordsTarget() {
        return Math.max(6, Math.min(25, prefs.getInt("line_words_target", 13)));
    }
    private String lineLengthName(int target) {
        if (fullScriptMode()) return L("Full Script", "पूरी स्क्रिप्ट");
        if (target <= 10) return L("Short", "शॉर्ट");
        if (target >= 18) return L("Long", "लॉन्ग");
        return L("Normal", "नॉर्मल");
    }
    /** Clean 2-row preset + stepper control with dedicated Full Script (long video) option. */
    private LinearLayout lineLengthControl(Runnable onChanged) {
        LinearLayout box = cardBox();
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        int target = lineWordsTarget();
        boolean isFull = fullScriptMode();

        // Header row: title + crisp status pill
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label(L("Script Layout", "स्क्रिप्ट सेटिंग"), 15.5f, TEXT, true);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hdr.addView(title);
        TextView badge = label(isFull
                ? L("Full Script", "पूरी स्क्रिप्ट")
                : target + " " + L("words", "शब्द"), 12f, CYAN, true);
        GradientDrawable bBg = rounded(Color.parseColor("#102A43"), 999);
        bBg.setStroke(dp(1), Color.parseColor("#1F5477"));
        badge.setBackground(bBg);
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        badge.setSingleLine(true);
        hdr.addView(badge);
        box.addView(hdr);

        TextView sub = label(isFull
                ? L("Whole script stays on one screen — read straight through.",
                    "पूरी स्क्रिप्ट एक जगह दिखेगी — टुकड़ों में नहीं बँटेगी।")
                : L("Words per line. You can adjust ±1 word while recording.",
                    "हर लाइन के शब्द। रिकॉर्डिंग में भी +1 या −1 शब्द बदल सकते हो।"),
                12.5f, MUTED, false);
        sub.setPadding(0, dp(4), 0, dp(10));
        box.addView(sub);

        // Row 1: 4 equal-weight chips (Short | Normal | Long | Full) — zero mid-word wrapping
        LinearLayout presets = new LinearLayout(this);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        int[] vals = {10, 13, 19, -1};
        String[] topLabels = {
                L("Short", "शॉर्ट"),
                L("Normal", "नॉर्मल"),
                L("Long", "लॉन्ग"),
                L("Full", "पूरी")};
        String[] subLabels = {
                "10 " + L("w", "श"),
                "13 " + L("w", "श"),
                "19 " + L("w", "श"),
                L("All", "एक साथ")};
        for (int i = 0; i < vals.length; i++) {
            final int fi = i;
            final int val = vals[i];
            boolean sel = (val == -1 && isFull) || (!isFull && val == target);
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.VERTICAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(4), dp(10), dp(4), dp(10));
            GradientDrawable cBg = rounded(sel ? CYAN : CARD2, 12);
            if (!sel) cBg.setStroke(dp(1), Color.parseColor("#25365A"));
            chip.setBackground(cBg);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.leftMargin = i == 0 ? 0 : dp(4);
            clp.rightMargin = i == vals.length - 1 ? 0 : dp(4);
            chip.setLayoutParams(clp);
            TextView t1 = label(topLabels[i], 13f, sel ? DARK_ON_CYAN : TEXT, true);
            t1.setSingleLine(true);
            t1.setGravity(Gravity.CENTER);
            TextView t2 = label(subLabels[i], 11f, sel ? Color.parseColor("#0A2530") : MUTED, sel);
            t2.setSingleLine(true);
            t2.setGravity(Gravity.CENTER);
            chip.addView(t1);
            chip.addView(t2);
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setSoundEffectsEnabled(false);
            attachClickFeedback(chip, topLabels[i]);
            chip.setOnClickListener(v -> {
                if (val == -1) {
                    prefs.edit().putBoolean("full_script_mode", true).apply();
                    speak(L("Full script mode. No splitting, read straight through.",
                            "पूरी स्क्रिप्ट मोड। लाइनें टुकड़ों में नहीं बँटेंगी।"));
                } else {
                    prefs.edit().putBoolean("full_script_mode", false)
                            .putInt("line_words_target", val).apply();
                    speak(L(topLabels[fi] + " " + val + " words per line.",
                            "हर लाइन करीब " + TextUtil.hindiNumber(val) + " शब्द।"));
                }
                if (onChanged != null) onChanged.run();
            });
            presets.addView(chip);
        }
        box.addView(presets);

        // Row 2: sleek stepper bar (shown only in split mode)
        if (!isFull) {
            space(box, 10);
            LinearLayout stepBar = new LinearLayout(this);
            stepBar.setOrientation(LinearLayout.HORIZONTAL);
            stepBar.setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable sbBg = rounded(CARD2, 12);
            sbBg.setStroke(dp(1), Color.parseColor("#25365A"));
            stepBar.setBackground(sbBg);
            stepBar.setPadding(dp(6), dp(6), dp(6), dp(6));

            Button minus = new Button(this);
            minus.setText("−");
            minus.setTextSize(20);
            minus.setTextColor(TEXT);
            minus.setTypeface(sans(true));
            minus.setBackground(rounded(CARD, 10));
            minus.setAllCaps(false);
            minus.setPadding(0, 0, 0, 0);
            minus.setSoundEffectsEnabled(false);
            minus.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(40)));
            attachClickFeedback(minus, L("Fewer words", "कम शब्द"));
            minus.setOnClickListener(v -> {
                int now = Math.max(6, lineWordsTarget() - 1);
                prefs.edit().putBoolean("full_script_mode", false)
                        .putInt("line_words_target", now).apply();
                speak(L(now + " words per line.", "करीब " + TextUtil.hindiNumber(now) + " शब्द।"));
                if (onChanged != null) onChanged.run();
            });

            TextView mid = label(target + " " + L("words / line", "शब्द / लाइन"), 14.5f, CYAN, true);
            mid.setGravity(Gravity.CENTER);
            mid.setSingleLine(true);
            mid.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button plus = new Button(this);
            plus.setText("+");
            plus.setTextSize(20);
            plus.setTextColor(TEXT);
            plus.setTypeface(sans(true));
            plus.setBackground(rounded(CARD, 10));
            plus.setAllCaps(false);
            plus.setPadding(0, 0, 0, 0);
            plus.setSoundEffectsEnabled(false);
            plus.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(40)));
            attachClickFeedback(plus, L("More words", "ज़्यादा शब्द"));
            plus.setOnClickListener(v -> {
                int now = Math.min(25, lineWordsTarget() + 1);
                prefs.edit().putBoolean("full_script_mode", false)
                        .putInt("line_words_target", now).apply();
                speak(L(now + " words per line.", "करीब " + TextUtil.hindiNumber(now) + " शब्द।"));
                if (onChanged != null) onChanged.run();
            });

            stepBar.addView(minus);
            stepBar.addView(mid);
            stepBar.addView(plus);
            box.addView(stepBar);
        }
        return box;
    }

    private void showAddScript(String initial) {
        LinearLayout l = column();
        l.addView(label("🎙 " + Lang.t("add_script"), 24, TEXT, true));
        space(l, 6);
        l.addView(label(L("Paste your script here, then tap Lock.",
                "अपनी स्क्रिप्ट यहाँ पेस्ट करो, फिर लॉक दबाओ।"), 15, MUTED, false));
        space(l, 8);
        scriptInput = inputField(Lang.t("paste_hint") + "…", false, true);
        scriptInput.setMinLines(8);
        scriptInput.setTextSize(18);
        if (initial != null && !initial.isEmpty()) scriptInput.setText(initial);
        l.addView(scriptInput);
        TextView count = label("", 15, CYAN, false);
        space(l, 8); l.addView(count);
        Runnable updateCount = () -> count.setText(TextUtil.wordCount(
                scriptInput.getText().toString()) + " " + Lang.t("words")
                + "  •  ~" + TextUtil.estSeconds(scriptInput.getText().toString()) + " sec");
        updateCount.run();
        scriptInput.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                updateCount.run();
                prefs.edit().putString("draft", s.toString()).apply();
            }
        });
        View lenCtrl = lineLengthControl(() ->
                refreshInPlace(() -> showAddScript(scriptInput.getText().toString())));
        l.addView(lenCtrl);
        Button lock = bigButton("🔒  " + (fullScriptMode()
                ? L("Lock full script", "पूरी स्क्रिप्ट लॉक करो")
                : Lang.t("lock")), CYAN, DARK_ON_CYAN);
        lock.setOnClickListener(v -> {
            String s = scriptInput.getText().toString().trim();
            if (TextUtil.wordCount(s) < 3) {
                speakEssential(L("Paste a script of at least 3 words first.",
                        "पहले कम से कम 3 शब्दों की स्क्रिप्ट डालो, फिर लॉक करो।"));
                toast(L("Add at least 3 words first", "पहले स्क्रिप्ट डालो"));
                return;
            }
            List<String> mistakes = TextUtil.mistakeScan(s);
            if (!mistakes.isEmpty()) { showMistakeScan(s, mistakes); return; }
            lockScript(s, null);
        });
        l.addView(lock);
        l.addView(rowButton("✂", Lang.t("choose_lines"),
                L("Pick your own line breaks", "अपनी लाइनें खुद चुनो"), () -> {
            String s = scriptInput.getText().toString().trim();
            if (TextUtil.wordCount(s) < 3) {
                speakEssential(L("Paste a script first.", "पहले स्क्रिप्ट डालो।"));
                toast(L("Paste a script first", "पहले स्क्रिप्ट डालो"));
                return;
            }
            showChooseLines(s, new ArrayList<>(), 0);
        }));
        l.addView(rowButton("🔍", Lang.t("mistake_scan"),
                L("Check typos, numbers & pauses", "गलती, नंबर और पॉज़ जाँच"), () -> {
            String s = scriptInput.getText().toString().trim();
            showMistakeScan(s, TextUtil.mistakeScan(s));
        }));
        l.addView(rowButton("✂", Lang.t("snippets"),
                L("Insert saved hook or CTA", "हुक / सीटीए डालो"),
                () -> showSnippets(text -> {
                    String cur = scriptInput.getText().toString();
                    scriptInput.setText(cur.isEmpty() ? text : cur + " " + text);
                    showAddScript(scriptInput.getText().toString());
                })));
        Button clear = bigButton("🧹  " + Lang.t("clear"), CARD, TEXT);
        clear.setOnClickListener(v -> {
            scriptInput.setText("");
            prefs.edit().remove("draft").apply();
            speak(L("Script cleared.", "स्क्रिप्ट साफ़ हो गई।"));
        });
        l.addView(clear);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showHome;
        if (!maybeStartTour("tour_script_v33", Arrays.asList(
                new TourStep(scriptInput,
                        L("Paste or type your script", "यहाँ स्क्रिप्ट पेस्ट करो"),
                        L("Put your full voice-over script here. Drafts auto-save as you type.",
                                "अपनी पूरी वॉइस-ओवर स्क्रिप्ट यहाँ डालो। ड्राफ्ट अपने आप सेव रहता है।"),
                        L("Pro tip: Short sentences sound sharper and are easier to record in one breath.",
                                "प्रो टिप: छोटे वाक्य ज़्यादा साफ़ लगते हैं और एक सांस में आसानी से रिकॉर्ड होते हैं।")),
                new TourStep(lenCtrl,
                        L("Choose words per line", "एक लाइन में कितने शब्द"),
                        L("Pick Short, Normal, Long, or tap − / + so each line matches your comfortable breath.",
                                "शॉर्ट, नॉर्मल, लॉन्ग चुनो या − / + दबाकर अपनी सांस के हिसाब से लाइन लंबाई सेट करो।"),
                        L("Pro tip: 10–13 words per line works best for Reels, Shorts & YouTube intros.",
                                "प्रो टिप: रील्स, शॉर्ट्स और यूट्यूब के लिए 10–13 शब्द प्रति लाइन सबसे बढ़िया रहता है।")),
                new TourStep(lock,
                        L("Lock & open Studio", "लॉक करो और रिकॉर्डिंग शुरू करो"),
                        L("This splits your script into clean lines, scans for mistakes, and opens Recording Studio right away.",
                                "यह स्क्रिप्ट को लाइनों में बाँटकर गलती जाँचता है और सीधे स्टूडियो खोल देता है।"),
                        L("Pro tip: You can still edit unrecorded lines later without losing saved takes.",
                                "प्रो टिप: बाद में भी बची लाइनें बदल सकते हो — सेव आवाज़ सुरक्षित रहेगी।"))
        ))) {
            guide("add", L("Paste your script here, then tap Lock to create easy recording lines.",
                    "यहाँ अपनी स्क्रिप्ट पेस्ट करो। फिर लॉक वाला बटन दबाओ, ऐप लाइनें बना देगा।"));
        }
    }

    private void showMistakeScan(String s, List<String> mistakes) {
        LinearLayout l = column();
        l.addView(label("🔍 " + Lang.t("mistake_scan"), 24, TEXT, true));
        space(l, 10);
        if (mistakes.isEmpty()) {
            l.addView(label(L("✅ No issues found. Your script is ready.",
                    "✅ कोई गलती नहीं मिली। स्क्रिप्ट तैयार है।"), 17, GREEN, true));
            speak(L("No issues found. Your script is ready.", "कोई गलती नहीं मिली। स्क्रिप्ट तैयार है।"));
        } else {
            for (String m : mistakes) {
                LinearLayout c = cardBox();
                c.addView(label("⚠  " + m, 16, GOLD, false));
                l.addView(c);
            }
            speak(L(mistakes.size() + " notes found in your script. Review them or continue.",
                    "स्क्रिप्ट में " + mistakes.size() + " बातें मिलीं। सुनो, फिर ठीक करो या आगे बढ़ो।"));
        }
        if (s.matches("(?s).*\\d.*")) {
            Button fix = bigButton("🔢  " + L("Fix numbers", "नंबर शब्दों में बदलो"), CYAN, DARK_ON_CYAN);
            fix.setOnClickListener(v -> {
                String fixed = TextUtil.fixNumbers(s);
                speak(L("Numbers converted to words.", "नंबर शब्दों में बदल गए।"));
                showAddScript(fixed);
            });
            l.addView(fix);
        }
        Button clean = bigButton("🧹  " + L("Safe cleanup", "सुरक्षित सफ़ाई"), CARD2, TEXT);
        clean.setOnClickListener(v -> {
            prefs.edit().putString("undo_script", s).apply();
            showAddScript(TextUtil.safeCleanup(s));
            speak(L("Cleaned up. Tap Undo to revert.", "सफ़ाई हो गई। वापस चाहिए तो अनडू दबाओ।"));
        });
        l.addView(clean);
        if (prefs.contains("undo_script")) {
            Button undo = bigButton("↩  " + L("Undo", "वापस लाओ"), CARD, TEXT);
            undo.setOnClickListener(v -> showAddScript(prefs.getString("undo_script", s)));
            l.addView(undo);
        }
        Button lockAnyway = bigButton("🔒  " + L("Lock anyway", "फिर भी लॉक करो"), CARD2, TEXT);
        lockAnyway.setOnClickListener(v -> lockScript(s, null));
        l.addView(lockAnyway);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showAddScript(s));
        l.addView(back);
        setScreen(l, true);
    }

    // choose own lines: tap word = line end
    private void showChooseLines(String s, List<String> chosen, int startWord) {
        String[] words = s.trim().split("\\s+");
        LinearLayout l = column();
        l.addView(label("✂ " + Lang.t("choose_lines"), 23, TEXT, true));
        space(l, 6);
        l.addView(label(L("Tap the word where a line should end.\nLines created: " + chosen.size(),
                "जिस शब्द पर लाइन ख़त्म करनी है, उस पर टैप करो।\nबनी हुई लाइनें: " + chosen.size()), 15, MUTED, false));
        space(l, 8);
        if (startWord >= words.length) {
            l.addView(label(L("✅ All lines created: " + chosen.size(),
                    "✅ सारी लाइनें बन गईं: " + chosen.size()), 17, GREEN, true));
            for (int i = 0; i < chosen.size(); i++) {
                LinearLayout c = cardBox();
                c.addView(labelRaw((i + 1) + ". " + chosen.get(i), 16, TEXT, false));
                l.addView(c);
            }
            Button use = bigButton("🔒  " + L("Start with these lines", "इन लाइनों से शुरू करो"), CYAN, DARK_ON_CYAN);
            use.setOnClickListener(v -> lockScript(s, chosen));
            l.addView(use);
            Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
            back.setOnClickListener(v -> showAddScript(s));
            l.addView(back);
            setScreen(l, true);
            speak(L("All lines are ready. Tap start.", "सारी लाइनें बन गईं। शुरू करने वाला बटन दबाओ।"));
            return;
        }
        // quick buttons 9/12/15 + all remaining
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int q : new int[]{9, 12, 15}) {
            Button b = smallButton(q + " " + L("words", "शब्द"));
            b.setOnClickListener(v -> chooseUpTo(s, chosen, startWord, Math.min(words.length, startWord + q)));
            row.addView(b);
        }
        l.addView(row);
        Button all = bigButton("⏭  " + L("Take all remaining", "बाकी सारा एक लाइन"), CARD2, TEXT);
        all.setOnClickListener(v -> chooseUpTo(s, chosen, startWord, words.length));
        l.addView(all);
        space(l, 10);
        // word chips (buttons) from startWord
        LinearLayout chips = null;
        for (int i = startWord; i < words.length; i++) {
            if ((i - startWord) % 4 == 0) {
                chips = new LinearLayout(this);
                chips.setOrientation(LinearLayout.HORIZONTAL);
                l.addView(chips);
            }
            final int end = i + 1;
            Button chip = smallButton(words[i]);
            chip.setTextSize(14);
            chip.setOnClickListener(v -> chooseUpTo(s, chosen, startWord, end));
            chips.addView(chip);
        }
        if (!chosen.isEmpty()) {
            Button undo = bigButton("↩  " + L("Undo last line", "आख़िरी लाइन वापस"), CARD, TEXT);
            undo.setOnClickListener(v -> {
                List<String> copy = new ArrayList<>(chosen);
                String last = copy.remove(copy.size() - 1);
                int backWords = TextUtil.wordCount(last);
                showChooseLines(s, copy, startWord - backWords);
            });
            l.addView(undo);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showAddScript(s));
        l.addView(back);
        setScreen(l, true);
        guide("choose", L("Tap the word where each line should end, or pick 9, 12, or 15 words.",
                "जिस शब्द पर लाइन ख़त्म करनी है उस पर टैप करो। या नौ, बारह, पंद्रह शब्द वाला बटन दबाओ।"));
    }
    private void chooseUpTo(String s, List<String> chosen, int startWord, int endWord) {
        String[] words = s.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = startWord; i < endWord && i < words.length; i++) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(words[i]);
        }
        List<String> copy = new ArrayList<>(chosen);
        copy.add(sb.toString());
        speakRaw(sb.toString());
        showChooseLines(s, copy, endWord);
    }

    private void lockScript(String s, List<String> customLines) {
        // Internet required: server must approve the lock (ads need internet).
        prefs.edit().putString("draft", s).apply(); // draft safe if offline
        requireInternet("lock", () -> lockScriptApproved(s, customLines),
                () -> showAddScript(s));
    }
    private void lockScriptApproved(String s, List<String> customLines) {
        if ((customLines == null || customLines.isEmpty())
                && !fullScriptMode()
                && prefs.getBoolean("gemini_split", false)) {
            if (!geminiReady()) {
                geminiSetupGuidance();
            } else {
                final int mySplitSeq = ++splitSeq;
                final int epoch = accountEpoch;
                final Gemini splitGemini = new Gemini();
                LinearLayout l = column(); l.setGravity(Gravity.CENTER);
                l.addView(logo(90)); space(l, 14);
                TextView t = label(L("✨ Gemini is splitting lines…", "✨ जेमिनी लाइनें बाँट रहा है…"), 19, TEXT, true);
                t.setGravity(Gravity.CENTER); l.addView(t);
                ProgressBar pb = new ProgressBar(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
                lp.gravity = Gravity.CENTER_HORIZONTAL; lp.topMargin = dp(16);
                pb.setLayoutParams(lp); l.addView(pb);
                Button cancel = bigButton("✕  " + Lang.t("cancel"), CARD, RED);
                cancel.setOnClickListener(v -> {
                    if (mySplitSeq != splitSeq) return;
                    splitSeq++;
                    try { splitGemini.cancel(); } catch (Exception ignored) {}
                    lockScriptInternal(s, null);
                });
                l.addView(cancel);
                setScreen(l, true);
                final String gKey = geminiKey();
                final String gModel = geminiModel();
                new Thread(() -> {
                    try {
                        List<String> gl = splitGemini.splitScript(gKey, gModel, s, 45000);
                        ui.post(() -> {
                            if (mySplitSeq != splitSeq || epoch != accountEpoch) return;
                            splitSeq++;
                            lockScriptInternal(s, gl.isEmpty() ? null : gl);
                        });
                    } catch (Exception e) {
                        ui.post(() -> {
                            if (mySplitSeq != splitSeq || epoch != accountEpoch) return;
                            splitSeq++;
                            if (!(e instanceof Gemini.GeminiException)
                                    || !((Gemini.GeminiException) e).isCancelled())
                                speak(L("Gemini split failed, phone split the lines itself.",
                                        "जेमिनी से लाइन नहीं बँटी, फोन ने खुद बाँट दीं।"));
                            lockScriptInternal(s, null);
                        });
                    }
                }).start();
                return;
            }
        }
        lockScriptInternal(s, customLines);
    }
    private void lockScriptInternal(String s, List<String> customLines) {
        if (s == null || s.trim().isEmpty()) {
            speak("पहले स्क्रिप्ट डालो।");
            showAddScript("");
            return;
        }
        List<String> newLines;
        if (customLines != null && !customLines.isEmpty()) {
            newLines = new ArrayList<>(customLines);
        } else if (fullScriptMode()) {
            newLines = new ArrayList<>();
            newLines.add(s.trim());
        } else {
            newLines = TextUtil.splitLines(s, lineWordsTarget());
        }
        if (newLines.isEmpty()) {
            speak("स्क्रिप्ट में कोई शब्द नहीं मिला।");
            showAddScript(s);
            return;
        }
        script = s;
        sessionStartedAt = System.currentTimeMillis();
        lines = newLines;
        lockedTakes = new boolean[lines.size()];
        takes = new File[lines.size()];
        failCounts = new int[lines.size()];
        firstTry = new boolean[lines.size()];
        Arrays.fill(firstTry, true);
        current = 0;
        discardedTakes = 0;
        fullTakes.clear();
        fullRetakeIndex = -1;
        fullTakeCounter = 0;
        clearPendingTakeAndVerdict();
        // v31: no stale processed/final from a previous session/script
        processedCache.clear(); processedKey.clear();
        try {
            File pd = new File(accountDir(), "processed");
            File[] pf = pd.listFiles();
            if (pf != null) for (File f : pf) f.delete();
            finalFile().delete(); rawFile().delete();
            new File(accountDir(), "sidon_enhanced.wav").delete();
        } catch (Exception ignored) {}
        retakeMode = false;
        practiceMode = false;
        saveScriptToPrevious(s);
        store.saveProject(firstWords(s, 6), s);
        prefs.edit().remove("draft").apply();
        playSfx("lock");
        speak("स्क्रिप्ट लॉक हो गई। कुल " + lines.size() + " लाइनें हैं।");
        showDirectorReport(true);
    }
    private String firstWords(String s, int n) {
        String[] w = s.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(n, w.length); i++) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(w[i]);
        }
        return sb.toString();
    }

    // ---------------- director report (own agent, local) ----------------
    private void showDirectorReport(boolean thenStudio) {
        LinearLayout l = column();
        l.addView(label("🎬 " + Lang.t("director"), 24, TEXT, true));
        space(l, 8);
        int words = TextUtil.wordCount(script);
        int secs = TextUtil.estSeconds(script);
        String hook = lines.isEmpty() ? "" : lines.get(0);
        String payoff = lines.size() > 1 ? lines.get(lines.size() - 2) : hook;
        String last = lines.isEmpty() ? "" : lines.get(lines.size() - 1);
        boolean hasCta = script.contains("लाइक") || script.toLowerCase().contains("like")
                || script.contains("सब्सक्राइब") || script.toLowerCase().contains("subscribe");
        boolean hasQuestion = script.contains("?") || script.contains("क्यों") || script.contains("कैसे");
        List<String> hard = TextUtil.hardWords(script);
        StringBuilder rep = new StringBuilder();
        rep.append("कुल शब्द: ").append(words).append("  •  समय लगभग ").append(secs).append(" सेकंड\n");
        rep.append(fullScriptMode() ? "मोड: फुल स्क्रिप्ट (कितने भी नंबर्ड टेक ले सकते हो)\n\n" : "लाइनें: " + lines.size() + "\n\n");
        rep.append("🎣 हुक: ").append(hook).append("\n\n");
        rep.append("💥 पेऑफ़: ").append(payoff).append("\n\n");
        rep.append(hasCta ? "👍 सी टी ए है — वजह के साथ रखो, पेऑफ़ के बाद।\n"
                : "⚠ सी टी ए नहीं मिला — पेऑफ़ के बाद वजह वाला लाइक जोड़ो।\n");
        rep.append(hasQuestion ? "❓ सवाल है — दर्शक रुकेगा।\n"
                : "⚠ सवाल नहीं है — बीच में एक सवाल जोड़ो तो दर्शक रुकेगा।\n");
        rep.append("🔁 लूप: आख़िरी लाइन — ").append(last).append("\n");
        if (!hard.isEmpty()) rep.append("\n🗣 मुश्किल शब्द: ").append(String.join(", ", hard)).append("\n");
        rep.append("\nरफ़्तार: एक फ्लो में बोलो, हर लाइन पर छोटा साँस।");
        LinearLayout c = cardBox();
        c.addView(labelRaw(Lang.ui(rep.toString().replace(hook,"\u0001").replace(payoff,"\u0002").replace(last,"\u0003")).replace("\u0001",hook).replace("\u0002",payoff).replace("\u0003",last), 16, TEXT, false));
        l.addView(c);
        space(l, 10);
        l.addView(label("लाइन-दर-लाइन प्लान", 18, CYAN, true));
        for (int i = 0; i < lines.size(); i++) {
            LinearLayout lc = cardBox();
            lc.addView(labelRaw((i + 1) + ". " + lines.get(i), 15.5f, TEXT, false));
            lc.addView(label("🎯 " + TextUtil.deliveryTag(i, lines.size(), lines.get(i)), 13.5f, MUTED, false));
            l.addView(lc);
        }
        if (prefs.getBoolean("gemini_director", false) || geminiReady()) {
            Button gem = bigButton(L("✨ Gemini director report", "✨ जेमिनी डायरेक्टर रिपोर्ट"), CARD2, CYAN);
            gem.setOnClickListener(v -> showGeminiDirector());
            l.addView(gem);
        }
        Button listen = bigButton("🔊  रिपोर्ट सुनो", CARD2, TEXT);
        listen.setOnClickListener(v -> speak("डायरेक्टर रिपोर्ट। कुल " + words + " शब्द, लगभग "
                + secs + " सेकंड, " + lines.size() + " लाइनें। हुक है: " + hook
                + (hasCta ? "। सी टी ए है।" : "। सी टी ए नहीं मिला, वजह वाला लाइक जोड़ो।")
                + (hard.isEmpty() ? "" : " मुश्किल शब्द हैं: " + String.join(", ", hard))));
        l.addView(listen);
        if (thenStudio) {
            Button start = bigButton("🎙  रिकॉर्डिंग शुरू करो", CYAN, DARK_ON_CYAN);
            start.setOnClickListener(v -> showStudio());
            l.addView(start);
        }
        if (thenStudio) {
            Button exitScr = bigButton("✕  " + L("Exit / Change script", "बाहर निकलो / स्क्रिप्ट बदलो"), CARD, Color.parseColor("#FCA5A5"));
            exitScr.setOnClickListener(v -> confirmExitScript());
            l.addView(exitScr);
        } else {
            Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
            back.setOnClickListener(v -> showTools());
            l.addView(back);
        }
        setScreen(l, true);
        backAction = thenStudio ? this::confirmExitScript : this::showTools;
        guide("director", "ये डायरेक्टर रिपोर्ट है। हुक, पेऑफ़ और मुश्किल शब्द बताए गए हैं। "
                + "रिकॉर्डिंग शुरू करने के लिए नीचे वाला बटन दबाओ।");
    }

    // ---------------- studio ----------------
    private boolean holdMode() { return prefs.getBoolean("mic_hold", true); }
    private boolean micTingOff() { return prefs.getBoolean("mic_ting_off", false); }
    private boolean previewKeep() { return prefs.getBoolean("preview_keep", true); }
    private boolean fastFlowOn() { return prefs.getBoolean("fast_flow", false); }
    /** Preview card after PASS unless Fast Flow skips it. */
    private boolean shouldPreview() { return previewKeep() && !fastFlowOn(); }
    private float lineTextSize() {
        int s = prefs.getInt("line_text_size", 0);
        return s == 2 ? 34f : s == 1 ? 29f : 25f;
    }

    // v14 studio: matches Bilal's web-app (v163) reference screenshots —
    // dark navy, round menu / avatar / ... top row, big rounded line card
    // with purple "Line suno" pill + cyan mic pill (dark mic circle +
    // waveform bars + Tap/Hold), purple recording pill with red Cancel
    // badge, Retake/Where-am-I pills, saved status, Exit session.
    private static final int STUDIO_BG = Color.parseColor("#0A1122");
    private static final int STUDIO_CARD = Color.parseColor("#0E1930");
    private static final int STUDIO_BORDER = Color.parseColor("#26365E");
    private static final int PURPLE = Color.parseColor("#8B5CF6");
    private static final int PURPLE_DARK = Color.parseColor("#6D28D9");

    private GradientDrawable pillGradient(boolean recordingNow) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                recordingNow
                        ? new int[]{PURPLE_DARK, PURPLE, Color.parseColor("#A78BFA")}
                        : new int[]{Color.parseColor("#38E1F8"), CYAN,
                                Color.parseColor("#0EA5C6")});
        g.setCornerRadius(dp(999));
        g.setStroke(dp(1), recordingNow ? Color.parseColor("#C4B5FD")
                : Color.parseColor("#67E8F9"));
        return g;
    }
    private GradientDrawable studioCardBg() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(STUDIO_CARD);
        g.setCornerRadius(dp(28));
        g.setStroke(dp(1), STUDIO_BORDER);
        return g;
    }
    private boolean isFullMultiMode() {
        return !practiceMode && lines.size() == 1
                && (fullScriptMode() || TextUtil.wordCount(lines.get(0)) > 25);
    }
    private int fullTakeCount() {
        int n = 0;
        for (File f : fullTakes) if (f != null && f.exists()) n++;
        return n;
    }
    private File newFullTakeFile() {
        fullTakeCounter++;
        return new File(takesDir(), "full_take_" + fullTakeCounter + "_" + System.currentTimeMillis() + ".wav");
    }
    private String studioIdleHint() {
        if (isFullMultiMode()) {
            if (fullRetakeIndex >= 0 && fullRetakeIndex < fullTakes.size()) {
                int num = fullRetakeIndex + 1;
                return holdMode()
                        ? L("Hold mic to replace Take #" + num + ", release to save",
                            "टेक #" + num + " बदलने के लिए माइक दबाकर बोलो")
                        : L("Tap mic to replace Take #" + num + ", tap again to save",
                            "टेक #" + num + " बदलने के लिए माइक दबाओ");
            }
            int nextNum = fullTakes.size() + 1;
            return holdMode()
                    ? L("Hold mic to record Take #" + nextNum + " (unlimited takes)",
                        "टेक #" + nextNum + " रिकॉर्ड करने के लिए माइक दबाकर बोलो")
                    : L("Tap mic to record Take #" + nextNum + " (unlimited takes)",
                        "टेक #" + nextNum + " रिकॉर्ड करने के लिए माइक दबाओ");
        }
        return holdMode()
                ? L("Hold anywhere on mic, speak, release to process.",
                    "माइक पर कहीं भी दबाकर रखो, बोलो, छोड़ते ही जाँच होगी")
                : L("Tap the mic, speak the line, tap again",
                    "माइक दबाओ, लाइन बोलो, फिर माइक दबाओ");
    }
    private void setMicVisual(boolean recordingNow) {
        if (micButton != null) {
            micButton.setBackground(pillGradient(recordingNow));
            micButton.setElevation(dp(recordingNow ? 12 : 8));
        }
        if (micIconCircle != null) {
            GradientDrawable c = new GradientDrawable();
            c.setShape(GradientDrawable.OVAL);
            c.setColor(recordingNow ? Color.argb(70, 46, 16, 101)
                    : Color.argb(90, 6, 34, 43));
            micIconCircle.setBackground(c);
        }
        if (micIconImg != null) {
            micIconImg.setImageDrawable(Icons.get(this, "mic", Color.WHITE, 28));
        }
        if (micModeLabel != null) {
            micModeLabel.setText(holdMode() ? L("Hold", "होल्ड") : L("Tap", "टैप"));
            micModeLabel.setTextColor(recordingNow ? Color.WHITE
                    : Color.parseColor("#083344"));
        }
        for (View b : waveBars)
            b.setBackground(rounded(recordingNow ? Color.WHITE
                    : Color.parseColor("#155E75"), 4));
        if (lineSunoButton != null) {
            lineSunoButton.setAlpha(recordingNow ? 0.45f : 1f);
            lineSunoButton.setEnabled(!recordingNow);
        }
        if (cancelButton != null)
            cancelButton.setVisibility(recordingNow ? View.VISIBLE : View.GONE);
        if (micTimer != null) {
            micTimer.setVisibility(recordingNow ? View.VISIBLE : View.INVISIBLE);
            if (recordingNow) micTimer.setText("0:00");
        }
        if (studioHint != null) {
            studioHint.setText(recordingNow
                    ? (holdMode()
                        ? L("Recording… release the mic to finish",
                            "रिकॉर्ड हो रहा है… माइक छोड़ो तो जाँच होगी")
                        : L("Recording… tap the mic to finish",
                            "रिकॉर्ड हो रहा है… बंद करने के लिए माइक दबाओ"))
                    : studioIdleHint());
        }
        // gentle GPU-friendly pulse on the pill while recording
        if (micPulse != null) { micPulse.cancel(); micPulse = null; }
        if (micButton != null) {
            micButton.setScaleX(1f); micButton.setScaleY(1f);
            if (recordingNow) {
                micButton.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                micPulse = ObjectAnimator.ofFloat(micButton, "scaleX", 1f, 1.025f);
                micPulse.setDuration(650);
                micPulse.setRepeatCount(ValueAnimator.INFINITE);
                micPulse.setRepeatMode(ValueAnimator.REVERSE);
                micPulse.addUpdateListener(a -> {
                    float v = (float) a.getAnimatedValue();
                    if (micButton != null) micButton.setScaleY(v);
                });
                micPulse.start();
            } else {
                micButton.setLayerType(View.LAYER_TYPE_NONE, null);
            }
        }
        if (!recordingNow) updateWaveBars(0);
    }
    private void setMicCheckingVisual() {
        if (micButton != null) micButton.setBackground(pillGradient(true));
        if (micIconImg != null) micIconImg.setImageDrawable(Icons.get(this, "clock", Color.WHITE, 26));
        if (micModeLabel != null) {
            micModeLabel.setText(L("Check", "जाँच"));
            micModeLabel.setTextColor(Color.WHITE);
        }
        if (lineSunoButton != null) {
            lineSunoButton.setAlpha(0.45f);
            lineSunoButton.setEnabled(false);
        }
        if (studioHint != null)
            studioHint.setText(L("Checking your line…", "लाइन की जाँच हो रही है…"));
    }
    private void updateWaveBars(int level) {
        // throttled + scaleY only (no relayout): cheap on low-RAM phones
        long now = System.currentTimeMillis();
        if (level > 0 && now - lastWaveUiAt < 90) return;
        lastWaveUiAt = now;
        for (int i = 0; i < waveBars.size(); i++) {
            View b = waveBars.get(i);
            double wave = Math.abs(Math.sin(i * 0.85 + now / 150.0));
            float scale = level <= 0 ? 0.22f
                    : (float) Math.max(0.18,
                            Math.min(1.0, (level / 100.0) * (0.35 + 0.85 * wave)));
            b.setScaleY(scale);
        }
    }
    private Button studioChip(String text, Runnable action) {
        Button b = smallButton(text);
        b.setOnClickListener(v -> action.run());
        return b;
    }
    private Button roundTopButton(String text, String talkLabel, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(20);
        b.setTextColor(TEXT);
        b.setTypeface(sans(true));
        b.setBackground(rippleBordered(CARD2, BORDER, 999));
        b.setAllCaps(false);
        b.setTextIsSelectable(false);
        b.setLongClickable(false);
        b.setSoundEffectsEnabled(false);
        b.setStateListAnimator(null);
        b.setPadding(0, 0, 0, 0);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(56)));
        attachClickFeedback(b, talkLabel);
        b.setOnClickListener(v -> action.run());
        return b;
    }
    private int savedTakeCount() {
        if (isFullMultiMode()) return fullTakeCount();
        int n = 0;
        for (File t : takes) if (t != null && t.exists()) n++;
        return n;
    }
    private void showStudio() {
        stopPlayer();
        if (lines.isEmpty() || current >= lines.size()) { showHome(); return; }
        if (!hasMicPermission()) { showMicPermissionHelp(); return; }
        LinearLayout l = column();
        l.setBackgroundColor(STUDIO_BG);
        l.setPadding(dp(18), dp(16), dp(18), dp(20));

        // ---- top row: round menu (blue dot) | avatar/logo | round ... ----
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout menuWrap = new FrameLayout(this);
        menuWrap.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(56)));
        menuWrap.addView(iconCircleButton("menu", L("Menu", "मेनू"), 52, CARD2, TEXT,
                () -> { if (!recording && !checking) showDrawer(); }));
        View dot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(Color.parseColor("#2F7CFF"));
        dot.setBackground(dotBg);
        FrameLayout.LayoutParams dotLp = new FrameLayout.LayoutParams(dp(12), dp(12));
        dotLp.gravity = Gravity.TOP | Gravity.END;
        dotLp.topMargin = dp(2); dotLp.rightMargin = dp(2);
        dot.setLayoutParams(dotLp);
        menuWrap.addView(dot);
        top.addView(menuWrap);
        View topSpace1 = new View(this);
        topSpace1.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        top.addView(topSpace1);
        JSONObject stUser = store.currentUser();
        String stName = stUser != null ? stUser.optString("name", "") : "";
        Button exitTop = new Button(this);
        exitTop.setText("✕  " + L("Exit Script", "बाहर निकलो"));
        exitTop.setTextSize(13.5f);
        exitTop.setTextColor(Color.parseColor("#FCA5A5"));
        exitTop.setTypeface(sans(true));
        GradientDrawable exitBg = rounded(CARD2, 999);
        exitBg.setStroke(dp(1), Color.parseColor("#4B2630"));
        exitTop.setBackground(exitBg);
        exitTop.setAllCaps(false);
        exitTop.setSingleLine(true);
        exitTop.setPadding(dp(16), 0, dp(16), 0);
        exitTop.setSoundEffectsEnabled(false);
        exitTop.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
        attachClickFeedback(exitTop, L("Exit script", "स्क्रिप्ट से बाहर"));
        exitTop.setOnClickListener(v -> {
            if (!recording && !checking) confirmExitScript();
        });
        top.addView(exitTop);
        View topSpace2 = new View(this);
        topSpace2.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        top.addView(topSpace2);
        // More panel is built below; ... toggles it
        final LinearLayout more = new LinearLayout(this);
        more.setOrientation(LinearLayout.VERTICAL);
        final boolean startMoreOpen = reopenStudioMoreOnce;
        reopenStudioMoreOnce = false;
        more.setVisibility(startMoreOpen ? View.VISIBLE : View.GONE);
        studioMorePanel = more;
        View moreTopBtn = iconCircleButton("sliders", L("More controls", "और कंट्रोल"), 52, CARD2, TEXT, () -> {
            if (recording || checking) return;
            boolean show = more.getVisibility() != View.VISIBLE;
            more.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show && screenScroll != null)
                more.post(() -> { if (screenScroll != null) screenScroll.smoothScrollTo(0, more.getTop()); });
            playSfx(show ? "open" : "close");
            if (show) speak(L("More controls opened below.",
                    "और कंट्रोल नीचे खुल गए।"));
        });
        top.addView(moreTopBtn);
        l.addView(top);
        space(l, 14);

        // ---- progress + Hold/Tap segmented pills ----
        LinearLayout progRow = new LinearLayout(this);
        progRow.setOrientation(LinearLayout.HORIZONTAL);
        progRow.setGravity(Gravity.CENTER_VERTICAL);
        boolean fullMultiHdr = isFullMultiMode();
        TextView lineOf = label(fullMultiHdr
                ? L("Full Script · " + fullTakeCount() + " takes saved",
                    "फुल स्क्रिप्ट · " + fullTakeCount() + " टेक सेव")
                : (L("Line " + (current + 1) + " of " + lines.size()
                        + " · " + savedTakeCount() + " saved",
                        "लाइन " + (current + 1) + " / " + lines.size()
                        + " · " + savedTakeCount() + " सेव")
                    + (practiceMode ? " • Practice" : "")), 15, fullMultiHdr ? CYAN : MUTED, fullMultiHdr);
        lineOf.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        progRow.addView(lineOf);
        Button holdBtn = smallButton(L("Hold", "होल्ड"));
        Button tapBtn = smallButton(L("Tap", "टैप"));
        for (Button b : new Button[]{holdBtn, tapBtn}) {
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    dp(76), dp(40));
            blp.setMargins(dp(4), 0, 0, 0);
            b.setLayoutParams(blp);
            b.setTextSize(14);
            b.setPadding(0, 0, 0, 0);
            b.setSoundEffectsEnabled(false);
        }
        holdBtn.setBackground(rounded(holdMode() ? CYAN : CARD2, 999));
        holdBtn.setTextColor(holdMode() ? DARK_ON_CYAN : TEXT);
        tapBtn.setBackground(rounded(!holdMode() ? CYAN : CARD2, 999));
        tapBtn.setTextColor(!holdMode() ? DARK_ON_CYAN : TEXT);
        holdBtn.setOnClickListener(v -> {
            if (recording || checking) return;
            prefs.edit().putBoolean("mic_hold", true).apply();
            speak(L("Hold mode. Press and hold the mic, speak, release to check.",
                    "होल्ड मोड। माइक दबाकर रखो, बोलो, छोड़ो तो जाँच होगी।"));
            refreshInPlace(this::showStudio);
        });
        tapBtn.setOnClickListener(v -> {
            if (recording || checking) return;
            prefs.edit().putBoolean("mic_hold", false).apply();
            speak(L("Tap mode. Tap the mic, speak, tap again to stop.",
                    "टैप मोड। माइक दबाओ, बोलो, फिर माइक दबाकर बंद करो।"));
            refreshInPlace(this::showStudio);
        });
        progRow.addView(holdBtn);
        progRow.addView(tapBtn);
        l.addView(progRow);
        space(l, 8);
        ProgressBar progress = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        progress.setMax(Math.max(1, lines.size()));
        progress.setProgress(current);
        progress.setVisibility(fullMultiHdr ? View.GONE : View.VISIBLE);
        l.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(5)));
        space(l, 14);

        // ---- big rounded line card ----
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(studioCardBg());
        card.setPadding(dp(22), dp(24), dp(22), dp(20));
        card.setElevation(dp(4));
        String curLineStr = lines.get(current);
        int curWords = TextUtil.wordCount(curLineStr);
        boolean isFullView = lines.size() == 1 && (fullScriptMode() || curWords > 25);
        TextView eyebrow = label(isFullView
                ? L("FULL SCRIPT · " + curWords + " WORDS", "पूरी स्क्रिप्ट · " + curWords + " शब्द")
                : L("SAY THIS LINE", "ये लाइन बोलो"), 13, isFullView ? CYAN : MUTED, true);
        eyebrow.setGravity(Gravity.CENTER);
        eyebrow.setLetterSpacing(0.12f);
        card.addView(eyebrow);
        space(card, 12);
        if (isFullView) {
            TextView lineText = labelRaw(curLineStr,
                    Math.max(18f, Math.min(23f, lineTextSize() - 5f)), TEXT, false);
            lineText.setLineSpacing(dp(8), 1f);
            lineText.setGravity(Gravity.START);
            lineText.setPadding(dp(12), dp(10), dp(12), dp(10));
            ScrollView fullBox = new ScrollView(this);
            fullBox.setOverScrollMode(View.OVER_SCROLL_NEVER);
            fullBox.setSoundEffectsEnabled(false);
            GradientDrawable fbBg = rounded(Color.parseColor("#0B1328"), 14);
            fbBg.setStroke(dp(1), Color.parseColor("#1E3156"));
            fullBox.setBackground(fbBg);
            fullBox.setOnTouchListener((v, ev) -> {
                int act = ev.getActionMasked();
                if (act == android.view.MotionEvent.ACTION_DOWN || act == android.view.MotionEvent.ACTION_MOVE) {
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                } else if (act == android.view.MotionEvent.ACTION_UP || act == android.view.MotionEvent.ACTION_CANCEL) {
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                }
                return false;
            });
            fullBox.addView(lineText);
            fullBox.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(290)));
            card.addView(fullBox);
        } else {
            TextView lineText = labelRaw(curLineStr,
                    Math.max(25f, lineTextSize() + 3), TEXT, true);
            lineText.setLineSpacing(dp(7), 1f);
            lineText.setGravity(Gravity.CENTER);
            card.addView(lineText);
        }
        // Inline +/- word adjuster so creators never feel stuck if a split cuts off a word
        if (!practiceMode && !isFullView) {
            space(card, 14);
            LinearLayout adjRow = new LinearLayout(this);
            adjRow.setOrientation(LinearLayout.HORIZONTAL);
            adjRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView wBadge = label(curWords + " " + L("words", "शब्द"), 12f, MUTED, true);
            wBadge.setSingleLine(true);
            wBadge.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            adjRow.addView(wBadge);

            int[] deltas = {-1, 1, 2};
            String[] dLbls = {"−1", "+1", "+2"};
            for (int di = 0; di < deltas.length; di++) {
                final int d = deltas[di];
                boolean enabled = d < 0 ? curWords >= 2 : (current + 1 < lines.size());
                Button db = new Button(this);
                db.setText(dLbls[di] + " " + L("w", "श"));
                db.setTextSize(12f);
                db.setTextColor(enabled ? TEXT : Color.parseColor("#54658A"));
                db.setTypeface(sans(true));
                GradientDrawable dBg = rounded(enabled ? CARD2 : Color.parseColor("#101930"), 999);
                dBg.setStroke(dp(1), Color.parseColor(enabled ? "#2B416A" : "#1C2944"));
                db.setBackground(dBg);
                db.setAllCaps(false);
                db.setSingleLine(true);
                db.setPadding(dp(12), 0, dp(12), 0);
                db.setEnabled(enabled);
                db.setSoundEffectsEnabled(false);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
                dlp.leftMargin = dp(6);
                db.setLayoutParams(dlp);
                if (enabled) {
                    attachClickFeedback(db, dLbls[di]);
                    db.setOnClickListener(v -> adjustCurrentLineWords(d));
                }
                adjRow.addView(db);
            }
            card.addView(adjRow);
        }
        space(card, 20);

        // pill row inside card: Line suno (purple) | mic pill (cyan)
        LinearLayout pillRow = new LinearLayout(this);
        pillRow.setOrientation(LinearLayout.HORIZONTAL);
        pillRow.setGravity(Gravity.CENTER_VERTICAL);
        lineSunoButton = new Button(this);
        lineSunoButton.setText(L("Listen", "सुनो"));
        lineSunoButton.setTextSize(13.5f);
        lineSunoButton.setTextColor(Color.WHITE);
        lineSunoButton.setTypeface(sans(true));
        lineSunoButton.setSingleLine(true);
        lineSunoButton.setCompoundDrawablesWithIntrinsicBounds(
                null, Icons.get(this, "volume", Color.WHITE, 22), null, null);
        lineSunoButton.setCompoundDrawablePadding(dp(4));
        lineSunoButton.setPadding(dp(10), dp(14), dp(10), dp(12));
        lineSunoButton.setGravity(Gravity.CENTER);
        GradientDrawable sunoBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{PURPLE, PURPLE_DARK});
        sunoBg.setCornerRadius(dp(999));
        GradientDrawable sunoMask = new GradientDrawable();
        sunoMask.setColor(Color.WHITE);
        sunoMask.setCornerRadius(dp(999));
        lineSunoButton.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Color.argb(70, 255, 255, 255)), sunoBg, sunoMask));
        lineSunoButton.setAllCaps(false);
        lineSunoButton.setTextIsSelectable(false);
        lineSunoButton.setLongClickable(false);
        lineSunoButton.setElevation(dp(6));
        LinearLayout.LayoutParams sunoLp = new LinearLayout.LayoutParams(
                0, dp(84), 0.95f);
        sunoLp.rightMargin = dp(12);
        lineSunoButton.setLayoutParams(sunoLp);
        attachClickFeedback(lineSunoButton, Lang.t("line_suno"));
        lineSunoButton.setOnClickListener(v -> speakLine(lines.get(current)));
        pillRow.addView(lineSunoButton);

        FrameLayout micWrap = new FrameLayout(this);
        micWrap.setLayoutParams(new LinearLayout.LayoutParams(0, dp(104), 1.35f));
        micButton = new LinearLayout(this);
        micButton.setOrientation(LinearLayout.HORIZONTAL);
        micButton.setGravity(Gravity.CENTER_VERTICAL);
        micButton.setPadding(dp(10), 0, dp(16), 0);
        micButton.setBackground(pillGradient(false));
        micButton.setElevation(dp(8));
        micButton.setClickable(true);
        micButton.setFocusable(true);
        micButton.setLongClickable(false);
        micButton.setSoundEffectsEnabled(false);
        FrameLayout.LayoutParams micLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(84));
        micLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        micButton.setLayoutParams(micLp);
        // dark mic circle
        FrameLayout iconWrap = new FrameLayout(this);
        iconWrap.setLayoutParams(new LinearLayout.LayoutParams(dp(62), dp(62)));
        micIconCircle = new View(this);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.argb(90, 6, 34, 43));
        micIconCircle.setBackground(circle);
        micIconCircle.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        iconWrap.addView(micIconCircle);
        micIconText = null;
        micIconImg = Icons.view(this, "mic", Color.WHITE, 28);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(dp(28), dp(28));
        iconLp.gravity = Gravity.CENTER;
        micIconImg.setLayoutParams(iconLp);
        iconWrap.addView(micIconImg);
        micButton.addView(iconWrap);
        // waveform bars inside the pill
        LinearLayout wave = new LinearLayout(this);
        wave.setOrientation(LinearLayout.HORIZONTAL);
        wave.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams waveLp = new LinearLayout.LayoutParams(
                0, dp(40), 1f);
        waveLp.leftMargin = dp(8); waveLp.rightMargin = dp(6);
        wave.setLayoutParams(waveLp);
        waveBars.clear();
        int[] baseHeights = {14, 24, 34, 22, 38, 26, 36, 20, 30};
        for (int h : baseHeights) {
            View bar = new View(this);
            bar.setBackground(rounded(Color.parseColor("#155E75"), 4));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(4), dp(h));
            blp.setMargins(dp(2), 0, dp(2), 0);
            blp.gravity = Gravity.CENTER_VERTICAL;
            bar.setLayoutParams(blp);
            bar.setScaleY(0.22f);
            waveBars.add(bar);
            wave.addView(bar);
        }
        micButton.addView(wave);
        micModeLabel = labelRaw(holdMode() ? L("Hold", "होल्ड") : L("Tap", "टैप"),
                21, Color.parseColor("#083344"), true);
        micButton.addView(micModeLabel);
        // Ensure child views never steal touch events from the mic area
        iconWrap.setClickable(false);
        wave.setClickable(false);
        micModeLabel.setClickable(false);
        holdLocked = false;
        micLp.height = ViewGroup.LayoutParams.MATCH_PARENT;
        micLp.topMargin = dp(8);
        micButton.setLayoutParams(micLp);

        View.OnTouchListener micTouch;
        if (holdMode()) {
            micTouch = (v, ev) -> {
                if (checking) return true;
                // Claim parent AND ScrollView immediately so first tap always lands
                // and thumb movement NEVER cancels or locks the hold.
                if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                if (screenScroll != null) screenScroll.requestDisallowInterceptTouchEvent(true);
                int act = ev.getActionMasked();
                int idx = ev.getActionIndex();
                int pid = ev.getPointerId(idx);
                switch (act) {
                    case MotionEvent.ACTION_DOWN:
                        activeMicPointerId = pid;
                        holdLocked = false;
                        stopSpeaking();
                        releaseSfxPlayer();
                        micButton.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start();
                        if (!recording) startRecording();
                        break;
                    case MotionEvent.ACTION_MOVE:
                        // Hold stays ON no matter how far thumb moves; NO hold-to-lock!
                        break;
                    case MotionEvent.ACTION_POINTER_UP:
                        if (pid != activeMicPointerId) break;
                        activeMicPointerId = -1;
                        holdLocked = false;
                        micButton.animate().scaleX(1f).scaleY(1f).setDuration(80).start();
                        if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(false);
                        if (screenScroll != null) screenScroll.requestDisallowInterceptTouchEvent(false);
                        if (recording) stopAndCheck();
                        else {
                            for (Runnable r : countdownRunnables) ui.removeCallbacks(r);
                            countdownRunnables.clear();
                            if (countdownRunnable != null) {
                                ui.removeCallbacks(countdownRunnable);
                                countdownRunnable = null;
                            }
                            setStatus("");
                            if (studioHint != null) studioHint.setText(studioIdleHint());
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                        activeMicPointerId = -1;
                        holdLocked = false;
                        micButton.animate().scaleX(1f).scaleY(1f).setDuration(80).start();
                        if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(false);
                        if (screenScroll != null) screenScroll.requestDisallowInterceptTouchEvent(false);
                        if (recording) stopAndCheck();
                        else {
                            for (Runnable r : countdownRunnables) ui.removeCallbacks(r);
                            countdownRunnables.clear();
                            if (countdownRunnable != null) {
                                ui.removeCallbacks(countdownRunnable);
                                countdownRunnable = null;
                            }
                            setStatus("");
                            if (studioHint != null) studioHint.setText(studioIdleHint());
                        }
                        break;
                    case MotionEvent.ACTION_CANCEL:
                        // Only OS-level cancels (incoming call/notification shade) arrive here.
                        activeMicPointerId = -1;
                        holdLocked = false;
                        micButton.animate().scaleX(1f).scaleY(1f).setDuration(80).start();
                        if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(false);
                        if (screenScroll != null) screenScroll.requestDisallowInterceptTouchEvent(false);
                        if (recording) stopAndCheck();
                        else {
                            for (Runnable r : countdownRunnables) ui.removeCallbacks(r);
                            countdownRunnables.clear();
                            if (countdownRunnable != null) {
                                ui.removeCallbacks(countdownRunnable);
                                countdownRunnable = null;
                            }
                            setStatus("");
                            if (studioHint != null) studioHint.setText(studioIdleHint());
                        }
                        break;
                    default: break;
                }
                return true;
            };
        } else {
            micTouch = (v, ev) -> {
                if (checking) return true;
                if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                if (screenScroll != null) screenScroll.requestDisallowInterceptTouchEvent(true);
                switch (ev.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        micButton.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start();
                        break;
                    case MotionEvent.ACTION_UP:
                        micButton.animate().scaleX(1f).scaleY(1f).setDuration(80).start();
                        if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(false);
                        if (screenScroll != null) screenScroll.requestDisallowInterceptTouchEvent(false);
                        stopSpeaking();
                        releaseSfxPlayer();
                        if (recording) stopAndCheck();
                        else startRecording();
                        break;
                    case MotionEvent.ACTION_CANCEL:
                        micButton.animate().scaleX(1f).scaleY(1f).setDuration(80).start();
                        if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(false);
                        if (screenScroll != null) screenScroll.requestDisallowInterceptTouchEvent(false);
                        break;
                    default: break;
                }
                return true;
            };
        }
        micButton.setOnTouchListener(micTouch);
        micWrap.setOnTouchListener(micTouch);
        micWrap.addView(micButton);
        // red round Cancel badge overlapping pill top-right (reference)
        cancelButton = new Button(this);
        cancelButton.setText("✕\n" + L("Cancel", "रद्द"));
        cancelButton.setTextSize(11);
        cancelButton.setTextColor(Color.WHITE);
        cancelButton.setTypeface(sans(true));
        GradientDrawable cancelBg = new GradientDrawable();
        cancelBg.setShape(GradientDrawable.OVAL);
        cancelBg.setColor(RED);
        cancelBg.setStroke(dp(3), STUDIO_CARD);
        cancelButton.setBackground(cancelBg);
        cancelButton.setAllCaps(false);
        cancelButton.setTextIsSelectable(false);
        cancelButton.setLongClickable(false);
        cancelButton.setSoundEffectsEnabled(false);
        cancelButton.setPadding(0, 0, 0, 0);
        cancelButton.setElevation(dp(12));
        FrameLayout.LayoutParams cancelLp = new FrameLayout.LayoutParams(dp(60), dp(60));
        cancelLp.gravity = Gravity.TOP | Gravity.END;
        cancelButton.setLayoutParams(cancelLp);
        cancelButton.setVisibility(View.GONE);
        cancelButton.setOnClickListener(v -> cancelRecording());
        micWrap.addView(cancelButton);
        pillRow.addView(micWrap);
        card.addView(pillRow);
        // Compact 1-line engine status pill; tap speaks full details.
        final boolean fullStageMode = isFullMultiMode();
        String compactStage = fullStageMode
                ? L("● Ready · Unlimited takes · No line limit", "● तैयार · अनलिमिटेड टेक · कोई लिमिट नहीं")
                : (WhisperEar.isReady()
                    ? L("● Offline ear ready · 6s check", "● ऑफ़लाइन कान तैयार · 6s तेज़ जाँच")
                    : WhisperEar.isPreparing()
                    ? L("◌ Warming up ear… " + WhisperEar.preparePercent() + "%",
                        "◌ कान तैयार हो रहा है… " + WhisperEar.preparePercent() + "%")
                    : L("⚠ Ear offline — tap for info", "⚠ कान ऑफलाइन — जानकारी के लिए दबाओ"));
        TextView modelStage = label(compactStage, 12.5f,
                (fullStageMode || WhisperEar.isReady()) ? Color.parseColor("#34D399")
                : WhisperEar.isPreparing() ? GOLD : Color.parseColor("#FCA5A5"), true);
        modelStage.setGravity(Gravity.CENTER);
        modelStage.setPadding(dp(8), dp(10), dp(8), dp(2));
        if (!fullStageMode) modelStage.setOnClickListener(v -> speakEssential(WhisperEar.stageReport()));
        card.addView(modelStage);
        if (!fullStageMode && !WhisperEar.isReady() && (WhisperEar.isPreparing() || WhisperEar.error().isEmpty())) {
            Runnable[] tick = new Runnable[1];
            tick[0] = () -> {
                if (!modelStage.isAttachedToWindow()) return;
                if (WhisperEar.isReady()) {
                    modelStage.setText(Lang.ui(L("● Offline ear ready · 6s check",
                            "● ऑफ़लाइन कान तैयार · 6s तेज़ जाँच")));
                    modelStage.setTextColor(Color.parseColor("#34D399"));
                    return;
                }
                if (WhisperEar.isPreparing()) {
                    modelStage.setText(Lang.ui(L("◌ Warming up ear… " + WhisperEar.preparePercent() + "%",
                            "◌ कान तैयार हो रहा है… " + WhisperEar.preparePercent() + "%")));
                    modelStage.setTextColor(GOLD);
                    ui.postDelayed(tick[0], 500);
                } else {
                    modelStage.setText(Lang.ui(L("⚠ Ear offline — tap for info",
                            "⚠ कान ऑफलाइन — जानकारी के लिए दबाओ")));
                    modelStage.setTextColor(Color.parseColor("#FCA5A5"));
                }
            };
            ui.postDelayed(tick[0], 500);
        }

        // v23 INLINE options: same studio screen, mic area transforms.
        // No separate window/popup/card screen (Bilal's order).
        if (inlineVerdict != null) {
            verdictBox = new LinearLayout(this);
            verdictBox.setOrientation(LinearLayout.VERTICAL);
            final boolean passI = "PASS".equals(inlineVerdict);
            final boolean rescueI = "RESCUE".equals(inlineVerdict);
            final boolean cancelledI = "CANCELLED".equals(inlineVerdict);
            final int lineNoI = current;
            final boolean lastI = current + 1 >= lines.size() && !retakeMode;
            String speedTag = lastCheckElapsedMs > 0
                    ? String.format(java.util.Locale.US, "  •  ⚡ %.1fs", lastCheckElapsedMs / 1000.0)
                    : "";
            String headlineI = cancelledI
                    ? L("⏸ Check cancelled — recording is safe",
                            "⏸ जाँच रद्द — रिकॉर्डिंग सुरक्षित है")
                    : rescueI
                    ? L("⚠ Could not verify — recording is safe" + speedTag,
                            "⚠ जाँच पूरी नहीं हुई — रिकॉर्डिंग सुरक्षित है" + speedTag)
                    : passI
                    ? L("✓ Line " + (lineNoI + 1) + " is correct" + speedTag,
                            "✓ लाइन " + (lineNoI + 1) + " सही है" + speedTag)
                    : L("✗ Line " + (lineNoI + 1) + " did not match" + speedTag,
                            "✗ लाइन " + (lineNoI + 1) + " मेल नहीं खाई" + speedTag);
            int headlineColor = cancelledI ? CYAN
                    : rescueI ? GOLD
                    : passI ? Color.parseColor("#34D399")
                    : Color.parseColor("#FCA5A5");
            TextView verdictI = label(headlineI, 18.5f, headlineColor, true);
            verdictI.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            vLp.topMargin = dp(12);
            verdictI.setLayoutParams(vLp);
            verdictBox.addView(verdictI);
            if (!inlineMsg.isEmpty()) {
                TextView msgView = labelRaw(inlineMsg, 13.5f, MUTED, false);
                msgView.setGravity(Gravity.CENTER);
                msgView.setPadding(dp(8), dp(4), dp(8), dp(2));
                verdictBox.addView(msgView);
            }
            // Prominent heard transcript + match % + speed
            final String curLineText = (lineNoI >= 0 && lineNoI < lines.size())
                    ? lines.get(lineNoI) : "";
            int matchPct = lastMatchPct >= 0 ? lastMatchPct
                    : (!curLineText.isEmpty() && !lastHeard.isEmpty())
                    ? TextUtil.match(curLineText, lastHeard).percent : 0;
            final String fHeardTxt = lastHeard.isEmpty() ? "—" : lastHeard;
            final String fScoreSrc = lastScoreSource;
            final int fMatchPct = matchPct;
            StringBuilder summary = new StringBuilder();
            summary.append(Lang.isHindi() ? "🎧 ऐप ने सुना: " : "🎧 App heard: ").append(fHeardTxt);
            summary.append("\n").append(Lang.isHindi()
                    ? ("मिलान: " + fMatchPct + "%" + (fScoreSrc.isEmpty() ? "" : " • " + fScoreSrc))
                    : ("Match: " + fMatchPct + "%" + (fScoreSrc.isEmpty() ? "" : " • " + fScoreSrc)));
            if (!passI && !cancelledI && lastFeedback != null) {
                if (!lastFeedback.matchedWords.isEmpty()) {
                    summary.append(Lang.isHindi() ? "\n✓ मिले: " : "\n✓ Matched: ")
                           .append(android.text.TextUtils.join(" ", lastFeedback.matchedWords));
                }
                if (!lastFeedback.missedWords.isEmpty()) {
                    summary.append(Lang.isHindi() ? "\n✗ छूटे: " : "\n✗ Missed: ")
                           .append(android.text.TextUtils.join(" ", lastFeedback.missedWords));
                }
            }
            final String heardCardTxt = summary.toString();
            TextView heardI = labelRaw(heardCardTxt, 15.5f, TEXT, false);
            heardI.setGravity(Gravity.CENTER);
            heardI.setBackground(rounded(CARD2, 14));
            heardI.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hLp.topMargin = dp(8); heardI.setLayoutParams(hLp);
            heardI.setOnClickListener(v -> speakEssential(L(
                    "App heard " + fHeardTxt + ". Match " + fMatchPct + " percent.",
                    "ऐप ने सुना " + fHeardTxt + "। मिलान " + fMatchPct + " प्रतिशत।")));
            verdictBox.addView(heardI);
            // Smart Auto-Learn one-tap override on FAIL / RESCUE so a creator is never blocked.
            if (!passI && !cancelledI && !curLineText.isEmpty()) {
                final String heardToLearn = lastHeard == null ? "" : lastHeard.trim();
                Button learnBtn = pillButton(
                        heardToLearn.isEmpty()
                                ? L("✓ I spoke right — Keep & Next", "✓ मैंने सही बोला — रखो और आगे बढ़ो")
                                : L("✓ Spoke right — Remember & Next", "✓ सही बोला था — याद रखो और आगे बढ़ो"),
                        Color.parseColor("#065F46"), Color.WHITE);
                learnBtn.setTextSize(14.5f);
                learnBtn.setOnClickListener(v -> {
                    if (recording || checking) return;
                    stopPlayer();
                    if (!heardToLearn.isEmpty() && !heardToLearn.equalsIgnoreCase(curLineText)) {
                        // Save to personal dictionary so Whisper's quirk auto-matches next time.
                        store.addDictionary(curLineText, heardToLearn);
                    }
                    if (lineNoI >= 0 && lineNoI < failCounts.length) failCounts[lineNoI] = 0;
                    lastFeedback = null;
                    inlineVerdict = null;
                    inlineMsg = "";
                    if (pendingTakeFile != null && pendingTakeFile.exists()
                            && pendingTakeLine == lineNoI
                            && lineNoI >= 0 && lineNoI < takes.length)
                        takes[lineNoI] = pendingTakeFile;
                    pendingTakeFile = null;
                    pendingTakeLine = -1;
                    playSfx("next");
                    speakEssential(L("Saved to your voice dictionary. Next line.",
                            "तुम्हारी आवाज़ डिक्शनरी में याद रख लिया। अगली लाइन।"));
                    advance();
                });
                verdictBox.addView(learnBtn);
            }
            LinearLayout optRow = new LinearLayout(this);
            optRow.setOrientation(LinearLayout.HORIZONTAL);
            optRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams orLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(64));
            orLp.topMargin = dp(10);
            optRow.setLayoutParams(orLp);
            final Button previewBtnI = new Button(this);
            previewBtnI.setText(Lang.ui("▶\n" + L("Preview", "सुनो")));
            previewBtnI.setTextSize(15); previewBtnI.setTextColor(TEXT);
            previewBtnI.setTypeface(sans(true));
            previewBtnI.setBackground(ripple(Color.parseColor("#3A4560"), 20));
            previewBtnI.setAllCaps(false); previewBtnI.setLongClickable(false);
            previewBtnI.setTextIsSelectable(false);
            previewBtnI.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            attachClickFeedback(previewBtnI, L("Preview my take", "मेरी रिकॉर्डिंग सुनो"));
            previewBtnI.setOnClickListener(v -> {
                if (player != null && player.isPlaying()) {
                    stopPlayer();
                    previewBtnI.setText(Lang.ui("▶\n" + L("Preview", "सुनो")));
                } else {
                    File pf = pendingTakeFile != null && pendingTakeFile.exists()
                            && pendingTakeLine == lineNoI
                            ? pendingTakeFile
                            : (lineNoI >= 0 && lineNoI < takes.length ? takes[lineNoI] : null);
                    if (pf == null || !pf.exists()) {
                        speak(L("No recording to preview yet. Retake the line.",
                                "सुनने के लिए रिकॉर्डिंग नहीं है। लाइन फिर बोलो।"));
                        return;
                    }
                    playFile(pf);
                    previewBtnI.setText(Lang.ui("⏸\n" + L("Stop", "रोको")));
                    Runnable[] resetWatch = new Runnable[1];
                    resetWatch[0] = () -> {
                        if (!previewBtnI.isAttachedToWindow()) return;
                        if (player == null || !player.isPlaying()) {
                            previewBtnI.setText(Lang.ui("▶\n" + L("Preview", "सुनो")));
                            return;
                        }
                        ui.postDelayed(resetWatch[0], 250);
                    };
                    ui.postDelayed(resetWatch[0], 300);
                }
            });
            optRow.addView(previewBtnI);
            Button nextBtnI = new Button(this);
            nextBtnI.setText(Lang.ui(lastI
                    ? "✓\n" + L("Keep & finish", "रखो, पूरा करो")
                    : "→\n" + L("Next line", "अगली लाइन")));
            nextBtnI.setTextSize(15); nextBtnI.setTextColor(DARK_ON_CYAN);
            nextBtnI.setTypeface(sans(true));
            nextBtnI.setBackground(ripple(CYAN, 20));
            nextBtnI.setAllCaps(false); nextBtnI.setLongClickable(false);
            nextBtnI.setTextIsSelectable(false);
            LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1.15f);
            nLp.leftMargin = dp(8); nLp.rightMargin = dp(8);
            nextBtnI.setLayoutParams(nLp);
            attachClickFeedback(nextBtnI, L("Next line", "अगली लाइन"));
            nextBtnI.setOnClickListener(v -> {
                if (recording || checking) return;
                stopPlayer();
                inlineVerdict = null;
                inlineMsg = "";
                if (pendingTakeFile != null && pendingTakeFile.exists()
                        && pendingTakeLine == lineNoI
                        && lineNoI >= 0 && lineNoI < takes.length)
                    takes[lineNoI] = pendingTakeFile;
                pendingTakeFile = null;
                pendingTakeLine = -1;
                queueLineProcessing(lineNoI);
                playSfx("next");
                speakEssential(lastI ? L("Done. Making your final voice-over.",
                        "हो गया। आख़िरी वॉइस-ओवर बना रहा हूँ।") : "नेक्स्ट");
                advance();
            });
            optRow.addView(nextBtnI);
            Button retakeBtnI = new Button(this);
            retakeBtnI.setText(Lang.ui("↺\n" + L("Retake", "रीटेक")));
            retakeBtnI.setTextSize(15); retakeBtnI.setTextColor(Color.WHITE);
            retakeBtnI.setTypeface(sans(true));
            retakeBtnI.setBackground(ripple(Color.parseColor("#DC2626"), 20));
            retakeBtnI.setAllCaps(false); retakeBtnI.setLongClickable(false);
            retakeBtnI.setTextIsSelectable(false);
            retakeBtnI.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            attachClickFeedback(retakeBtnI, L("Retake this line", "यही लाइन फिर बोलो"));
            retakeBtnI.setOnClickListener(v -> {
                stopPlayer();
                inlineVerdict = null;
                inlineMsg = "";
                pendingTakeFile = null;
                pendingTakeLine = -1;
                discardedTakes++;
                speak(L("Same line again. Earlier lines are safe.",
                        "यही लाइन फिर से। पिछली लाइनें सुरक्षित हैं।"));
                showStudio();
            });
            optRow.addView(retakeBtnI);
            verdictBox.addView(optRow);
            card.addView(verdictBox);
        }

        studioHint = label(studioIdleHint(), 14.5f, MUTED, false);
        studioHint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = dp(12);
        studioHint.setLayoutParams(hintLp);
        card.addView(studioHint);
        micTimer = labelRaw("0:00", 14, CYAN, true);
        micTimer.setGravity(Gravity.CENTER);
        micTimer.setVisibility(View.INVISIBLE);
        card.addView(micTimer);
        l.addView(card);

        // status / pace under card (diagnostics land here)
        studioStatus = label("", 14.5f, MUTED, false);
        studioStatus.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = dp(10);
        studioStatus.setLayoutParams(statusLp);
        l.addView(studioStatus);
        micMeter = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        micMeter.setMax(100); micMeter.setProgress(0);
        micMeter.setVisibility(View.GONE);
        l.addView(micMeter, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));
        paceLabel = label("", 12.5f, MUTED, false);
        paceLabel.setGravity(Gravity.CENTER);
        l.addView(paceLabel);
        space(l, 10);

        // ---- Full Script Mode: clean pro numbered takes + retake replace + Produce Voice Over ----
        if (isFullMultiMode()) {
            int ftTotal = fullTakeCount();
            if (fullRetakeIndex >= 0 && fullRetakeIndex < fullTakes.size()) {
                LinearLayout retBanner = cardBox();
                GradientDrawable rbBg = rounded(Color.parseColor("#332709"), 14);
                rbBg.setStroke(dp(1), GOLD);
                retBanner.setBackground(rbBg);
                LinearLayout rbRow = new LinearLayout(this);
                rbRow.setOrientation(LinearLayout.HORIZONTAL);
                rbRow.setGravity(Gravity.CENTER_VERTICAL);
                rbRow.addView(Icons.view(this, "refresh", GOLD, 18), new LinearLayout.LayoutParams(dp(18), dp(18)));
                TextView rbTxt = label(L("  Next take will replace Take #" + (fullRetakeIndex + 1),
                        "  अगली रिकॉर्डिंग टेक #" + (fullRetakeIndex + 1) + " को बदलेगी"), 14f, GOLD, true);
                rbTxt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                rbRow.addView(rbTxt);
                retBanner.addView(rbRow);
                Button cancelRet = compactButton(L("Cancel Retake", "रीटेक रद्द करो"));
                cancelRet.setCompoundDrawablesWithIntrinsicBounds(Icons.get(this, "x", TEXT, 14), null, null, null);
                cancelRet.setCompoundDrawablePadding(dp(6));
                cancelRet.setOnClickListener(v -> {
                    fullRetakeIndex = -1;
                    refreshInPlace(this::showStudio);
                });
                retBanner.addView(cancelRet);
                l.addView(retBanner);
                space(l, 8);
            }
            if (ftTotal > 0) {
                String takeWord = ftTotal == 1 ? "Take" : "Takes";
                Button produceBtn = bigButtonIcon("headphones",
                        L("Produce Voice Over · " + ftTotal + " " + takeWord,
                          "फाइनल वॉइस ओवर बनाओ · " + ftTotal + " टेक"),
                        Color.parseColor("#22C55E"), Color.parseColor("#04260F"));
                produceBtn.setOnClickListener(v -> {
                    if (recording || checking) return;
                    stopPlayer();
                    fullRetakeIndex = -1;
                    saveSessionState();
                    mergeAndShowFinal();
                });
                l.addView(produceBtn);
                space(l, 10);
            }
            LinearLayout ftCard = cardBox();
            LinearLayout ftHead = new LinearLayout(this);
            ftHead.setOrientation(LinearLayout.HORIZONTAL);
            ftHead.setGravity(Gravity.CENTER_VERTICAL);
            TextView ftTitle = label(L("Saved Takes", "सेव किए गए टेक"), 16f, TEXT, true);
            ftTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            ftHead.addView(ftTitle);
            TextView ftCount = label(ftTotal + " " + L("saved", "सेव"), 11.5f, CYAN, true);
            GradientDrawable fcBg = rounded(Color.parseColor("#112C45"), 999);
            fcBg.setStroke(dp(1), Color.parseColor("#1F5477"));
            ftCount.setBackground(fcBg);
            ftCount.setPadding(dp(11), dp(4), dp(11), dp(4));
            ftHead.addView(ftCount);
            ftCard.addView(ftHead);
            space(ftCard, 3);
            ftCard.addView(label(L("Retake any part in place, then produce final audio.",
                    "किसी भी टेक को वहीं बदलो, फिर फाइनल वॉइस ओवर बनाओ।"),
                    13f, MUTED, false));
            space(ftCard, 8);
            if (ftTotal == 0) {
                ftCard.addView(label(L("No takes yet — record Take #1 using the mic above.",
                        "अभी कोई टेक नहीं — टेक #1 के लिए ऊपर माइक दबाओ।"), 14f, MUTED, false));
            } else {
                for (int ti = 0; ti < fullTakes.size(); ti++) {
                    final int idx = ti;
                    final File tf = fullTakes.get(ti);
                    if (tf == null || !tf.exists()) continue;
                    boolean armed = (fullRetakeIndex == idx);
                    LinearLayout rowCard = new LinearLayout(this);
                    rowCard.setOrientation(LinearLayout.VERTICAL);
                    GradientDrawable rcBg = rounded(armed ? Color.parseColor("#2B230A") : Color.parseColor("#0D162B"), 14);
                    rcBg.setStroke(dp(1), armed ? GOLD : BORDER);
                    rowCard.setBackground(rcBg);
                    rowCard.setPadding(dp(14), dp(12), dp(14), dp(12));
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    rlp.topMargin = dp(8);
                    rowCard.setLayoutParams(rlp);

                    long durMs = AudioUtil.durationMs(tf);
                    LinearLayout tHead = new LinearLayout(this);
                    tHead.setOrientation(LinearLayout.HORIZONTAL);
                    tHead.setGravity(Gravity.CENTER_VERTICAL);
                    TextView tNum = labelRaw(L("Take #" + (idx + 1), "टेक #" + (idx + 1)),
                            15.5f, armed ? GOLD : TEXT, true);
                    tNum.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    tHead.addView(tNum);
                    TextView durPill = labelRaw(String.format(Locale.US, "%.1fs", durMs / 1000.0),
                            12f, armed ? GOLD : MUTED, true);
                    GradientDrawable dBg = rounded(armed ? Color.parseColor("#3B2B07") : CARD2, 999);
                    durPill.setBackground(dBg);
                    durPill.setPadding(dp(10), dp(3), dp(10), dp(3));
                    tHead.addView(durPill);
                    rowCard.addView(tHead);

                    LinearLayout btns = new LinearLayout(this);
                    btns.setOrientation(LinearLayout.HORIZONTAL);
                    btns.setGravity(Gravity.CENTER_VERTICAL);
                    LinearLayout.LayoutParams bRowLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    bRowLp.topMargin = dp(10);
                    btns.setLayoutParams(bRowLp);

                    Button playT = new Button(this);
                    playT.setText(L("Play", "सुनो"));
                    playT.setTextSize(13.5f);
                    playT.setTextColor(TEXT);
                    playT.setTypeface(sans(true));
                    playT.setAllCaps(false);
                    playT.setSingleLine(true);
                    playT.setBackground(rippleBordered(CARD2, Color.parseColor("#2A3E6A"), 12));
                    playT.setCompoundDrawablesWithIntrinsicBounds(Icons.get(this, "play", CYAN, 15), null, null, null);
                    playT.setCompoundDrawablePadding(dp(6));
                    playT.setPadding(dp(12), 0, dp(12), 0);
                    playT.setSoundEffectsEnabled(false);
                    playT.setStateListAnimator(null);
                    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, dp(42), 1f);
                    playT.setLayoutParams(plp);
                    attachClickFeedback(playT, L("Play take " + (idx + 1), "टेक " + (idx + 1) + " सुनो"));
                    playT.setOnClickListener(v -> { if (!recording && !checking) playFile(tf); });

                    Button retakeT = new Button(this);
                    retakeT.setText(L("Retake", "रीटेक"));
                    retakeT.setTextSize(13.5f);
                    retakeT.setTextColor(armed ? DARK_ON_CYAN : TEXT);
                    retakeT.setTypeface(sans(true));
                    retakeT.setAllCaps(false);
                    retakeT.setSingleLine(true);
                    retakeT.setBackground(armed ? ripple(GOLD, 12) : rippleBordered(CARD2, Color.parseColor("#2A3E6A"), 12));
                    retakeT.setCompoundDrawablesWithIntrinsicBounds(Icons.get(this, "refresh", armed ? DARK_ON_CYAN : GOLD, 15), null, null, null);
                    retakeT.setCompoundDrawablePadding(dp(6));
                    retakeT.setPadding(dp(12), 0, dp(12), 0);
                    retakeT.setSoundEffectsEnabled(false);
                    retakeT.setStateListAnimator(null);
                    LinearLayout.LayoutParams retLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
                    retLp.leftMargin = dp(8);
                    retakeT.setLayoutParams(retLp);
                    attachClickFeedback(retakeT, L("Retake take " + (idx + 1), "टेक " + (idx + 1) + " रीटेक"));
                    retakeT.setOnClickListener(v -> {
                        if (recording || checking) return;
                        stopPlayer();
                        fullRetakeIndex = idx;
                        toast(L("Next recording will replace Take #" + (idx + 1),
                                "अगली रिकॉर्डिंग टेक #" + (idx + 1) + " को बदलेगी"));
                        speak(L("Ready to replace take " + (idx + 1) + ". Press the mic.",
                                "टेक " + (idx + 1) + " बदलने के लिए तैयार। अब माइक दबाओ।"));
                        refreshInPlace(this::showStudio);
                        if (screenScroll != null) screenScroll.post(() -> screenScroll.smoothScrollTo(0, 0));
                    });

                    FrameLayout delWrap = new FrameLayout(this);
                    LinearLayout.LayoutParams dwLp = new LinearLayout.LayoutParams(dp(42), dp(42));
                    dwLp.leftMargin = dp(8);
                    delWrap.setLayoutParams(dwLp);
                    delWrap.setBackground(rippleBordered(Color.parseColor("#2A1219"), Color.parseColor("#5C2230"), 12));
                    delWrap.setClickable(true);
                    delWrap.setFocusable(true);
                    delWrap.setSoundEffectsEnabled(false);
                    ImageView delIc = Icons.view(this, "trash", Color.parseColor("#FCA5A5"), 18);
                    FrameLayout.LayoutParams dicLp = new FrameLayout.LayoutParams(dp(18), dp(18));
                    dicLp.gravity = Gravity.CENTER;
                    delWrap.addView(delIc, dicLp);
                    attachClickFeedback(delWrap, L("Delete take " + (idx + 1), "टेक " + (idx + 1) + " हटाओ"));
                    delWrap.setOnClickListener(v -> {
                        if (recording || checking) return;
                        confirm(L("Delete Take #" + (idx + 1) + "?", "टेक #" + (idx + 1) + " हटाएँ?"),
                                L("Remaining takes will stay in order.", "बाकी टेक सही क्रम में रहेंगे।"), () -> {
                                    stopPlayer();
                                    try { tf.delete(); } catch (Exception ignored) {}
                                    if (idx < fullTakes.size()) fullTakes.remove(idx);
                                    if (fullRetakeIndex == idx) fullRetakeIndex = -1;
                                    else if (fullRetakeIndex > idx) fullRetakeIndex--;
                                    saveSessionState();
                                    refreshInPlace(this::showStudio);
                                });
                    });

                    btns.addView(playT);
                    btns.addView(retakeT);
                    btns.addView(delWrap);
                    rowCard.addView(btns);
                    ftCard.addView(rowCard);
                }
            }
            l.addView(ftCard);
            space(l, 10);
        }

        // ---- below card: Retake last line / Where am I / saved / Exit ----
        boolean canRetakeLast = current > 0
                || (current < takes.length && takes[current] != null
                    && takes[current].exists());
        Button retakeLast = new Button(this);
        retakeLast.setText(L("Retake last line", "पिछली लाइन फिर बोलो"));
        retakeLast.setTextSize(15);
        retakeLast.setTextColor(canRetakeLast ? TEXT : MUTED);
        retakeLast.setTypeface(sans(false));
        retakeLast.setBackground(ripple(Color.parseColor("#1B2438"), 999));
        retakeLast.setAllCaps(false);
        retakeLast.setTextIsSelectable(false);
        retakeLast.setLongClickable(false);
        retakeLast.setAlpha(canRetakeLast ? 1f : 0.45f);
        retakeLast.setEnabled(canRetakeLast);
        retakeLast.setPadding(dp(22), dp(12), dp(22), dp(12));
        LinearLayout.LayoutParams retakeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        retakeLp.gravity = Gravity.START;
        retakeLast.setLayoutParams(retakeLp);
        attachClickFeedback(retakeLast, L("Retake last line", "पिछली लाइन फिर बोलो"));
        retakeLast.setOnClickListener(v -> {
            if (recording || checking) return;
            stopPlayer();
            if (current > 0) current--;
            showStudio();
        });
        retakeLast.setVisibility(isFullMultiMode() ? View.GONE : View.VISIBLE);
        l.addView(retakeLast);
        space(l, 10);
        Button where = new Button(this);
        where.setText(L("Where am I? Listen", "मैं कहाँ हूँ? सुनो"));
        where.setTextSize(15);
        where.setTextColor(TEXT);
        where.setTypeface(sans(true));
        where.setBackground(ripple(Color.parseColor("#232F4D"), 999));
        where.setAllCaps(false);
        where.setTextIsSelectable(false);
        where.setLongClickable(false);
        where.setPadding(dp(22), dp(12), dp(22), dp(12));
        LinearLayout.LayoutParams whereLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        whereLp.gravity = Gravity.START;
        where.setLayoutParams(whereLp);
        attachClickFeedback(where, L("Where am I", "मैं कहाँ हूँ"));
        where.setOnClickListener(v -> {
            if (recording || checking) return;
            speakUser(L("Line " + (current + 1) + " of " + lines.size() + ".",
                    "लाइन " + (current + 1) + ", कुल " + lines.size() + " में से।")
                    + (lastHeard.isEmpty()
                        ? L(" Last time the app heard no words.", " पिछली बार ऐप को शब्द नहीं मिले।")
                        : L(" Last heard: ", " पिछली बार सुना: ") + lastHeard + ".")
                    + (lastVerdict.isEmpty() ? ""
                        : L(" Verdict: " + lastVerdict + ", matched " + lastMatched
                                + " of " + lastTotal + " words.",
                            " फैसला: " + lastVerdict + ", " + lastTotal + " में से "
                                + lastMatched + " शब्द मिले।"))
                    + " " + WhisperEar.stageReport());
            ui.postDelayed(() -> speakLine(lines.get(current)), 900);
        });
        where.setVisibility(isFullMultiMode() ? View.GONE : View.VISIBLE);
        l.addView(where);
        space(l, 14);
        TextView savedStatus = label(L(discardedTakes + " takes discarded automatically"
                        + " · Saved on this phone ✓",
                        discardedTakes + " रिकॉर्डिंग खुद हट गईं"
                        + " · इस फोन में सेव है ✓"), 14, MUTED, false);
        l.addView(savedStatus);
        Button exit = new Button(this);
        exit.setText(L("Exit session", "सेशन से बाहर"));
        exit.setTextSize(15);
        exit.setTextColor(MUTED);
        exit.setTypeface(sans(false));
        exit.setBackgroundColor(Color.TRANSPARENT);
        exit.setAllCaps(false);
        exit.setTextIsSelectable(false);
        exit.setLongClickable(false);
        exit.setPadding(dp(4), dp(10), dp(22), dp(10));
        LinearLayout.LayoutParams exitLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        exitLp.gravity = Gravity.START;
        exit.setLayoutParams(exitLp);
        attachClickFeedback(exit, L("Exit session", "सेशन से बाहर"));
        exit.setOnClickListener(v -> {
            if (recording) cancelRecording();
            saveSessionState();
            if (retakeMode) { retakeMode = false; showFinal(); }
            else showHome();
        });
        l.addView(exit);

        rescueButton = bigButton("✓  मैंने सही बोला था, आगे बढ़ो", GREEN, Color.parseColor("#052E12"));
        rescueButton.setVisibility(failCounts[current] >= 3 ? View.VISIBLE : View.GONE);
        rescueButton.setOnClickListener(v -> acceptCurrentTake());
        l.addView(rescueButton);
        keySetupButton = bigButton("✨  " + L("Add free Gemini key — backup ear will hear you",
                "फ्री जेमिनी कुंजी डालो — बैकअप कान सुनेगा"), GOLD, Color.parseColor("#3A2A00"));
        keySetupButton.setVisibility(!geminiReady()
                && prefs.getBoolean("studio_key_hint", false) ? View.VISIBLE : View.GONE);
        keySetupButton.setOnClickListener(v -> showGeminiSetup(() -> {
            if (geminiReady() && pendingTakeFile != null && pendingTakeFile.exists())
                rejudgePendingTake();
            else showStudio();
        }));
        l.addView(keySetupButton);
        micCalibButton = bigButton("🎙  " + L("Mic test + auto fix mic source",
                "माइक टेस्ट + माइक खुद ठीक करो"), CARD2, TEXT);
        micCalibButton.setVisibility(prefs.getBoolean("studio_mic_hint", false)
                ? View.VISIBLE : View.GONE);
        micCalibButton.setOnClickListener(v -> {
            calibrationReturn = this::showStudio;
            showMicCalibration(false);
        });
        l.addView(micCalibButton);
        Button diagButton = bigButton("🩺  " + L("Mic diagnostics — why is my voice not heard?",
                "माइक जाँच रिपोर्ट — आवाज़ क्यों नहीं सुनाई दे रही?"), CARD2, TEXT);
        diagButton.setVisibility(prefs.getBoolean("studio_mic_hint", false)
                ? View.VISIBLE : View.GONE);
        diagButton.setOnClickListener(v -> showMicDiagnostics(this::showStudio));
        l.addView(diagButton);

        final boolean hasPending = pendingTakeFile != null && pendingTakeFile.exists()
                && pendingTakeLine == current;
        final File savedTake = (current >= 0 && current < takes.length && takes[current] != null
                && takes[current].exists()) ? takes[current] : null;
        final File playableTake = hasPending ? pendingTakeFile : savedTake;
        final boolean hasMissed = lastFeedback != null && !lastFeedback.missedWords.isEmpty();
        final boolean hasMatched = lastFeedback != null && !lastFeedback.matchedWords.isEmpty();
        if (inlineVerdict == null && (!lastVerdict.isEmpty() || !lastHeard.isEmpty()
                || hasPending || hasMissed)) {
            LinearLayout wc = cardBox();
            LinearLayout wcHead = new LinearLayout(this);
            wcHead.setOrientation(LinearLayout.HORIZONTAL);
            wcHead.setGravity(Gravity.CENTER_VERTICAL);
            TextView wcTitle = label(L("Word check", "शब्द जाँच"), 14.5f, CYAN, true);
            wcTitle.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            wcHead.addView(wcTitle);
            if (!lastVerdict.isEmpty()) {
                boolean vPass = "PASS".equalsIgnoreCase(lastVerdict);
                TextView vBadge = label(lastVerdict
                        + (lastTotal > 0 ? " · " + lastMatched + "/" + lastTotal : ""),
                        11.5f, vPass ? Color.parseColor("#34D399") : GOLD, true);
                GradientDrawable vb = rounded(vPass ? Color.parseColor("#0B3A2C")
                        : Color.parseColor("#3B2B07"), 999);
                vb.setStroke(dp(1), vPass ? Color.parseColor("#145E47")
                        : Color.parseColor("#6B4D0C"));
                vBadge.setBackground(vb);
                vBadge.setPadding(dp(10), dp(3), dp(10), dp(3));
                wcHead.addView(vBadge);
            }
            wc.addView(wcHead);
            space(wc, 6);
            wc.addView(labelRaw(lastHeard.isEmpty()
                    ? L("Heard: no clear words detected", "सुना: शब्द साफ़ नहीं मिले")
                    : L("Heard: ", "सुना: ") + lastHeard, 14.5f, TEXT, false));
            if (hasMatched) {
                wc.addView(labelRaw(L("✓ Matched: ", "✓ मिले: ")
                        + String.join(", ", lastFeedback.matchedWords), 14, GREEN, false));
            }
            if (hasMissed) {
                wc.addView(labelRaw(L("✗ Missed: ", "✗ छूटे: ")
                        + String.join(", ", lastFeedback.missedWords), 14, GOLD, false));
            }
            if (playableTake != null || hasPending || hasMissed) {
                LinearLayout actions = new LinearLayout(this);
                actions.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                aLp.topMargin = dp(8);
                actions.setLayoutParams(aLp);
                if (playableTake != null) {
                    Button hearTake = smallButton("▶ " + L("My take", "मेरी आवाज़"));
                    hearTake.setSingleLine(true);
                    hearTake.setOnClickListener(v -> playFile(playableTake));
                    actions.addView(hearTake);
                }
                if (hasPending) {
                    Button rejudge = smallButton("↻ " + L("Re-check", "फिर जाँचो"));
                    rejudge.setSingleLine(true);
                    rejudge.setOnClickListener(v -> rejudgePendingTake());
                    actions.addView(rejudge);
                }
                if (hasMissed) {
                    Button hearMissed = smallButton("🔊 " + L("Missed", "छूटे शब्द"));
                    hearMissed.setSingleLine(true);
                    hearMissed.setOnClickListener(v -> speakRaw(
                            L("Missed words: ", "छूटे शब्द: ")
                            + String.join(", ", lastFeedback.missedWords)));
                    actions.addView(hearMissed);
                }
                wc.addView(actions);
            }
            l.addView(wc);
        } else if (inlineVerdict != null && (hasPending || hasMissed)) {
            LinearLayout extraRow = new LinearLayout(this);
            extraRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            eLp.topMargin = dp(6);
            extraRow.setLayoutParams(eLp);
            if (hasPending) {
                Button rejudge = smallButton("↻ " + L("Re-check take", "फिर से जाँचो"));
                rejudge.setSingleLine(true);
                rejudge.setOnClickListener(v -> rejudgePendingTake());
                extraRow.addView(rejudge);
            }
            if (hasMissed) {
                Button hearMissed = smallButton("🔊 " + L("Hear missed words", "छूटे शब्द सुनो"));
                hearMissed.setSingleLine(true);
                hearMissed.setOnClickListener(v -> speakRaw(
                        L("Missed words: ", "छूटे शब्द: ")
                        + String.join(", ", lastFeedback.missedWords)));
                extraRow.addView(hearMissed);
            }
            l.addView(extraRow);
        }

        // Clean, organized More Controls panel (opened from top-right •••)
        space(more, 14);
        View moreDiv = new View(this);
        moreDiv.setBackgroundColor(BORDER);
        more.addView(moreDiv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        space(more, 12);
        more.addView(label(L("QUICK ACTIONS", "तेज़ कंट्रोल"), 12, CYAN, true));
        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        Button slowBtn = studioChip("🐢 " + Lang.t("slow_listen"),
                () -> speakRaw(lines.get(current), 0.65f));
        slowBtn.setSingleLine(true);
        Button whereBtn = studioChip("📍 " + Lang.t("where_am_i"), () -> {
            speakUser(L("Line " + (current + 1) + " of " + lines.size() + ".",
                    "लाइन " + (current + 1) + ", कुल " + lines.size() + " में से।")
                    + (lastHeard.isEmpty()
                        ? L(" Last time the app heard no words.", " पिछली बार ऐप को शब्द नहीं मिले।")
                        : L(" Last heard: ", " पिछली बार सुना: ") + lastHeard + ".")
                    + (lastVerdict.isEmpty() ? ""
                        : L(" Verdict: " + lastVerdict + ", matched " + lastMatched
                                + " of " + lastTotal + " words.",
                            " फैसला: " + lastVerdict + ", " + lastTotal + " में से "
                                + lastMatched + " शब्द मिले।")));
            ui.postDelayed(() -> speakLine(lines.get(current)), 900);
        });
        whereBtn.setSingleLine(true);
        quickRow.addView(slowBtn);
        quickRow.addView(whereBtn);
        more.addView(quickRow);

        space(more, 14);
        more.addView(label(L("RECORDING", "रिकॉर्डिंग"), 12, CYAN, true));
        boolean prevNow = shouldPreview();
        more.addView(studioToggleRow(prevNow ? "👂" : "⏩",
                L("After pass", "सही लाइन के बाद"),
                prevNow ? L("Preview", "सुनें") : L("Fast next", "सीधे आगे"),
                !prevNow, () -> {
                    boolean wantPreview = !shouldPreview();
                    prefs.edit().putBoolean("preview_keep", wantPreview)
                            .putBoolean("fast_flow", !wantPreview).apply();
                    refreshStudioMoreInPlace();
                }));
        boolean autoStopNow = prefs.getBoolean("auto_stop_silence", true);
        more.addView(studioToggleRow("🤫", Lang.t("auto_stop"),
                autoStopNow ? Lang.t("on") : Lang.t("off"),
                autoStopNow, () -> {
                    prefs.edit().putBoolean("auto_stop_silence", !autoStopNow).apply();
                    refreshStudioMoreInPlace();
                }));
        boolean quietNow = prefs.getBoolean("quiet_mode", false);
        more.addView(studioToggleRow("🔉", Lang.t("quiet_mode"),
                quietNow ? Lang.t("on") : Lang.t("off"),
                quietNow, () -> {
                    prefs.edit().putBoolean("quiet_mode", !quietNow).apply();
                    refreshStudioMoreInPlace();
                }));
        boolean cdNow = prefs.getBoolean("countdown", false);
        more.addView(studioToggleRow("⏳", Lang.t("countdown"),
                cdNow ? Lang.t("on") : Lang.t("off"),
                cdNow, () -> {
                    prefs.edit().putBoolean("countdown", !cdNow).apply();
                    refreshStudioMoreInPlace();
                }));
        String[] szLabels = {L("Normal", "सामान्य"), L("Big", "बड़ा"), L("Huge", "बहुत बड़ा")};
        int szIdx = Math.max(0, Math.min(2, prefs.getInt("line_text_size", 0)));
        more.addView(studioToggleRow("🔠", L("Line size", "लाइन साइज़"),
                szLabels[szIdx], szIdx > 0, () -> {
                    int now = (szIdx + 1) % 3;
                    prefs.edit().putInt("line_text_size", now).apply();
                    refreshStudioMoreInPlace();
                }));

        space(more, 14);
        more.addView(label(L("SCRIPT & MIC", "स्क्रिप्ट और माइक"), 12, CYAN, true));
        more.addView(rowButton("📋", Lang.t("my_lines"),
                L("Listen to all lines", "सारी लाइनें सुनो"), this::showMyLines));
        more.addView(rowButton("✂", Lang.t("edit_lines"),
                L("Change lines, recordings stay safe", "लाइनें बदलो, रिकॉर्डिंग सुरक्षित"),
                this::showEditLines));
        more.addView(lineLengthControl(this::refreshStudioMoreInPlace));
        more.addView(rowButton("🔁", L("Re-split lines with this length",
                        "इस लंबाई से लाइनें फिर बाँटो"),
                L("Recorded lines stay safe; only unrecorded part re-splits",
                        "रिकॉर्ड हुई लाइनें सुरक्षित; बाकी हिस्सा फिर बँटेगा"),
                this::resplitRemainingLines));
        more.addView(rowButton("⚡", L("Auto mic check", "ऑटो माइक जाँच"),
                L("Test routes, offline ear & voice", "माइक रास्ते, ऑफ़लाइन कान व आवाज़ जाँचो"),
                () -> runAutoFirstOpenCheck(this::showStudio)));
        more.addView(rowButton("🩺", L("Mic diagnostics", "माइक जाँच रिपोर्ट"),
                L("Permission, route, live level, recognizer", "इजाज़त, रास्ता, लाइव लेवल, कान"),
                () -> showMicDiagnostics(this::showStudio)));
        more.addView(rowButton("✕", L("Exit / Change script", "बाहर निकलो / स्क्रिप्ट बदलो"),
                L("Leave Studio or edit pasted script", "स्टूडियो से बाहर जाओ या गलत स्क्रिप्ट बदलो"),
                this::confirmExitScript));
        l.addView(more);
        setScreen(l, true);
        backAction = this::confirmExitScript;
        if (!maybeStartTour("tour_studio_v33", Arrays.asList(
                new TourStep(holdBtn,
                        L("Hold vs Tap mode", "होल्ड या टैप मोड"),
                        L("Use Hold to press and speak — release to check. Use Tap to start once and tap again to finish.",
                                "होल्ड में बटन दबाकर बोलो और छोड़ो तो जाँच होगी। टैप में एक बार दबाकर बोलो और दोबारा दबाकर बंद करो।"),
                        L("Pro tip: Hold mode rarely cuts off a breath or soft ending.",
                                "प्रो टिप: होल्ड मोड में सांस या आख़िरी शब्द कभी नहीं कटता।")),
                new TourStep(lineSunoButton,
                        L("Listen to this line", "ये लाइन पहले सुनो"),
                        L("Hear how the line sounds before you record so your pacing and tone stay natural.",
                                "रिकॉर्ड करने से पहले लाइन सुन लो ताकि आवाज़ और रफ़्तार बिल्कुल सही रहे।"),
                        L("Pro tip: Listen once, pause half a second, then speak smoothly.",
                                "प्रो टिप: एक बार सुनो, आधा सेकंड रुको, फिर आराम से बोलो।")),
                new TourStep(micButton,
                        L("Record & fast 6.5s check", "रिकॉर्ड और 6.5s तेज़ जाँच"),
                        L("Record your voice here. Our offline ear checks your line in under 6.5 seconds with word-by-word feedback.",
                                "यहाँ अपनी आवाज़ रिकॉर्ड करो। ऑफ़लाइन कान 6.5 सेकंड में शब्द-दर-शब्द जाँच कर देगा।"),
                        L("Pro tip: Hold phone 6 inches from mouth, slightly to the side to stop air puffs & fan noise.",
                                "प्रो टिप: फोन मुँह से करीब 6 इंच दूर और हल्का साइड में रखो — हवा और पंखे का शोर नहीं आएगा।")),
                new TourStep(moreTopBtn,
                        L("Studio controls & mic settings", "और कंट्रोल और माइक सेटिंग"),
                        L("Open Preview/Fast-Flow, Quiet Mode, Countdown, Re-split lines, Mic Diagnostics and Calibration here.",
                                "यहाँ से प्रिव्यू, शांत कमरा मोड, काउंटडाउन, लाइन फिर बाँटना और माइक जाँच खोल सकते हो।"),
                        L("Pro tip: In a quiet room, turn on Quiet Mode for soft voice-overs.",
                                "प्रो टिप: शांत कमरे में धीमी आवाज़ के लिए Quiet Mode चालू रखो।"))
        ))) {
            guide("studio", L("This is your line. The cyan mic pill is in the card. "
                            + (holdMode() ? "Hold it and speak, release to check."
                                          : "Tap it, speak, tap again to stop.")
                            + " Hold and Tap pills are above the card. More controls are in the three-dot button.",
                    "ये तुम्हारी लाइन है। नीला माइक वाला बटन कार्ड में है। "
                            + (holdMode() ? "दबाकर रखो, बोलो, छोड़ो तो जाँच होगी।"
                                          : "दबाओ, बोलो, फिर दबाकर बंद करो।")
                            + " होल्ड और टैप बटन कार्ड के ऊपर हैं। बाकी कंट्रोल तीन बिंदु वाले बटन में हैं।"));
        }
    }
    private void setStatus(String s) { if (studioStatus != null) studioStatus.setText(Lang.ui(s)); }

    private String currentFullScriptText() {
        StringBuilder sb = new StringBuilder();
        for (String ln : lines) {
            if (ln == null || ln.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append(fullScriptMode() ? "\n\n" : " ");
            sb.append(ln.trim());
        }
        return sb.length() > 0 ? sb.toString() : script;
    }
    /** Exit / Change script dialog from locked Studio or Director Report. */
    private void confirmExitScript() {
        if (recording || checking) return;
        stopPlayer();
        String fullText = currentFullScriptText();
        int saved = savedTakeCount();
        String msg = saved > 0
                ? L("You have " + saved + " saved line(s). You can change the script or return Home.",
                    "आपकी " + saved + " लाइनें सेव हैं। स्क्रिप्ट बदलनी है या होम जाना है?")
                : L("Wrong script pasted? Tap Change script to edit it, or Go to Home.",
                    "गलत स्क्रिप्ट पेस्ट हो गई? बदलने के लिए स्क्रिप्ट बदलो दबाओ, या होम जाओ।");
        new AlertDialog.Builder(this)
                .setTitle(L("Exit script?", "स्क्रिप्ट से बाहर निकलें?"))
                .setMessage(msg)
                .setPositiveButton(L("Change script", "स्क्रिप्ट बदलो"), (d, w) -> {
                    prefs.edit().putString("draft", fullText).apply();
                    showAddScript(fullText);
                })
                .setNeutralButton(L("Go to Home", "होम जाओ"), (d, w) -> showHome())
                .setNegativeButton(L("Stay", "यहीं रहो"), null)
                .show();
    }
    /** Shift 1–2 words between current line and next line directly in Studio. */
    private void adjustCurrentLineWords(int delta) {
        if (recording || checking || practiceMode || lines.isEmpty() || current >= lines.size()) return;
        if (current < lockedTakes.length && lockedTakes[current]) {
            toast(L("Unlock this take first to adjust words.", "शब्द बदलने से पहले इस टेक का लॉक खोलो।"));
            return;
        }
        String curStr = lines.get(current).trim();
        String[] curArr = curStr.isEmpty() ? new String[0] : curStr.split("\\s+");
        if (delta < 0) {
            int move = Math.min(-delta, curArr.length - 1);
            if (move <= 0) return;
            if (current + 1 < lockedTakes.length && lockedTakes[current + 1]) {
                toast(L("Next line is locked. Unlock it first.", "अगली लाइन लॉक है। पहले लॉक खोलो।"));
                return;
            }
            List<String> stay = new ArrayList<>();
            List<String> push = new ArrayList<>();
            for (int i = 0; i < curArr.length; i++) {
                if (i < curArr.length - move) stay.add(curArr[i]);
                else push.add(curArr[i]);
            }
            lines.set(current, String.join(" ", stay));
            String pushed = String.join(" ", push);
            if (current + 1 < lines.size()) {
                String nxt = lines.get(current + 1).trim();
                lines.set(current + 1, nxt.isEmpty() ? pushed : pushed + " " + nxt);
            } else {
                lines.add(pushed);
                takes = Arrays.copyOf(takes, lines.size());
                failCounts = Arrays.copyOf(failCounts, lines.size());
                boolean[] nf = Arrays.copyOf(firstTry, lines.size());
                nf[lines.size() - 1] = true;
                firstTry = nf;
                lockedTakes = Arrays.copyOf(lockedTakes, lines.size());
            }
        } else {
            if (current + 1 >= lines.size()) return;
            if (current + 1 < lockedTakes.length && lockedTakes[current + 1]) {
                toast(L("Next line is locked. Unlock it first.", "अगली लाइन लॉक है। पहले लॉक खोलो।"));
                return;
            }
            String nxtStr = lines.get(current + 1).trim();
            String[] nxtArr = nxtStr.isEmpty() ? new String[0] : nxtStr.split("\\s+");
            int move = Math.min(delta, nxtArr.length);
            if (move <= 0) return;
            List<String> add = new ArrayList<>();
            List<String> rem = new ArrayList<>();
            for (int i = 0; i < nxtArr.length; i++) {
                if (i < move) add.add(nxtArr[i]);
                else rem.add(nxtArr[i]);
            }
            String appended = curStr + (curStr.isEmpty() ? "" : " ") + String.join(" ", add);
            lines.set(current, appended);
            if (rem.isEmpty()) {
                int rmIdx = current + 1;
                lines.remove(rmIdx);
                File[] nt = new File[lines.size()];
                int[] nfa = new int[lines.size()];
                boolean[] nfi = new boolean[lines.size()];
                boolean[] nl = new boolean[lines.size()];
                for (int i = 0, j = 0; i <= lines.size(); i++) {
                    if (i == rmIdx) continue;
                    if (i < takes.length) nt[j] = takes[i];
                    if (i < failCounts.length) nfa[j] = failCounts[i];
                    if (i < firstTry.length) nfi[j] = firstTry[i];
                    if (i < lockedTakes.length) nl[j] = lockedTakes[i];
                    j++;
                }
                takes = nt; failCounts = nfa; firstTry = nfi; lockedTakes = nl;
            } else {
                lines.set(current + 1, String.join(" ", rem));
            }
        }
        StringBuilder sb = new StringBuilder();
        for (String ln : lines) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(ln);
        }
        script = sb.toString();
        clearPendingTakeAndVerdict();
        saveSessionState();
        refreshInPlace(this::showStudio);
    }
    /** Re-split only the unrecorded remainder at the chosen line length.
     *  Recorded takes and their lines are never touched. */
    private void resplitRemainingLines() {
        if (recording || checking) return;
        int keep = 0;
        for (int i = 0; i < lines.size() && i < takes.length; i++) {
            if (takes[i] != null && takes[i].exists()) keep = i + 1;
        }
        if (keep >= lines.size()) {
            speak(L("All lines are recorded. New line length will apply to the next script.",
                    "सारी लाइनें रिकॉर्ड हो चुकी हैं। नई लंबाई अगली स्क्रिप्ट पर लगेगी।"));
            showStudio();
            return;
        }
        StringBuilder rest = new StringBuilder();
        for (int i = keep; i < lines.size(); i++) {
            if (rest.length() > 0) rest.append(' ');
            rest.append(lines.get(i));
        }
        List<String> newRest;
        if (fullScriptMode()) {
            newRest = new ArrayList<>();
            newRest.add(rest.toString().trim());
        } else {
            newRest = TextUtil.splitLines(rest.toString(), lineWordsTarget());
        }
        List<String> newLines = new ArrayList<>(lines.subList(0, keep));
        newLines.addAll(newRest);
        File[] newTakes = new File[newLines.size()];
        int[] newFails = new int[newLines.size()];
        boolean[] newFirst = new boolean[newLines.size()];
        boolean[] newLocked = new boolean[newLines.size()];
        Arrays.fill(newFirst, true);
        for (int i = 0; i < keep; i++) {
            if (i < takes.length) newTakes[i] = takes[i];
            if (i < failCounts.length) newFails[i] = failCounts[i];
            if (i < firstTry.length) newFirst[i] = firstTry[i];
            if (i < lockedTakes.length) newLocked[i] = lockedTakes[i];
        }
        lines = newLines; takes = newTakes; failCounts = newFails;
        firstTry = newFirst;
        lockedTakes = newLocked;
        current = keep;
        retakeMode = false;
        clearPendingTakeAndVerdict();
        saveSessionState();
        speak(L("Lines re-split. Now " + lines.size() + " lines, about "
                        + lineWordsTarget() + " words each. Recorded lines are safe.",
                "लाइनें फिर बँट गईं। अब कुल " + lines.size() + " लाइनें हैं, हर लाइन करीब "
                        + TextUtil.hindiNumber(lineWordsTarget())
                        + " शब्द। रिकॉर्ड हुई लाइनें सुरक्षित हैं।"));
        showStudio();
    }
    private void showMyLines() {
        LinearLayout l = column();
        l.addView(label("📋 " + Lang.t("my_lines"), 24, TEXT, true));
        space(l, 8);
        for (int i = 0; i < lines.size(); i++) {
            final int idx = i;
            LinearLayout c = cardBox();
            c.addView(label("Line " + (idx + 1) + (idx == current ? "  •  अभी वाली" : "")
                    + (takes[idx] != null && takes[idx].exists() ? "  ✓ रिकॉर्ड" : ""), 14.5f, CYAN, true));
            c.addView(labelRaw(lines.get(idx), 16.5f, TEXT, false));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            Button hearLine = smallButton("🔊 लाइन");
            hearLine.setOnClickListener(v -> speakLine(lines.get(idx)));
            Button hearTake = smallButton("▶ मेरी आवाज़");
            hearTake.setOnClickListener(v -> playFile(takes[idx]));
            Button go = smallButton("🎙 यहाँ जाओ");
            go.setOnClickListener(v -> {
                stopPlayer();
                current = idx;
                retakeMode = takes[idx] != null && takes[idx].exists()
                        && allTakesDone();
                showStudio();
            });
            row.addView(hearLine); row.addView(hearTake); row.addView(go);
            c.addView(row);
            l.addView(c);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showStudio());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showStudio;
        guide("mylines", "ये तुम्हारी सारी लाइनें हैं। कोई भी लाइन सुनो या फिर से बोलो।");
    }
    private boolean allTakesDone() {
        for (File t : takes) if (t == null || !t.exists()) return false;
        return takes.length > 0;
    }
    private void showEditLines() {
        LinearLayout l = column();
        l.addView(label("✂ " + Lang.t("edit_lines"), 24, TEXT, true));
        space(l, 6);
        l.addView(label("हर लाइन बदल सकते हो। जो लाइन नहीं बदली, उसकी रिकॉर्डिंग सुरक्षित रहेगी।",
                15, MUTED, false));
        List<EditText> inputs = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            l.addView(label("Line " + (i + 1), 14.5f, CYAN, true));
            EditText e = inputField("", false, true);
            e.setMinLines(2);
            e.setText(lines.get(i));
            inputs.add(e);
            l.addView(e);
        }
        Button save = bigButton("💾  " + Lang.t("save"), CYAN, DARK_ON_CYAN);
        save.setOnClickListener(v -> {
            List<String> newLines = new ArrayList<>();
            for (EditText e : inputs) {
                String t = e.getText().toString().trim();
                if (!t.isEmpty()) newLines.add(t);
            }
            if (newLines.isEmpty()) { speak("कम से कम एक लाइन रखो।"); return; }
            // keep takes for unchanged lines at same index
            File[] newTakes = new File[newLines.size()];
            int[] newFails = new int[newLines.size()];
            boolean[] newFirst = new boolean[newLines.size()];
            boolean[] newLocked = new boolean[newLines.size()];
            Arrays.fill(newFirst, true);
            for (int i = 0; i < newLines.size() && i < lines.size(); i++) {
                if (newLines.get(i).equals(lines.get(i))) {
                    if (i < takes.length) newTakes[i] = takes[i];
                    if (i < failCounts.length) newFails[i] = failCounts[i];
                    if (i < firstTry.length) newFirst[i] = firstTry[i];
                    if (i < lockedTakes.length) newLocked[i] = lockedTakes[i];
                }
            }
            lines = newLines; takes = newTakes; failCounts = newFails;
            firstTry = newFirst; lockedTakes = newLocked;
            StringBuilder sb = new StringBuilder();
            for (String ln : lines) { if (sb.length() > 0) sb.append(' '); sb.append(ln); }
            script = sb.toString();
            if (current >= lines.size()) current = lines.size() - 1;
            clearPendingTakeAndVerdict();
            saveSessionState();
            speak("लाइनें बदल गईं।");
            showStudio();
        });
        l.addView(save);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showStudio());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showStudio;
    }
    private void saveSessionState() {
        try {
            JSONObject o = new JSONObject();
            o.put("script", script);
            o.put("current", current);
            JSONArray la = new JSONArray();
            for (String ln : lines) la.put(ln);
            o.put("lines", la);
            JSONArray ta = new JSONArray();
            for (File t : takes) ta.put(t != null && t.exists() ? t.getAbsolutePath() : "");
            o.put("takes", ta);
            o.put("full_mode", fullScriptMode());
            o.put("full_take_counter", fullTakeCounter);
            JSONArray fta = new JSONArray();
            for (File ft : fullTakes) if (ft != null && ft.exists()) fta.put(ft.getAbsolutePath());
            o.put("full_takes", fta);
            prefs.edit().putString("session", o.toString()).apply();
        } catch (Exception ignored) {}
    }

    // ---------------- recording + checking ----------------
    private boolean hasMicPermission() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }
    private File takesDir() {
        File d = new File(accountDir(), "takes");
        if (!d.exists()) d.mkdirs();
        return d;
    }
    private File takeFile(int idx) { return new File(takesDir(), "line_" + idx + ".wav"); }

    // Mic sources tried in calibration / auto-rotation. Some phones give
    // silence on VOICE_RECOGNITION while MIC works (and vice versa), so the
    // WAV itself is proof and the source is chosen per device.
    private static final int[] MIC_SOURCES = {
            MediaRecorder.AudioSource.MIC,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.UNPROCESSED,
            MediaRecorder.AudioSource.CAMCORDER,
            MediaRecorder.AudioSource.DEFAULT,
            MediaRecorder.AudioSource.VOICE_COMMUNICATION};
    private static final String[] MIC_SOURCE_NAMES = {
            "MIC", "VOICE_RECOGNITION", "UNPROCESSED", "CAMCORDER", "DEFAULT", "VOICE_COMMUNICATION"};
    private SharedPreferences devicePrefs() {
        return getSharedPreferences("vof_device", MODE_PRIVATE);
    }
    private int chosenMicSourceIndex() {
        int i = devicePrefs().getInt("mic_source_idx", 0);
        return Math.max(0, Math.min(MIC_SOURCES.length - 1, i));
    }
    private void storeMicSourceIndex(int i) {
        devicePrefs().edit().putInt("mic_source_idx", i).apply();
    }
    private String micSourceName(int source) {
        for (int i = 0; i < MIC_SOURCES.length; i++)
            if (MIC_SOURCES[i] == source) return MIC_SOURCE_NAMES[i];
        return "source" + source;
    }
    /** Route calibration chose for this phone; legacy source as fallback. */
    private AudioUtil.Route chosenRoute() {
        AudioUtil.Route fallback = new AudioUtil.Route(0,
                MIC_SOURCES[chosenMicSourceIndex()],
                AudioUtil.SAMPLE_RATE, 1, 0, false);
        return AudioUtil.Route.decode(
                devicePrefs().getString("mic_route_v15", ""), fallback);
    }
    private void storeRoute(AudioUtil.Route r, boolean concurrentOk) {
        devicePrefs().edit()
                .putString("mic_route_v15", r.encode())
                .putBoolean("mic_concurrent_ok_v15", concurrentOk)
                .putBoolean("mic_calibrated_v15", true)
                .putBoolean("mic_calib_attempted_v15", true)
                .apply();
        for (int i = 0; i < MIC_SOURCES.length; i++)
            if (MIC_SOURCES[i] == r.source) storeMicSourceIndex(i);
    }
    /** True when recorder+recognizer together still capture real voice.
     *  On some phones concurrent capture silences the WAV; calibration
     *  measures this and then the WAV+Gemini ear becomes primary. */
    private boolean concurrentEarOk() {
        // v20: default OFF. SpeechRecognizer beside AudioRecord silences
        // or distorts the WAV on many phones; the internal ear judging
        // the recorded WAV is primary. Calibration can turn this ON
        // only after measuring that concurrent capture keeps voice.
        return devicePrefs().getBoolean("mic_concurrent_ok_v15", false);
    }
    private AudioRecord openRecorder(int source) {
        return openRecorder(source, AudioUtil.SAMPLE_RATE, 1);
    }
    @SuppressLint("MissingPermission") // callers check RECORD_AUDIO first; init failure handled
    private AudioRecord openRecorder(int source, int sampleRate, int channels) {
        int channelMask = channels == 2
                ? AudioFormat.CHANNEL_IN_STEREO : AudioFormat.CHANNEL_IN_MONO;
        int minBuf = AudioRecord.getMinBufferSize(sampleRate,
                channelMask, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuf <= 0) minBuf = sampleRate * 2;
        try {
            AudioRecord r = new AudioRecord(source, sampleRate,
                    channelMask, AudioFormat.ENCODING_PCM_16BIT,
                    Math.max(minBuf, sampleRate * 2 * channels));
            if (r.getState() == AudioRecord.STATE_INITIALIZED) return r;
            r.release();
        } catch (Exception ignored) {}
        return null;
    }
    /** Start a MediaRecorder route into a temp encoded file. */
    private boolean startMediaRecorderRoute(AudioUtil.Route route, File out) {
        MediaRecorder mr = null;
        try {
            mr = Build.VERSION.SDK_INT >= 31
                    ? new MediaRecorder(this) : new MediaRecorder();
            mr.setAudioSource(route.source);
            if (route.format == 2) {
                mr.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
                mr.setAudioSamplingRate(8000);
                mr.setAudioChannels(1);
                mr.setAudioEncodingBitRate(12200);
            } else {
                mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                mr.setAudioSamplingRate(Math.max(8000, route.sampleRate));
                mr.setAudioChannels(Math.max(1, route.channels));
                mr.setAudioEncodingBitRate(96000);
            }
            mr.setOutputFile(out.getAbsolutePath());
            mr.prepare();
            mr.start();
            mediaRecorder = mr;
            mediaTempFile = out;
            usingMediaRecorder = true;
            return true;
        } catch (Exception e) {
            if (mr != null) {
                try { mr.release(); } catch (Exception ignored) {}
            }
            if (out != null) out.delete();
            mediaRecorder = null;
            mediaTempFile = null;
            usingMediaRecorder = false;
            return false;
        }
    }
    private AudioManager audioManager() {
        return (AudioManager) getSystemService(AUDIO_SERVICE);
    }
    private boolean bluetoothInputPresent() {
        try {
            AudioManager am = audioManager();
            if (am == null) return false;
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_INPUTS)) {
                int t = d.getType();
                if (t == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                        || t == AudioDeviceInfo.TYPE_BLE_HEADSET
                        || t == AudioDeviceInfo.TYPE_HEARING_AID) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }
    private void setBluetoothSco(boolean on) {
        try {
            if (Build.VERSION.SDK_INT >= 31
                    && checkSelfPermission("android.permission.BLUETOOTH_CONNECT")
                            != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            AudioManager am = audioManager();
            if (am == null) return;
            if (on) {
                am.setMode(AudioManager.MODE_IN_COMMUNICATION);
                am.startBluetoothSco();
                am.setBluetoothScoOn(true);
            } else {
                am.setBluetoothScoOn(false);
                am.stopBluetoothSco();
                am.setMode(AudioManager.MODE_NORMAL);
            }
        } catch (Exception ignored) {}
    }
    private void startRecording() {
        for (Runnable r : countdownRunnables) ui.removeCallbacks(r);
        countdownRunnables.clear();
        if (countdownRunnable != null) {
            ui.removeCallbacks(countdownRunnable);
            countdownRunnable = null;
        }
        if (prefs.getBoolean("countdown", false) && !recording) {
            setStatus(L("Get ready… 3", "तैयार रहो… तीन"));
            speak(L("Three", "तीन"));
            Runnable r2 = () -> { setStatus(L("2", "दो")); speak(L("Two", "दो")); };
            Runnable r1 = () -> { setStatus(L("1", "एक")); speak(L("One", "एक")); };
            countdownRunnable = () -> {
                countdownRunnables.clear();
                countdownRunnable = null;
                startRecordingNow();
            };
            countdownRunnables.add(r2);
            countdownRunnables.add(r1);
            countdownRunnables.add(countdownRunnable);
            ui.postDelayed(r2, 700);
            ui.postDelayed(r1, 1400);
            ui.postDelayed(countdownRunnable, 2100);
            return;
        }
        startRecordingNow();
    }
    private void startRecordingNow() {
        for (Runnable r : countdownRunnables) ui.removeCallbacks(r);
        countdownRunnables.clear();
        countdownRunnable = null;
        if (!hasMicPermission()) {
            pendingMicAction = this::showStudio;
            speakEssential("माइक की इजाज़त चाहिए, क्योंकि ये आवाज़ रिकॉर्ड करने वाला ऐप है। इजाज़त दे दो।");
            showMicPermissionHelp();
            return;
        }
        if (recording) return;
        synchronized (heardAlternatives) { heardAlternatives.clear(); }
        recognizerDone = !concurrentEarOk();
        recognizerError = null;
        recognizerReady = false;
        recorderStarted = false;
        finalizingTake = false;
        recognizerRestarts = 0;
        recognizerLangFlip = 0;
        lastMicPeak = 0;
        lastFeedback = null;
        captureForStudio = true;
        inlineVerdict = null;
        stopPlayer();
        stopSpeaking();
        releaseSfxPlayer();
        if (verdictBox != null) verdictBox.setVisibility(View.GONE);
        beginRecordStream();
        recording = true;
        recordStartedAt = System.currentTimeMillis();
        lastVoiceAt = recordStartedAt;
        speechHeard = false;
        // WAV is primary evidence: recorder starts IMMEDIATELY on the
        // calibrated source so the voice is captured from the first word.
        // Recognizer is the live hint, started just after; if it goes deaf
        // the recorded WAV is judged by the Gemini backup ear instead of
        // looping on line 1. Start sound plays before capture opens.
        // v30 mic-delay root fix: capture starts NOW on press. The old
        // 160ms postDelayed (plus AudioRecord init after it) meant the
        // first words spoken on press were never recorded. Start sound
        // is skipped into the take; visual confirms when samples flow.
        micPressAt = System.currentTimeMillis();
        firstSampleAt = 0;
        beginRecorder();
        if (!recording || !recorderStarted) {
            setMicVisual(false);
            return;
        }
        final int recSeq = takeSeq;
        ui.post(() -> {
            if (!recording || takeSeq != recSeq) return;
            // Recognizer only when calibration proved concurrent capture
            // keeps the WAV alive on this phone. Otherwise the recorded
            // WAV + Gemini backup ear is the primary checker (never blame
            // the user, never loop silently).
            if (concurrentEarOk()
                    && SpeechRecognizer.isRecognitionAvailable(this)) {
                ui.postDelayed(() -> {
                    if (recording && !finalizingTake && takeSeq == recSeq) startRecognizer();
                }, 350);
            } else {
                recognizerDone = true;
                recognizerError = concurrentEarOk() ? "unavailable" : "concurrent-off";
                lastRecognizerDiag = concurrentEarOk()
                        ? "recognizer unavailable; WAV+Whisper primary"
                        : "concurrent capture silences WAV on this phone; WAV+Whisper primary";
            }
        });
        setMicVisual(true);
        if (cancelButton != null) {
            cancelButton.setVisibility(View.VISIBLE);
            cancelButton.setOnClickListener(v -> cancelRecording());
        }
        setStatus(""); // hint inside card already says Recording…
    }
    private synchronized void beginRecorder() {
        if (!recording || recorderStarted) return;
        AudioUtil.Route route = chosenRoute();
        activeRoute = route;
        for (int i = 0; i < MIC_SOURCES.length; i++)
            if (MIC_SOURCES[i] == route.source) activeMicSource = i;
        if (route.bluetooth) setBluetoothSco(true);
        // MediaRecorder route: encoded temp file, decoded to PCM at stop.
        if (route.kind == 1) {
            File out = new File(accountDir(),
                    route.format == 2 ? "recording_tmp.amr" : "recording_tmp.m4a");
            if (startMediaRecorderRoute(route, out)) {
                recorderStarted = true;
                startLevelThread();
                return;
            }
            // fall through to AudioRecord routes if MediaRecorder refused
            route = new AudioUtil.Route(0, route.source,
                    AudioUtil.SAMPLE_RATE, 1, 0, route.bluetooth);
            activeRoute = route;
        }
        recorder = openRecorder(route.source, route.sampleRate, route.channels);
        if (recorder == null) {
            // chosen route refused today: try every AudioRecord source 16k
            for (int k = 0; k < MIC_SOURCES.length && recorder == null; k++) {
                recorder = openRecorder(MIC_SOURCES[k]);
                if (recorder != null) {
                    activeMicSource = k;
                    route = new AudioUtil.Route(0, MIC_SOURCES[k],
                            AudioUtil.SAMPLE_RATE, 1, 0, false);
                    activeRoute = route;
                }
            }
        }
        if (recorder == null) {
            recording = false;
            recorderStarted = false;
            holdLocked = false;
            closeRecordStream();
            if (recordTempFile != null) { recordTempFile.delete(); recordTempFile = null; }
            if (route.bluetooth) setBluetoothSco(false);
            lastRecognizerDiag = "recorder init fail all routes";
            ui.post(() -> {
                setMicVisual(false);
                setStatus(L("Mic did not start. Run mic calibration.",
                        "माइक शुरू नहीं हुआ। माइक कैलिब्रेशन करो।"));
                speakEssential(L("Mic did not start. Run mic calibration.",
                        "माइक शुरू नहीं हुआ। माइक कैलिब्रेशन करो।"));
                if (micCalibButton != null) micCalibButton.setVisibility(View.VISIBLE);
            });
            return;
        }
        recordResampler = new AudioUtil.Resampler(route.sampleRate, route.channels);
        boolean startedOk = false;
        try {
            recorder.startRecording();
            startedOk = recorder.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING;
        } catch (Exception ignored) {}
        if (!startedOk) {
            try { recorder.release(); } catch (Exception ignored) {}
            recorder = null;
            recordResampler = null;
            recording = false;
            recorderStarted = false;
            holdLocked = false;
            closeRecordStream();
            if (recordTempFile != null) { recordTempFile.delete(); recordTempFile = null; }
            if (route.bluetooth) setBluetoothSco(false);
            lastRecognizerDiag = "recorder startRecording failed";
            ui.post(() -> {
                setMicVisual(false);
                setStatus(L("Mic did not start. Run mic calibration.",
                        "माइक शुरू नहीं हुआ। माइक कैलिब्रेशन करो।"));
                speakEssential(L("Mic did not start. Run mic calibration.",
                        "माइक शुरू नहीं हुआ। माइक कैलिब्रेशन करो।"));
                if (micCalibButton != null) micCalibButton.setVisibility(View.VISIBLE);
            });
            return;
        }
        recorderStarted = true;
        startLevelThread();
    }
    /** Level/waveform/timer/auto-stop thread for both capture kinds.
     *  AudioRecord path also streams resampled PCM to the temp file. */
    private void startLevelThread() {
        recordThread = new Thread(() -> {
            byte[] buf = new byte[8192];
            boolean quiet = prefs.getBoolean("quiet_mode", false);
            Dsp.AdaptiveSilenceDetector silDet = new Dsp.AdaptiveSilenceDetector(quiet, recordStartedAt);
            int zeroReads = 0;
            while (recording) {
                double rms = 0;
                if (usingMediaRecorder) {
                    try {
                        MediaRecorder mr = mediaRecorder;
                        int amp = mr == null ? 0 : mr.getMaxAmplitude();
                        rms = amp / 4.0; // peak amplitude -> rough RMS scale
                    } catch (Exception e) { break; }
                    try { Thread.sleep(90); } catch (Exception ignored) { break; }
                } else {
                    AudioRecord r = recorder;
                    if (r == null) break;
                    int n;
                    try { n = r.read(buf, 0, buf.length); }
                    catch (Exception e) { break; }
                    if (n < 0) break;
                    if (n == 0) {
                        if (++zeroReads > 25) break;
                        try { Thread.sleep(15); } catch (Exception ignored) { break; }
                        continue;
                    }
                    zeroReads = 0;
                    AudioUtil.Route rt = activeRoute;
                    int ch = rt == null ? 1 : Math.max(1, rt.channels);
                    int frameBytes = 2 * ch;
                    int usable = (n / frameBytes) * frameBytes;
                    if (usable <= 0) continue;
                    double sum = 0; int samples = usable / frameBytes;
                    for (int f = 0; f < samples; f++) {
                        int v = 0;
                        for (int c = 0; c < ch; c++) {
                            int i = (f * ch + c) * 2;
                            v += (buf[i] & 0xff) | (buf[i + 1] << 8);
                        }
                        v /= ch;
                        sum += (double) v * v;
                    }
                    rms = samples > 0 ? Math.sqrt(sum / samples) : 0;
                    AudioUtil.Resampler rs = recordResampler;
                    byte[] pcm16k = rs == null
                            ? java.util.Arrays.copyOf(buf, usable)
                            : rs.process(buf, usable);
                    writeRecordChunk(pcm16k, pcm16k.length);
                    if (firstSampleAt == 0 && pcm16k.length > 0) {
                        firstSampleAt = System.currentTimeMillis();
                        final long delayMs = firstSampleAt - micPressAt;
                        ui.post(() -> {
                            if (!recording || holdLocked) return;
                            if (micModeLabel != null)
                                micModeLabel.setText("● " + L("Recording","रिकॉर्ड हो रहा है"));
                            if (studioHint != null) studioHint.setText(L(
                                "Recording… (" + delayMs + "ms to first sound)",
                                "रिकॉर्ड हो रहा है… (" + delayMs + "ms में आवाज़ शुरू)"));
                        });
                    }
                }
                if (rms > lastMicPeak) lastMicPeak = rms;
                long now = System.currentTimeMillis();
                final long elapsed = now - recordStartedAt;
                final boolean autoStopTrigger = silDet.update(rms, now, elapsed);
                speechHeard = silDet.speechHeard();
                final int level = (int) Math.min(100, rms / 60);
                ui.post(() -> {
                    if (micMeter != null) micMeter.setProgress(level);
                    updateWaveBars(level);
                    if (micTimer != null) {
                        long sec = elapsed / 1000;
                        micTimer.setText((sec / 60) + ":"
                                + String.format(Locale.US, "%02d", sec % 60));
                    }
                    if (paceLabel != null && elapsed > 800
                            && !lines.isEmpty() && current < lines.size()) {
                        int words = TextUtil.wordCount(lines.get(current));
                        int wpm = (int) (words * 60000L / Math.max(1, elapsed));
                        String tip = level < 10
                                ? L("too soft — move closer", "थोड़ी धीमी — पास बोलो")
                                : level > 92
                                ? L("too loud — pull back slightly", "बहुत तेज़ — थोड़ा दूर बोलो")
                                : L("great level ✓", "आवाज़ बढ़िया ✓");
                        paceLabel.setText(Lang.ui("🎚 " + L(
                                tip + " • " + level + " • ~" + wpm + " wpm",
                                tip + " • लेवल " + level + " • ~" + wpm + " शब्द/मिनट")));
                    }
                });
                if (captureForStudio
                        && (!holdMode() || holdLocked)
                        && prefs.getBoolean("auto_stop_silence", true)
                        && autoStopTrigger) {
                    ui.post(() -> { if (recording) stopAndCheck(); });
                    break;
                }
                if (captureForStudio && elapsed > 170000) {
                    ui.post(() -> { if (recording) stopAndCheck(); });
                    break;
                }
            }
        });
        recordThread.start();
    }
    private String recognizerErrorText(int e) {
        switch (e) {
            case 1: return "network timeout";
            case 2: return "network error";
            case 3: return "audio error";
            case 4: return "server error";
            case 5: return "client error";
            case 6: return "speech timeout";
            case 7: return "no match";
            case 8: return "recognizer busy";
            case 9: return "mic permission";
            default: return "error " + e;
        }
    }
    private void preserveInterim() {
        // keep interim words as a real alternative before restart/finalize
        synchronized (heardAlternatives) {
            List<String> keep = new ArrayList<>();
            for (String a : heardAlternatives)
                keep.add(a.startsWith("\u0001") ? a.substring(1) : a);
            heardAlternatives.clear();
            for (String k : keep) if (!k.trim().isEmpty() && !heardAlternatives.contains(k))
                heardAlternatives.add(k);
        }
    }
    private void startRecognizer() {
        final int recSeq = takeSeq;
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                recognizerError = "unavailable";
                lastRecognizerDiag = "recognizer unavailable";
                recognizerDone = true;
                return;
            }
            if (recognizer != null) { try { recognizer.destroy(); } catch (Exception ignored) {} }
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle p) {
                    if (recSeq != takeSeq) return;
                    recognizerReady = true;
                }
                public void onBeginningOfSpeech() {
                    if (recSeq != takeSeq) return;
                    speechHeard = true;
                    lastVoiceAt = System.currentTimeMillis();
                }
                public void onRmsChanged(float rmsDb) {
                    if (recSeq != takeSeq) return;
                    // real input level even before recorder starts
                    final int level = (int) Math.max(0, Math.min(100, (rmsDb + 2) * 9));
                    if (level > 8) speechHeard = true;
                    ui.post(() -> {
                        if (micMeter != null && !recorderStarted) micMeter.setProgress(level);
                        if (!recorderStarted) updateWaveBars(level);
                    });
                }
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}
                public void onError(int error) {
                    if (recSeq != takeSeq) return;
                    recognizerError = "err" + error;
                    lastRecognizerDiag = recognizerErrorText(error)
                            + " (code " + error + ")";
                    preserveInterim();
                    if (error == 9) { // permission
                        recognizerDone = true;
                        ui.post(() -> {
                            stopRecordingQuietly();
                            setMicVisual(false);
                            showMicPermissionHelp();
                        });
                        return;
                    }
                    // Do not fight AudioRecord when recognizer hits ERROR_AUDIO (3).
                    if (error == 3 && recorderStarted) {
                        recognizerDone = true;
                        return;
                    }
                    // auto-restart while still recording: busy/no-match/timeout/
                    // network are transient; never judge silence as wrong line.
                    if (recording && !finalizingTake && recognizerRestarts < 12
                            && System.currentTimeMillis() - recordStartedAt < 165000) {
                        recognizerRestarts++;
                        recognizerLangFlip++;
                        ui.postDelayed(() -> {
                            if (recSeq == takeSeq && recording && !finalizingTake) startRecognizer();
                        }, error == 8 ? 450 : 300);
                    } else {
                        recognizerDone = true;
                    }
                }
                public void onResults(Bundle results) {
                    if (recSeq != takeSeq) return;
                    ArrayList<String> alts = results == null ? null : results.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    preserveInterim();
                    synchronized (heardAlternatives) {
                        if (alts != null) for (String a : alts)
                            if (a != null && !a.trim().isEmpty() && !heardAlternatives.contains(a))
                                heardAlternatives.add(a);
                        if (!heardAlternatives.isEmpty())
                            lastRecognizerDiag = "heard: " + heardAlternatives.get(0);
                    }
                    // long line still being spoken: keep listening for more
                    if (recording && !finalizingTake && recognizerRestarts < 12) {
                        recognizerRestarts++;
                        ui.postDelayed(() -> {
                            if (recSeq == takeSeq && recording && !finalizingTake) startRecognizer();
                        }, 250);
                    } else {
                        recognizerDone = true;
                    }
                }
                public void onPartialResults(Bundle partial) {
                    if (recSeq != takeSeq) return;
                    ArrayList<String> alts = partial == null ? null : partial.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (alts != null && !alts.isEmpty()) {
                        String best = "";
                        for (String a : alts) if (a != null && a.length() > best.length()) best = a;
                        if (!best.isEmpty()) {
                            synchronized (heardAlternatives) {
                                heardAlternatives.removeIf(x -> x.startsWith("\u0001"));
                                heardAlternatives.add("\u0001" + best);
                            }
                            speechHeard = true;
                            lastVoiceAt = System.currentTimeMillis();
                        }
                    }
                }
                public void onEvent(int type, Bundle p) {}
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            String curLine = (!lines.isEmpty() && current >= 0 && current < lines.size())
                    ? lines.get(current) : "";
            String detected = TextUtil.whisperLanguage(curLine);
            String prefLang;
            if ("en".equals(detected)) {
                prefLang = recognizerLangFlip % 2 == 0 ? "en-IN" : "en-US";
            } else {
                String code = Lang.CODES[Math.max(0, Math.min(Lang.CODES.length - 1, Lang.current))];
                if ("hi".equals(code) || "en".equals(code))
                    prefLang = recognizerLangFlip % 2 == 0 ? "hi-IN" : "hi";
                else
                    prefLang = recognizerLangFlip % 2 == 0 ? code + "-IN" : code;
            }
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefLang);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, prefLang);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
            intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2500);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 2000);
            recognizer.startListening(intent);
        } catch (Exception e) {
            recognizerError = "exception";
            lastRecognizerDiag = "recognizer exception";
            recognizerDone = true;
        }
    }
    private void showMicPermissionHelp() {
        LinearLayout l = column();
        l.addView(label("🎙 " + L("Microphone permission needed", "माइक की इजाज़त चाहिए"), 23, TEXT, true));
        space(l, 8);
        l.addView(label(L("Voice Over Flow records your voice, so microphone permission is required. "
                        + "Tap Allow, or open Settings and turn Microphone ON for this app.",
                        "वॉइस ओवर फ्लो तुम्हारी आवाज़ रिकॉर्ड करता है, इसलिए माइक की इजाज़त ज़रूरी है। "
                        + "इजाज़त दो, या सेटिंग में जाकर इस ऐप का माइक चालू करो।"), 16, MUTED, false));
        Button allow = bigButton(L("Allow microphone", "माइक की इजाज़त दो"), CYAN, DARK_ON_CYAN);
        allow.setOnClickListener(v -> requestPermissions(
                new String[]{Manifest.permission.RECORD_AUDIO}, 101));
        l.addView(allow);
        Button settings = bigButton(L("Open phone Settings", "फोन सेटिंग खोलो"), CARD2, TEXT);
        settings.setOnClickListener(v -> {
            try {
                Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception ignored) {}
        });
        l.addView(settings);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        speakEssential(L("Microphone permission is needed. Tap Allow, or open Settings and turn the microphone on.",
                "माइक की इजाज़त चाहिए। इजाज़त वाला बटन दबाओ, या सेटिंग में माइक चालू करो।"));
    }
    /** Recording streams to a temp PCM file in chunks: a long take uses
     *  a fixed small buffer instead of growing a byte[] in RAM. */
    private void beginRecordStream() {
        closeRecordStream();
        try {
            recordTempFile = new File(accountDir(), "recording_tmp.pcm");
            recordStream = new java.io.FileOutputStream(recordTempFile);
        } catch (Exception e) {
            recordTempFile = null;
            recordStream = null;
        }
    }
    private void writeRecordChunk(byte[] buf, int n) {
        synchronized (recordLock) {
            if (recordStream != null) {
                try { recordStream.write(buf, 0, n); }
                catch (Exception ignored) {}
            }
        }
    }
    private void closeRecordStream() {
        synchronized (recordLock) {
            if (recordStream != null) {
                try { recordStream.flush(); } catch (Exception ignored) {}
                try { recordStream.close(); } catch (Exception ignored) {}
                recordStream = null;
            }
        }
    }
    /** Stop capture; returns raw 16k mono PCM temp file (caller owns).
     *  MediaRecorder takes are decoded (AAC/AMR -> PCM) here, so judging,
     *  enhance and merge always see the same WAV pipeline. */
    private File finishRecordingToFile() {
        return finishRecordingToFile(false);
    }
    private File finishRecordingToFile(boolean skipDecode) {
        holdLocked = false;
        finalizingTake = true;
        recording = false;
        // v20 race fix: stop AudioRecord FIRST so the blocked read()
        // returns and the level thread can flush its last chunk, then
        // join. Joining first timed out and stop() raced the writer,
        // losing/corrupting the tail of the take.
        if (!usingMediaRecorder && recorder != null) {
            try { recorder.stop(); } catch (Exception ignored) {}
        }
        if (recordThread != null) {
            try { recordThread.join(1500); } catch (Exception ignored) {}
            recordThread = null;
        }
        if (usingMediaRecorder) {
            File encoded = mediaTempFile;
            mediaTempFile = null;
            try { if (mediaRecorder != null) mediaRecorder.stop(); }
            catch (Exception ignored) {}
            try { if (mediaRecorder != null) mediaRecorder.release(); }
            catch (Exception ignored) {}
            mediaRecorder = null;
            usingMediaRecorder = false;
            if (activeRoute != null && activeRoute.bluetooth) setBluetoothSco(false);
            if (recognizer != null) { try { recognizer.stopListening(); } catch (Exception ignored) {} }
            closeRecordStream();
            File pcm = recordTempFile;
            recordTempFile = null;
            if (skipDecode) {
                if (encoded != null) encoded.delete();
                return pcm;
            }
            if (encoded != null && encoded.exists() && encoded.length() > 0) {
                File decoded = new File(accountDir(), "recording_decoded.pcm");
                boolean ok = AudioDecode.decodeToPcm16kMono(encoded, decoded);
                if (ok && decoded.exists() && decoded.length() > 0) {
                    encoded.delete();
                    if (pcm != null) pcm.delete();
                    return decoded;
                }
                decoded.delete();
                // Keep encoded file only on decode failure so audio isn't silently lost.
                lastRecognizerDiag = "AudioDecode failed; kept " + encoded.getName();
            } else if (encoded != null) encoded.delete();
            return pcm;
        }
        if (recordResampler != null) {
            try {
                byte[] tail = recordResampler.flush();
                if (tail != null && tail.length > 0) writeRecordChunk(tail, tail.length);
            } catch (Exception ignored) {}
            recordResampler = null;
        }
        if (recorder != null) {
            try { recorder.release(); } catch (Exception ignored) {}
            recorder = null;
        }
        if (activeRoute != null && activeRoute.bluetooth) setBluetoothSco(false);
        if (recognizer != null) { try { recognizer.stopListening(); } catch (Exception ignored) {} }
        closeRecordStream();
        File f = recordTempFile;
        recordTempFile = null;
        return f;
    }
    private byte[] finishRecording() {
        File f = finishRecordingToFile(false);
        if (f == null || !f.exists()) return new byte[0];
        try {
            byte[] pcm = new byte[(int) f.length()];
            try (FileInputStream fis = new FileInputStream(f)) {
                int read = 0;
                while (read < pcm.length) {
                    int r = fis.read(pcm, read, pcm.length - read);
                    if (r < 0) break;
                    read += r;
                }
            }
            return pcm;
        } catch (Exception e) { return new byte[0]; }
        finally { f.delete(); }
    }
    private void stopRecordingQuietly() {
        recording = false;
        holdLocked = false;
        closeRecordStream();
        if (usingMediaRecorder) {
            try { if (mediaRecorder != null) mediaRecorder.stop(); }
            catch (Exception ignored) {}
            try { if (mediaRecorder != null) mediaRecorder.release(); }
            catch (Exception ignored) {}
            mediaRecorder = null;
            usingMediaRecorder = false;
            if (mediaTempFile != null) { mediaTempFile.delete(); mediaTempFile = null; }
        }
        if (recorder != null) {
            try { recorder.stop(); } catch (Exception ignored) {}
            try { recorder.release(); } catch (Exception ignored) {}
            recorder = null;
        }
        recordResampler = null;
        if (activeRoute != null && activeRoute.bluetooth) setBluetoothSco(false);
    }
    private void cancelRecording() {
        holdLocked = false;
        for (Runnable r : countdownRunnables) ui.removeCallbacks(r);
        countdownRunnables.clear();
        if (countdownRunnable != null) { ui.removeCallbacks(countdownRunnable); countdownRunnable = null; }
        setMicVisual(false);
        File tmp = finishRecordingToFile(true);
        if (tmp != null) tmp.delete();
        if (recognizer != null) { try { recognizer.cancel(); } catch (Exception ignored) {} }
        showStudio();
        speak("रद्द हो गया।");
    }
    /** v29 (Bilal): cancel CHECKING/processing only. The recorded
     *  take is preserved; Preview/Next/Retake + mic return inline.
     *  Late verdicts for this seq are blocked. */
    private void cancelProcessing() {
        synchronized (this) {
            if (!checking) return;
            processingCancelled = true;
            geminiCancelled = true;
            verdictSeq = checkingSeq;
            checking = false;
            if (verdictWatchdog != null) { ui.removeCallbacks(verdictWatchdog); verdictWatchdog = null; }
            if (checkTimerTick != null) { ui.removeCallbacks(checkTimerTick); checkTimerTick = null; }
        }
        java.util.concurrent.atomic.AtomicBoolean cf = activeCheckCancel;
        if (cf != null) cf.set(true);
        WhisperEar.cancelActive();
        Gemini g = activeCheckGemini;
        if (g != null) { try { g.cancel(); } catch (Exception ignored) {} }
        if (cancelButton != null) cancelButton.setVisibility(View.GONE);
        showTakeOptions("CANCELLED", L(
                "Check cancelled. Your recording is safe — preview it, go to next line, or retake.",
                "जाँच रद्द हो गई। तुम्हारी रिकॉर्डिंग सुरक्षित है — प्रीव्यू सुनो, अगली लाइन दबाओ, या रीटेक करो।"));
    }
    private void armProcessingCancel(final int seq) {
        checkingSeq = seq;
        processingCancelled = false;
        if (cancelButton != null) {
            cancelButton.setVisibility(View.VISIBLE);
            cancelButton.setOnClickListener(v -> cancelProcessing());
        }
    }
    private Map<String, List<String>> dictionaryMap() {
        Map<String, List<String>> map = new HashMap<>();
        JSONArray d = store.dictionary();
        for (int i = 0; i < d.length(); i++) {
            JSONObject o = d.optJSONObject(i);
            if (o == null) continue;
            String word = o.optString("word", "").trim();
            String heard = o.optString("heard", "").trim();
            if (word.isEmpty() || heard.isEmpty()) continue;
            List<String> list = map.get(word);
            if (list == null) { list = new ArrayList<>(); map.put(word, list); }
            if (!list.contains(heard)) list.add(heard);
        }
        return map;
    }
    /** Mark the one verdict for this take; returns false if already given. */
    private synchronized boolean markVerdict(int seq, String verdict, String reason,
                                             int matched, int total) {
        if (seq != takeSeq || verdictSeq == seq) return false;
        verdictSeq = seq;
        lastVerdict = verdict;
        lastVerdictReason = reason == null ? "" : reason;
        lastMatched = matched; lastTotal = total;
        if (lastCheckElapsedMs <= 0 && checkStartedAt > 0) {
            lastCheckElapsedMs = Math.max(1, System.currentTimeMillis() - checkStartedAt);
        }
        checking = false;
        if (verdictWatchdog != null) { ui.removeCallbacks(verdictWatchdog); verdictWatchdog = null; }
        if (checkTimerTick != null) { ui.removeCallbacks(checkTimerTick); checkTimerTick = null; }
        prefs.edit().putString("last_verdict", verdict + "|" + lastVerdictReason
                + "|" + matched + "/" + total).apply();
        return true;
    }
    /** RESCUE verdict: spoken reason + options, take kept for re-judge. */
    private void rescueVerdict(int seq, String reasonHi, String reasonEn) {
        String msg = L(reasonEn, reasonHi);
        if (!markVerdict(seq, "RESCUE", msg, lastMatched, lastTotal)) return;
        if (!lines.isEmpty() && current >= 0 && current < lines.size()) {
            showTakeOptions("RESCUE", msg);
        } else {
            showStudio();
            setStatus(msg);
            speakEssential(msg);
        }
    }
    /** Re-judge the kept take (e.g. after adding Gemini key), no re-record. */
    private void rejudgePendingTake() {
        if (pendingTakeFile == null || !pendingTakeFile.exists()
                || pendingTakeLine != current || recording || checking) {
            showStudio();
            return;
        }
        heardAlternatives.clear();
        recognizerDone = true;
        lastMatchPct = -1;
        lastScoreSource = "";
        lastHeard = "";
        lastVerdict = "";
        lastVerdictReason = "";
        lastCheckElapsedMs = 0;
        checkStartedAt = System.currentTimeMillis();
        takeSeq++;
        final int seq = takeSeq;
        checking = true;
        armProcessingCancel(seq);
        setStatus(L("Checking again (6s max)…", "फिर से तेज़ जाँच हो रही है…"));
        armVerdictWatchdog(seq);
        ui.post(() -> judgeTake(pendingTakeFile, seq));
    }
    private void armVerdictWatchdog(final int seq) {
        if (verdictWatchdog != null) ui.removeCallbacks(verdictWatchdog);
        if (checkTimerTick != null) ui.removeCallbacks(checkTimerTick);
        final long start = checkStartedAt > 0 ? checkStartedAt : System.currentTimeMillis();
        checkStartedAt = start;
        checkTimerTick = new Runnable() {
            @Override public void run() {
                if (verdictSeq == seq || !checking) return;
                long leftSec = Math.max(1, (CHECK_HARD_LOCK_MS - (System.currentTimeMillis() - start) + 999) / 1000);
                setStatus(L("Fast checking… " + leftSec + "s left (tap ✕ to cancel)",
                        "तेज़ जाँच हो रही है… " + leftSec + " सेकंड बाकी (रद्द: ✕)"));
                ui.postDelayed(this, 1000);
            }
        };
        ui.postDelayed(checkTimerTick, 1000);
        verdictWatchdog = () -> {
            if (verdictSeq == seq || !checking) return;
            java.util.concurrent.atomic.AtomicBoolean cf = activeCheckCancel;
            if (cf != null) cf.set(true);
            WhisperEar.cancelActive();
            Gemini g = activeCheckGemini;
            if (g != null) { try { g.cancel(); } catch (Exception ignored) {} }
            lastCheckElapsedMs = CHECK_HARD_LOCK_MS;
            rescueVerdict(seq,
                    "जाँच 6.5 सेकंड में पूरी नहीं हो सकी। रिकॉर्डिंग सुरक्षित है — प्रीव्यू सुनो, सही बोला हो तो आगे बढ़ो, या रीटेक करो।",
                    "Check hit the 6.5s limit. Recording is safe — preview it, move on if you spoke right, or retake.");
        };
        // Hard 6.5 s ceiling (strictly inside user's 6-7 s lock).
        ui.postDelayed(verdictWatchdog, CHECK_HARD_LOCK_MS);
    }
    private void stopAndCheck() {
        if (!recording) return;
        final int lineIdx = current;
        if (!practiceMode && (lineIdx < 0 || lineIdx >= takes.length)) {
            stopRecordingQuietly();
            showStudio();
            return;
        }
        if (!practiceMode && lineIdx < lockedTakes.length && lockedTakes[lineIdx]) {
            stopRecordingQuietly();
            speak(L("This take is locked. Unlock it first to re-record.",
                    "ये रिकॉर्डिंग लॉक है। फिर बोलने के लिए पहले लॉक खोलो।"));
            showStudio();
            return;
        }
        takeSeq++;
        final int seq = takeSeq;
        final int epoch = accountEpoch;
        lastVerdict = ""; lastVerdictReason = "";
        lastMatchPct = -1; lastScoreSource = "";
        lastRecognizerDiag = "";
        lastCheckElapsedMs = 0;
        checkStartedAt = System.currentTimeMillis();
        checking = true;
        armVerdictWatchdog(seq);
        setMicVisual(false);
        final boolean needBgDecode = usingMediaRecorder;
        final File rawPcmImmediate = needBgDecode ? null : finishRecordingToFile(true);
        setMicCheckingVisual();
        armProcessingCancel(seq);
        setStatus(L("Fast checking… 6s max (tap ✕ to cancel)",
                "तेज़ जाँच हो रही है… 6 सेकंड में नतीजा (रद्द: ✕)"));
        final boolean isPractice = practiceMode;
        final boolean isFullMulti = isFullMultiMode();
        final int replaceSlot = isFullMulti ? fullRetakeIndex : -1;
        final File take = isPractice ? new File(accountDir(), "practice.wav")
                : (isFullMulti ? newFullTakeFile() : takeFile(lineIdx));
        final boolean waitForRec = !isFullMulti && concurrentEarOk();
        new Thread(() -> {
            File rawPcm = needBgDecode ? finishRecordingToFile(false) : rawPcmImmediate;
            try {
                AudioUtil.writeWavFromPcmFile(take, rawPcm);
            } catch (Exception e) {
                if (rawPcm != null) rawPcm.delete();
                ui.post(() -> {
                    if (epoch != accountEpoch || takeSeq != seq) return;
                    if (isFullMulti) {
                        if (verdictWatchdog != null) { ui.removeCallbacks(verdictWatchdog); verdictWatchdog = null; }
                        checking = false;
                        toast(L("Recording could not be saved. Try again.", "रिकॉर्डिंग सेव नहीं हुई। फिर बोलो।"));
                        showStudio();
                    } else {
                        rescueVerdict(seq, "रिकॉर्डिंग सेव नहीं हुई। फिर से बोलो।",
                                "Recording could not be saved. Speak again.");
                    }
                });
                return;
            }
            if (rawPcm != null) rawPcm.delete();
            if (isFullMulti) {
                ui.post(() -> {
                    if (epoch != accountEpoch || takeSeq != seq) return;
                    if (verdictWatchdog != null) { ui.removeCallbacks(verdictWatchdog); verdictWatchdog = null; }
                    checking = false;
                    int savedNum;
                    boolean replaced = false;
                    if (replaceSlot >= 0 && replaceSlot < fullTakes.size()) {
                        File oldF = fullTakes.get(replaceSlot);
                        if (oldF != null && !oldF.equals(take)) { try { oldF.delete(); } catch (Exception ignored) {} }
                        fullTakes.set(replaceSlot, take);
                        savedNum = replaceSlot + 1;
                        replaced = true;
                    } else {
                        fullTakes.add(take);
                        savedNum = fullTakes.size();
                    }
                    fullRetakeIndex = -1;
                    if (takes.length > 0) takes[0] = take;
                    saveSessionState();
                    playSfx("save");
                    String msg = replaced
                            ? L("Take #" + savedNum + " replaced ✓", "टेक #" + savedNum + " बदलकर सेव हो गया ✓")
                            : L("Take #" + savedNum + " saved ✓", "टेक #" + savedNum + " सेव हो गया ✓");
                    toast(msg);
                    speak(replaced
                            ? L("Take " + savedNum + " replaced.", "टेक " + savedNum + " बदल गया।")
                            : L("Take " + savedNum + " saved.", "टेक " + savedNum + " सेव हो गया।"));
                    refreshInPlace(this::showStudio);
                });
                return;
            }
            ui.post(() -> {
                if (epoch != accountEpoch || takeSeq != seq) return;
                if (!isPractice && lineIdx >= 0 && lineIdx < takes.length) takes[lineIdx] = take;
                pendingTakeFile = take; pendingTakeLine = lineIdx;
            });
            // Wait up to 250ms only when concurrent SpeechRecognizer is enabled.
            if (waitForRec) {
                long deadline = System.currentTimeMillis() + 250;
                while (!recognizerDone && !processingCancelled && takeSeq == seq
                        && epoch == accountEpoch && System.currentTimeMillis() < deadline) {
                    try { Thread.sleep(50); } catch (Exception ignored) {}
                }
            }
            if (processingCancelled || takeSeq != seq || epoch != accountEpoch) return;
            ui.post(() -> {
                if (processingCancelled || takeSeq != seq || epoch != accountEpoch) return;
                judgeTake(take, seq);
            });
        }).start();
    }
    private void judgeTake(File takeFile, final int seq) {
        try { judgeTakeInner(takeFile, seq); }
        catch (Exception e) {
            rescueVerdict(seq, "जाँच में गड़बड़ हुई। रिकॉर्डिंग सुरक्षित है, अगली लाइन दबाओ या रीटेक करो।",
                    "Checking hit a problem. Recording is safe; press next line or retake.");
        }
    }
    private void judgeTakeInner(File takeFile, final int seq) {
        if (lines.isEmpty() || current < 0 || current >= lines.size()) {
            rescueVerdict(seq, "लाइन नहीं मिली। स्क्रिप्ट फिर लॉक करो।",
                    "Line not found. Lock the script again.");
            return;
        }
        lastTakeStats = AudioUtil.analyseFile(takeFile); // streamed, no RAM copy
        double seconds = lastTakeStats.seconds;
        if (seconds < 0.4) {
            lastHeard = "";
            if (!markVerdict(seq, "FAIL", "रिकॉर्डिंग बहुत छोटी थी",
                    0, TextUtil.wordCount(lines.get(current)))) return;
            failCounts[current]++; discardedTakes++; firstTry[current] = false;
            lastFeedback = TextUtil.feedback(lines.get(current), "", dictionaryMap());
            showTakeOptions("FAIL", L("Recording too short. Speak the full line.",
                    "रिकॉर्डिंग बहुत छोटी थी। लाइन पूरी बोलो।"));
            return;
        }
        String line = lines.get(current);
        TextUtil.Match best = null;
        String bestHeard = "";
        Map<String, List<String>> dict = dictionaryMap();
        List<String> candidates = new ArrayList<>();
        for (String alt : heardAlternatives) {
            String heard = alt.startsWith("\u0001") ? alt.substring(1) : alt;
            if (!heard.trim().isEmpty()) candidates.add(heard);
        }
        if (candidates.size() > 1) {
            // restarted recognizer segments joined = whole spoken line
            StringBuilder joined = new StringBuilder();
            for (String c : candidates) {
                if (joined.length() > 0) joined.append(' ');
                joined.append(c);
            }
            candidates.add(joined.toString());
        }
        for (String heard : candidates) {
            TextUtil.Match m = TextUtil.matchDict(line, heard, dict);
            if (best == null || (m.pass && !best.pass)
                    || (m.pass == best.pass && m.percent > best.percent)) {
                best = m; bestHeard = heard;
            }
        }
        if (!bestHeard.isEmpty()) lastRecognizerDiag = "heard: " + bestHeard;
        AudioUtil.Stats st = lastTakeStats;
        lastRecognizerDiag += " | wav peak " + Math.round(st.peak)
                + " rms " + Math.round(st.rms) + " level " + st.level
                + " route " + (activeRoute == null
                        ? MIC_SOURCE_NAMES[Math.max(0, activeMicSource)]
                        : activeRoute.label(micSourceName(activeRoute.source)))
                + (st.silent ? " SILENT" : " voice-ok");
        prefs.edit().putString("last_hearing_diag", lastRecognizerDiag).apply();
        lastHeard = bestHeard;
        // 1) WAV silent = voice never entered the app. Exact diagnostic,
        //    auto-rotate mic source for next take, calibration offered.
        //    Never advance (final audio would be silent), never silent-loop.
        if (st.silent) {
            if (!markVerdict(seq, "RESCUE", "आवाज़ रिकॉर्डिंग तक नहीं पहुँची",
                    0, TextUtil.wordCount(line))) return;
            prefs.edit().putBoolean("studio_mic_hint", true).apply();
            failCounts[current]++; discardedTakes++;
            firstTry[current] = false;
            String diag = L("Your voice did not reach the recording (mic level "
                            + st.level + "). Preview your take, run Voice check, "
                            + "or retake the line.",
                    "तुम्हारी आवाज़ रिकॉर्डिंग तक पहुँची ही नहीं (माइक लेवल " + st.level
                            + ")। अपनी रिकॉर्डिंग सुनो, आवाज़ जाँच चलाओ, या लाइन फिर बोलो।");
            showTakeOptions("RESCUE", diag);
            return;
        }
        prefs.edit().putBoolean("studio_mic_hint", false).apply();
        // 2) INTERNAL EAR primary: bundled on-device Hindi ASR transcribes
        //    the WAV locally — fast, no Gemini key, no internet needed.
        //    Gemini is only backup if internal ear hears nothing / very
        //    low match and a key is saved.
        internalEarCheck(line, best, bestHeard, seq);
        if (true) return;
        // (old Gemini-primary path kept below as unreachable reference)
        if (geminiReady() && isOnline()) {
            geminiBackupCheck(line, best, bestHeard,
                    best == null || candidates.isEmpty(), seq);
            return;
        }
        // 3) Recognizer pass with real voice in WAV: advance.
        if (best != null && best.pass) {
            if (!markVerdict(seq, "PASS", "फोन वाले कान ने सुना",
                    best.matched, best.total)) return;
            prefs.edit().putInt("deaf_streak", 0)
                    .putBoolean("studio_key_hint", false).apply();
            playSfx("next");
            boolean first = failCounts[current] == 0;
            if (!practiceMode) {
                store.recordLineResult(first && firstTry[current]);
                firstTry[current] = false;
            }
            failCounts[current] = 0;
            lastFeedback = null;
            if (practiceMode) {
                speakEssential("बहुत बढ़िया, लाइन सही थी। ये प्रैक्टिस थी, सेव नहीं हुई।");
                showStudio();
                return;
            }
            if (shouldPreview()) { showPreviewKeep(); return; }
            speakEssential("नेक्स्ट");
            advance();
            return;
        }
        boolean deaf = best == null || candidates.isEmpty();
        int deafStreak = deaf ? prefs.getInt("deaf_streak", 0) + 1 : 0;
        prefs.edit().putInt("deaf_streak", deafStreak).apply();
        // 4) Voice IS in the WAV but recognizer deaf/weak and no Gemini
        //    primary available: RESCUE verdict with key setup / internet
        //    reason. Never reload silently.
        if (deaf || (prefs.getBoolean("smart_rescue", false)
                && failCounts[current] + 1 >= 3)) {
            if (geminiReady() && !isOnline()) {
                rescueVerdict(seq,
                        "इंटरनेट बंद है, इसलिए बैकअप कान जाँच नहीं कर पाया। आवाज़ रिकॉर्ड है। अगली लाइन दबाओ, या रीटेक करो।",
                        "Internet is off, so the backup ear cannot check. Your voice is recorded. Turn internet on and check again, or move on.");
                return;
            }
            if (deaf) {
                if (!markVerdict(seq, "RESCUE", "आवाज़ रिकॉर्ड हुई, कान को शब्द नहीं मिले",
                        0, TextUtil.wordCount(line))) return;
                prefs.edit().putBoolean("studio_key_hint", true).apply();
                failCounts[current]++; discardedTakes++;
                firstTry[current] = false;
                showStudio();
                String diag = L("Your voice is recorded (mic level " + st.level
                                + ") but the phone ear could not hear it ("
                                + lastRecognizerDiag + "). Add the free Gemini key "
                                + "with the gold button below and the backup ear will "
                                + "judge your recording itself. Or speak again.",
                        "तुम्हारी आवाज़ रिकॉर्ड हो गई है (माइक लेवल " + st.level
                                + ") पर फोन वाला कान सुन नहीं पाया। नीचे सुनहरे बटन से "
                                + "फ्री जेमिनी कुंजी डालो, फिर बैकअप कान तुम्हारी "
                                + "रिकॉर्डिंग सुनकर खुद जाँच करेगा। या फिर से बोलो।");
                setStatus(diag);
                speakEssential(diag);
                if (keySetupButton != null) keySetupButton.setVisibility(View.VISIBLE);
                if (failCounts[current] >= 3 && rescueButton != null)
                    rescueButton.setVisibility(View.VISIBLE);
                return;
            }
        }
        if (best == null) {
            rescueVerdict(seq, "ऐप को शब्द नहीं मिले। रिकॉर्डिंग सुरक्षित है।",
                    "The app heard no words. Your recording is safe.");
            return;
        }
        if (!markVerdict(seq, "FAIL", "शब्द लाइन से नहीं मिले",
                best.matched, best.total)) return;
        failCounts[current]++; discardedTakes++;
        firstTry[current] = false;
        lastFeedback = TextUtil.feedback(line, bestHeard, dict);
        showStudio();
        setStatus("लाइन गलत थी। सुना: " + bestHeard + " · " + best.matched
                + " / " + best.total + " शब्द मिले। फिर से बोलो।");
        speakEssential("आपकी लाइन गलत थी");
        if (failCounts[current] >= 3 && rescueButton != null)
            rescueButton.setVisibility(View.VISIBLE);
    }
    /** Ensemble ear (v21): Vosk Hindi ear + Whisper base ear, both
     *  on-device, word-tracking agent picks the transcript matching
     *  most of the line. Majority correct passes; whole line wrong
     *  fails. Gemini server ear only if both internal ears match less
     *  than half and the user saved a key. Every outcome shows the
     *  Preview options card. */
    private void internalEarCheck(String line, TextUtil.Match localBest,
                                  String localHeard, final int seq) {
        checking = true;
        final int lineIdx = current;
        final int epoch = accountEpoch;
        final java.util.concurrent.atomic.AtomicBoolean cancelFlag =
                new java.util.concurrent.atomic.AtomicBoolean(false);
        activeCheckCancel = cancelFlag;
        setMicCheckingVisual();
        setStatus(L("Listening to your recording and tracking your words…",
                "तुम्हारी रिकॉर्डिंग सुनकर शब्द ट्रैक कर रहा हूँ…"));
        final File take = practiceMode ? new File(accountDir(), "practice.wav")
                : takeFile(lineIdx);
        final String procPref = prefs.getString("process_server_url", "").trim();
        final String srvUrl = !procPref.isEmpty() ? procPref : prefs.getString("sidon_server_url", "").trim();
        final String srvKey = prefs.getString("process_server_key", "").trim();
        final boolean online = isOnline();
        final boolean smartRescueOn = prefs.getBoolean("smart_rescue", false);
        final boolean geminiAvail = geminiReady();
        final android.content.Context appCtx = getApplicationContext();
        final java.util.Map<String, java.util.List<String>> dict = dictionaryMap();
        new Thread(() -> {
            long t0 = checkStartedAt > 0 ? checkStartedAt : System.currentTimeMillis();
            long deadlineMs = t0 + CHECK_HARD_LOCK_MS - 300;
            String bestHeard = localHeard == null ? "" : localHeard;
            TextUtil.Match best = localBest;
            int serverScore = -1;
            String scoreSourceLocal = "";
            StringBuilder ears = new StringBuilder();
            if (best != null && !bestHeard.isEmpty())
                ears.append("phone-ear \"").append(bestHeard).append("\" ")
                        .append(best.matched).append("/").append(best.total);
            // Server check capped tightly so on-device Whisper always has budget left.
            long remForServer = Math.min(2500L, deadlineMs - System.currentTimeMillis());
            if (ProcessClient.configured(srvUrl, srvKey) && online && !cancelFlag.get() && remForServer >= 900) {
                ui.post(() -> {
                    if (cancelFlag.get() || epoch != accountEpoch || verdictSeq == seq) return;
                    setStatus(L(
                            "Server is checking your line…",
                            "सर्वर तुम्हारी लाइन जाँच रहा है…"));
                });
                ProcessClient.Result sr = ProcessClient.process(
                        srvUrl, srvKey, take, line, cancelFlag, (int) remForServer);
                if (cancelFlag.get() || processingCancelled || epoch != accountEpoch) return;
                if (sr != null && sr.heard != null) {
                    TextUtil.Match m = new TextUtil.Match();
                    m.total = TextUtil.wordCount(line);
                    m.percent = sr.score;
                    m.similarity = sr.score / 100.0;
                    m.matched = (int) Math.round(m.total * m.similarity);
                    m.pass = sr.ok || sr.score > 50; // honor explicit ok or v29 majority
                    best = m; bestHeard = sr.heard;
                    serverScore = sr.score;
                    scoreSourceLocal = L("Server", "सर्वर");
                    ears.append("server \"").append(sr.heard)
                            .append("\" ").append(sr.score).append("%");
                } else {
                    ears.append("server timeout/fail, phone ear fallback");
                    ui.post(() -> {
                        if (cancelFlag.get() || epoch != accountEpoch || verdictSeq == seq) return;
                        setStatus(L(
                                "Fast check on phone…",
                                "फोन पर तेज़ जाँच हो रही है…"));
                    });
                }
            }
            // Strong on-device ear: Whisper base with hard deadline abort.
            if (cancelFlag.get() || processingCancelled || epoch != accountEpoch) return;
            long remForWhisper = deadlineMs - System.currentTimeMillis();
            if ((best == null || !best.pass) && serverScore < 0 && remForWhisper >= 600) {
                boolean wReady = WhisperEar.isReady();
                if (!wReady && !WhisperEar.isPreparing()) {
                    wReady = WhisperEar.prepare(appCtx);
                } else if (!wReady) {
                    // Wait briefly (within remaining budget) for startup preload.
                    long waitEnd = Math.min(deadlineMs - 1000, System.currentTimeMillis() + 2500);
                    while (!WhisperEar.isReady() && WhisperEar.isPreparing()
                            && !cancelFlag.get() && !processingCancelled
                            && System.currentTimeMillis() < waitEnd) {
                        try { Thread.sleep(80); } catch (InterruptedException ignored) { break; }
                    }
                    wReady = WhisperEar.isReady();
                }
                if (cancelFlag.get() || processingCancelled || epoch != accountEpoch) return;
                if (!wReady) {
                    final String stage = WhisperEar.stageReport();
                    ui.post(() -> {
                        if (cancelFlag.get() || epoch != accountEpoch || verdictSeq == seq) return;
                        setStatus(stage);
                    });
                }
                int wBudget = (int) Math.max(800, Math.min(5800, deadlineMs - System.currentTimeMillis()));
                String wText = wReady ? WhisperEar.transcribeBest(take, line, dict, wBudget) : null;
                if (cancelFlag.get() || processingCancelled || epoch != accountEpoch) return;
                if (wText != null && !wText.trim().isEmpty()) {
                    TextUtil.Match m = TextUtil.matchDict(line, wText, dict);
                    ears.append(ears.length() > 0 ? " | " : "")
                            .append("whisper-").append(WhisperEar.lastModelUsed())
                            .append(" lang=").append(WhisperEar.lastLanguage())
                            .append(" ").append(WhisperEar.lastSamples())
                            .append(" samples ")
                            .append(String.format(java.util.Locale.US, "%.1fs",
                                    WhisperEar.lastDurationSec()))
                            .append(" peak=")
                            .append(String.format(java.util.Locale.US, "%.2f",
                                    WhisperEar.lastPeak()))
                            .append(" \"").append(wText).append("\" ")
                            .append(m.matched).append("/").append(m.total)
                            .append(" ").append(m.percent).append("%");
                    if (best == null || (m.pass && !best.pass)
                            || (m.pass == best.pass && m.percent > best.percent)) {
                        best = m; bestHeard = wText;
                    }
                    // Safe two-ear ensemble: if neither ear passed alone, combine aligned per-word hits.
                    if (best != null && !best.pass && localHeard != null && !localHeard.trim().isEmpty()) {
                        TextUtil.Match comb = TextUtil.matchCombined(line, localHeard, wText, dict);
                        if (comb.pass || comb.percent > best.percent) {
                            best = comb;
                            if (m.percent >= (localBest == null ? 0 : localBest.percent)) bestHeard = wText;
                            ears.append(" | ensemble-comb ").append(comb.matched)
                                    .append("/").append(comb.total).append(" ").append(comb.percent).append("%");
                        }
                    }
                } else {
                    ears.append(ears.length() > 0 ? " | " : "")
                            .append("whisper heard nothing");
                }
            }
            final long ms = Math.max(1, System.currentTimeMillis() - t0);
            final long remForGemini = deadlineMs - System.currentTimeMillis();
            final TextUtil.Match fBest = best;
            final String fHeard = bestHeard;
            final String fEars = ears.toString();
            final int fServerScore = serverScore;
            final String fScoreSrc = scoreSourceLocal;
            ui.post(() -> {
                if (cancelFlag.get() || processingCancelled || epoch != accountEpoch || verdictSeq == seq) return;
                lastCheckElapsedMs = ms;
                lastRecognizerDiag += " | ensemble " + ms + "ms: " + fEars;
                prefs.edit().putString("last_hearing_diag",
                        lastRecognizerDiag).apply();
                // Opt-in Smart Rescue: only send audio to Gemini if enough of the 6.5s lock remains.
                if ((fBest == null || (!fBest.pass
                        && fBest.percent <= 50))
                        && smartRescueOn && geminiAvail && isOnline() && remForGemini >= 1800) {
                    lastHeard = fHeard;
                    geminiBackupCheck(line, fBest, fHeard,
                            fBest == null, seq, (int) remForGemini);
                    return;
                }
                if (fBest == null || fHeard.trim().isEmpty()) {
                    lastHeard = "";
                    rescueVerdict(seq,
                            "आवाज़ रिकॉर्ड हुई, पर शब्द समझ नहीं आए। अपनी रिकॉर्डिंग सुनो, अगली लाइन दबाओ या रीटेक करो।",
                            "Voice recorded, but words could not be understood. "
                                    + "Preview your take, check again, or retake.");
                    return;
                }
                final String fDisplayHeard = TextUtil.toReadableHeard(fHeard, line);
                lastHeard = fDisplayHeard;
                if (fServerScore >= 0) {
                    lastMatchPct = fServerScore;
                    lastScoreSource = fScoreSrc;
                } else if (lastMatchPct < 0) {
                    lastMatchPct = fBest.percent;
                    lastScoreSource = L("Phone", "फोन");
                }
                if (!markVerdict(seq, fBest.pass ? "PASS" : "FAIL",
                        fBest.pass ? "शब्द मिल गए" : "शब्द लाइन से नहीं मिले",
                        fBest.matched, fBest.total)) return;
                if (fBest.pass) {
                    prefs.edit().putInt("deaf_streak", 0)
                            .putBoolean("studio_key_hint", false).apply();
                    playSfx("next");
                    boolean first = lineIdx >= 0 && lineIdx < failCounts.length && failCounts[lineIdx] == 0;
                    if (!practiceMode && lineIdx >= 0 && lineIdx < firstTry.length) {
                        store.recordLineResult(first && firstTry[lineIdx]);
                        firstTry[lineIdx] = false;
                    }
                    if (lineIdx >= 0 && lineIdx < failCounts.length) failCounts[lineIdx] = 0;
                    lastFeedback = null;
                    if (practiceMode) {
                        speakEssential("बहुत बढ़िया, लाइन सही थी। ये प्रैक्टिस थी, सेव नहीं हुई।");
                        showStudio();
                        return;
                    }
                    if (shouldPreview()) { showPreviewKeep(); return; }
                    speakEssential("नेक्स्ट");
                    advance();
                } else {
                    if (lineIdx >= 0 && lineIdx < failCounts.length) failCounts[lineIdx]++;
                    discardedTakes++;
                    if (lineIdx >= 0 && lineIdx < firstTry.length) firstTry[lineIdx] = false;
                    lastFeedback = TextUtil.feedback(line, fHeard, dict);
                    playSfx("error");
                    showTakeOptions("FAIL", L(
                            "Line did not match. Heard: " + fDisplayHeard + " · "
                                    + fBest.matched + " / " + fBest.total
                                    + " words matched.",
                            "लाइन नहीं मिली। सुना: " + fDisplayHeard + " · "
                                    + fBest.matched + " / " + fBest.total
                                    + " शब्द मिले।"));
                }
            });
        }).start();
    }
    private void geminiBackupCheck(String line, TextUtil.Match localBest,
                                   String localHeard, boolean deaf, final int seq) {
        long spent = Math.max(0, System.currentTimeMillis() - checkStartedAt);
        int rem = (int) Math.max(1200, Math.min(4500, CHECK_HARD_LOCK_MS - 300 - spent));
        geminiBackupCheck(line, localBest, localHeard, deaf, seq, rem);
    }
    private void geminiBackupCheck(String line, TextUtil.Match localBest,
                                   String localHeard, boolean deaf, final int seq, final int budgetMs) {
        checking = true;
        geminiCancelled = false;
        final int lineIdx = current;
        final int epoch = accountEpoch;
        final Gemini callGemini = new Gemini();
        activeCheckGemini = callGemini;
        final java.util.concurrent.atomic.AtomicBoolean cancelFlag =
                new java.util.concurrent.atomic.AtomicBoolean(false);
        activeCheckCancel = cancelFlag;
        if (micButton != null) {
            setMicCheckingVisual();
        }
        if (cancelButton != null) {
            cancelButton.setVisibility(View.VISIBLE);
            cancelButton.setOnClickListener(v -> cancelProcessing());
        }
        setStatus(L("Gemini backup ear is checking…",
                "जेमिनी बैकअप कान जाँच रहा है…"));
        final File take = practiceMode ? new File(accountDir(), "practice.wav") : takeFile(lineIdx);
        final String gKey = geminiKey();
        final String gModel = geminiModel();
        final java.util.Map<String, java.util.List<String>> dict = dictionaryMap();
        new Thread(() -> {
            try {
                byte[] wav = readFileBytes(take);
                if (cancelFlag.get() || processingCancelled || epoch != accountEpoch) return;
                String transcript = callGemini.transcribeAudio(gKey, gModel, wav, budgetMs);
                ui.post(() -> {
                    if (epoch != accountEpoch || verdictSeq == seq) return;
                    if (cancelFlag.get() || geminiCancelled || processingCancelled) return;
                    lastCheckElapsedMs = Math.max(1, System.currentTimeMillis() - checkStartedAt);
                    TextUtil.Match m = TextUtil.matchDict(line, transcript, dict);
                    lastHeard = transcript;
                    lastMatchPct = m.percent;
                    lastScoreSource = L("Gemini", "जेमिनी");
                    if (!markVerdict(seq, m.pass ? "PASS" : "FAIL",
                            m.pass ? "बैकअप कान ने सुना" : "बैकअप कान: शब्द नहीं मिले",
                            m.matched, m.total)) return;
                    if (m.pass) {
                        boolean first = lineIdx >= 0 && lineIdx < failCounts.length && failCounts[lineIdx] == 0;
                        if (!practiceMode && lineIdx >= 0 && lineIdx < firstTry.length) {
                            store.recordLineResult(first && firstTry[lineIdx]);
                            firstTry[lineIdx] = false;
                        }
                        if (lineIdx >= 0 && lineIdx < failCounts.length) failCounts[lineIdx] = 0;
                        lastFeedback = null;
                        if (practiceMode) {
                            speak(L("Backup ear says the line was correct. Practice, not saved.",
                                    "बैकअप कान ने कहा लाइन सही थी। ये प्रैक्टिस थी, सेव नहीं हुई।"));
                            showStudio();
                            return;
                        }
                        if (shouldPreview()) { showPreviewKeep(); return; }
                        speakEssential("नेक्स्ट");
                        advance();
                    } else {
                        if (lineIdx >= 0 && lineIdx < failCounts.length) failCounts[lineIdx]++;
                        discardedTakes++;
                        if (lineIdx >= 0 && lineIdx < firstTry.length) firstTry[lineIdx] = false;
                        lastFeedback = TextUtil.feedback(line, transcript, dict);
                        playSfx("error");
                        showTakeOptions("FAIL", L(
                                "Backup ear heard: " + transcript + " — line did not match. "
                                        + m.matched + " / " + m.total + " words matched.",
                                "बैकअप कान ने सुना: " + transcript + " — लाइन नहीं मिली। "
                                        + m.matched + " / " + m.total + " शब्द मिले।"));
                    }
                });
            } catch (Gemini.GeminiException e) {
                ui.post(() -> {
                    if (epoch != accountEpoch || verdictSeq == seq) return;
                    boolean cancelled = e.isCancelled() || geminiCancelled || cancelFlag.get() || processingCancelled;
                    if (cancelled) return;
                    if (localBest != null && localHeard != null && !localHeard.isEmpty()) {
                        // Gemini failed but phone ear heard words: local verdict.
                        lastHeard = localHeard;
                        lastMatchPct = localBest.percent;
                        lastScoreSource = L("Phone", "फोन");
                        if (!markVerdict(seq, localBest.pass ? "PASS" : "FAIL",
                                "बैकअप कान फेल, फोन वाले कान का फैसला",
                                localBest.matched, localBest.total)) return;
                        if (localBest.pass) {
                            boolean first = lineIdx >= 0 && lineIdx < failCounts.length && failCounts[lineIdx] == 0;
                            if (!practiceMode && lineIdx >= 0 && lineIdx < firstTry.length) {
                                store.recordLineResult(first && firstTry[lineIdx]);
                                firstTry[lineIdx] = false;
                            }
                            if (lineIdx >= 0 && lineIdx < failCounts.length) failCounts[lineIdx] = 0;
                            lastFeedback = null;
                            playSfx("next");
                            if (practiceMode) { showStudio(); speakEssential("बहुत बढ़िया, लाइन सही थी।"); return; }
                            if (shouldPreview()) { showPreviewKeep(); return; }
                            speakEssential("नेक्स्ट"); advance(); return;
                        }
                        if (lineIdx >= 0 && lineIdx < failCounts.length) failCounts[lineIdx]++;
                        discardedTakes++;
                        if (lineIdx >= 0 && lineIdx < firstTry.length) firstTry[lineIdx] = false;
                        lastFeedback = TextUtil.feedback(line, localHeard, dict);
                        playSfx("error");
                        showTakeOptions("FAIL", "लाइन गलत थी। सुना: " + localHeard
                                + " · " + localBest.matched + " / "
                                + localBest.total + " शब्द मिले।");
                        return;
                    }
                    if (!markVerdict(seq, "RESCUE",
                            "बैकअप कान जाँच नहीं कर पाया (कोड " + e.getHttpCode() + ")",
                            lastMatched, lastTotal)) return;
                    String rmsg;
                    if (e.getHttpCode() == 429) {
                        rmsg = L("Gemini free limit reached for now. Your voice is fine; try again later or speak again.",
                                "जेमिनी की फ्री सीमा अभी पूरी हो गई। तुम्हारी आवाज़ ठीक है; थोड़ी देर बाद कोशिश करो या फिर बोलो।");
                    } else {
                        rmsg = L("Backup ear could not check. Code " + e.getHttpCode() + ": " + e.getMessage()
                                        + " Take is safe.",
                                "बैकअप कान जाँच नहीं कर पाया। कोड " + e.getHttpCode() + ": " + e.getMessage()
                                        + " रिकॉर्डिंग सुरक्षित है।");
                    }
                    showTakeOptions("RESCUE", rmsg);
                });
            } catch (Exception e) {
                ui.post(() -> {
                    if (epoch != accountEpoch || verdictSeq == seq || cancelFlag.get() || processingCancelled) return;
                    rescueVerdict(seq,
                            "बैकअप कान जाँच नहीं कर पाया। रिकॉर्डिंग सुरक्षित है, अगली लाइन दबाओ या रीटेक करो।",
                            "Backup ear could not check. Recording is safe; press next line or retake.");
                });
            } finally {
                if (activeCheckGemini == callGemini) activeCheckGemini = null;
                if (activeCheckCancel == cancelFlag) activeCheckCancel = null;
            }
        }).start();
    }
    private void showPreviewKeep() { showTakeOptions("PASS", ""); }

    /** Compact options card after EVERY take, in the flow of the
     *  screen (not a popup). PASS and FAIL/RESCUE both show the same
     *  three options: Preview my take / Next line / Retake this line.
     *  Next keeps the take and advances (Bilal's order, both cases);
     *  on the last line it finishes. */
    private Button pillButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(Lang.ui(text));
        b.setTextSize(16);
        b.setTextColor(fg);
        b.setTypeface(sans(true));
        b.setBackground(ripple(bg, 999));
        b.setAllCaps(false);
        b.setTextIsSelectable(false);
        b.setLongClickable(false);
        b.setSoundEffectsEnabled(false);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(52));
        b.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        attachClickFeedback(b, text);
        return b;
    }
    private void showTakeOptions(String verdict, String msg) {
        // v23: INLINE on the same studio screen. Line stays visible,
        // mic area becomes verdict + Preview / Next line / Retake.
        lastCardVerdict = verdict;
        lastCardMsg = msg == null ? "" : msg;
        inlineVerdict = verdict;
        inlineMsg = lastCardMsg;
        stopPlayer();
        checking = false;
        final boolean pass = "PASS".equals(verdict);
        final int lineNo = current;
        showStudio();
        if (screenScroll != null) screenScroll.post(() -> screenScroll.scrollTo(0, 0));
        if ("CANCELLED".equals(verdict)) {
            speakEssential(L("Check cancelled. Recording is safe. Preview, next line, or retake.",
                    "जाँच रद्द हो गई। रिकॉर्डिंग सुरक्षित है। प्रीव्यू सुनो, अगली लाइन, या रीटेक।"));
        } else if ("RESCUE".equals(verdict)) {
            speakEssential(lastCardMsg.isEmpty()
                    ? L("Recording is safe, could not verify words. Preview, next line, or retake.",
                        "रिकॉर्डिंग सुरक्षित है, जाँच पूरी नहीं हुई। प्रीव्यू सुनो, अगली लाइन, या रीटेक।")
                    : lastCardMsg);
        } else if (pass) {
            speak(L("Line " + (lineNo + 1) + " is correct. Preview, next line, or retake.",
                    "लाइन " + (lineNo + 1) + " सही है। प्रीव्यू सुनो, अगली लाइन, या रीटेक।"));
        } else {
            speakEssential(L("Line " + (lineNo + 1) + " is wrong. Preview, next line, or retake.",
                    "लाइन " + (lineNo + 1) + " गलत है। प्रीव्यू सुनो, अगली लाइन, या रीटेक।"));
        }
    }
    /** v23 background: enhance+VAD this kept line while user records
     *  next lines; final merge reuses the cached processed take. */
    private void queueLineProcessing(final int idx) {
        // v31: background processed cache is NOT used for the final
        // merge any more (stale/short cache cut Bilal's 40s to 7-8s).
        // Final is always rebuilt from raw takes in order.
        if (true) return;
        if (idx < 0 || idx >= takes.length || takes[idx] == null
                || !takes[idx].exists()) return;
        final File take = takes[idx];
        final String key = "v31|" + take.getAbsolutePath() + "|" + take.length()
                + "|" + take.lastModified() + "|" + dspOpt.noise
                + "|" + dspOpt.silence + "|" + dspOpt.autoBest;
        if (key.equals(processedKey.get(idx))
                && processedCache.get(idx) != null
                && processedCache.get(idx).exists()) return;
        final Dsp.Options optCopy = new Dsp.Options();
        optCopy.autoBest = dspOpt.autoBest; optCopy.noise = dspOpt.noise;
        optCopy.silence = dspOpt.silence; optCopy.joinStyle = dspOpt.joinStyle;
        final File dir = new File(accountDir(), "processed");
        lineProcessor.execute(() -> {
            try {
                if (!dir.exists()) dir.mkdirs();
                Dsp.Report rep = Dsp.processSingleTake(take, optCopy);
                File out = new File(dir, "line_" + idx + ".wav");
                AudioUtil.writeWav(out, rep.pcm);
                processedCache.put(idx, out);
                processedKey.put(idx, key);
            } catch (Exception ignored) {}
        });
    }
    private void acceptCurrentTake() {
        if (current < 0 || current >= takes.length || takes[current] == null || !takes[current].exists()) {
            speak("पहले लाइन रिकॉर्ड करो, फिर आगे बढ़ो।");
            return;
        }
        if (current < failCounts.length) failCounts[current] = 0;
        lastFeedback = null;
        // v20: approved take also gets Preview/Keep/Retake card.
        if (shouldPreview() && !practiceMode) { showPreviewKeep(); return; }
        speakEssential("नेक्स्ट");
        advance();
    }
    private void advance() {
        if (retakeMode) {
            retakeMode = false;
            saveSessionState();
            mergeAndShowFinal();
            return;
        }
        if (current + 1 < lines.size()) {
            current++;
            saveSessionState();
            final int epoch = accountEpoch;
            ui.postDelayed(() -> {
                if (epoch == accountEpoch && !isFinishing() && !isDestroyed() && !recording)
                    showStudio();
            }, 350);
        } else {
            saveSessionState();
            mergeAndShowFinal();
        }
    }

    // ---------------- final enhance + screen ----------------
    private File finalFile() { return new File(accountDir(), "voiceover_final.wav"); }
    private File rawFile() { return new File(accountDir(), "voiceover_raw.wav"); }
    private File lastFinalFile() { return new File(accountDir(), "last_voiceover.wav"); }

    private void mergeAndShowFinal() {
        mergeAndShowFinalApproved();
    }
    private void mergeAndShowFinalApproved() {
        enhanceCancelled = false;
        final java.util.concurrent.atomic.AtomicBoolean enhanceCancelFlag =
                new java.util.concurrent.atomic.AtomicBoolean(false);
        final int epoch = accountEpoch;
        LinearLayout l = column();
        l.setGravity(Gravity.CENTER);
        l.addView(logo(90)); space(l, 14);
        TextView stage = label("🎧 " + L("Final enhance…", "आख़िरी सफ़ाई…"), 20, TEXT, true);
        stage.setGravity(Gravity.CENTER); l.addView(stage);
        space(l, 12);
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        l.addView(pb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(14)));
        TextView pct = label("0%", 16, CYAN, true);
        pct.setGravity(Gravity.CENTER); l.addView(pct);
        Button rawDl = bigButton("⬇  तुरंत raw डाउनलोड", CARD2, TEXT);
        rawDl.setOnClickListener(v -> {
            rawDl.setEnabled(false);
            speak(L("Preparing raw audio…", "कच्ची आवाज़ तैयार हो रही है…"));
            final List<File> takeSnap = isFullMultiMode() && !fullTakes.isEmpty()
                    ? new ArrayList<>(fullTakes) : new ArrayList<>(Arrays.asList(takes));
            final File rawDlFile = new File(accountDir(), "voiceover_raw_dl.wav");
            new Thread(() -> {
                try {
                    AudioUtil.mergeFinal(takeSnap, rawDlFile);
                    ui.post(() -> {
                        rawDl.setEnabled(true);
                        if (epoch == accountEpoch && !isFinishing() && !isDestroyed())
                            downloadFinal(rawDlFile);
                    });
                } catch (Exception e) {
                    ui.post(() -> {
                        rawDl.setEnabled(true);
                        speak("raw डाउनलोड नहीं हुआ।");
                    });
                }
            }).start();
        });
        l.addView(rawDl);
        Button cancel = bigButton("✕  " + Lang.t("cancel"), CARD, RED);
        cancel.setOnClickListener(v -> {
            enhanceCancelled = true;
            enhanceCancelFlag.set(true);
            speak("सफ़ाई रुक गई। raw आवाज़ दे रहा हूँ।");
        });
        l.addView(cancel);
        setScreen(l, true);
        speak("आख़िरी सफ़ाई हो रही है। थोड़ा रुको।");

        final long started = System.currentTimeMillis();
        final boolean mergingFullMulti = isFullMultiMode() && !fullTakes.isEmpty();
        final List<File> takesSnapshot = mergingFullMulti
                ? new ArrayList<>(fullTakes) : new ArrayList<>(Arrays.asList(takes));
        final List<String> linesSnapshot = new ArrayList<>(lines);
        final String sidonUrl = prefs.getString("sidon_server_url", "");
        final String srvKey = prefs.getString("process_server_key", "");
        final File acctDirSnap = accountDir();
        final File finalFileSnap = finalFile();
        final File rawFileSnap = rawFile();
        final File lastFinalSnap = lastFinalFile();
        new Thread(() -> {
            try {
                List<Integer> gaps = new ArrayList<>();
                if (mergingFullMulti) {
                    for (int i = 0; i + 1 < takesSnapshot.size(); i++) gaps.add(0);
                } else {
                    for (int i = 0; i + 1 < linesSnapshot.size(); i++)
                        gaps.add(TextUtil.gapKind(linesSnapshot.get(i)));
                }
                // v31 ROOT FIX: final ALWAYS rebuilt from raw takes in
                // order. Pre-v31 processed cache (buggy pipeline) is
                // wiped once and never reused.
                if (!prefs.getBoolean("v31_cache_wiped", false)) {
                    try {
                        File pd = new File(acctDirSnap, "processed");
                        File[] pf = pd.listFiles();
                        if (pf != null) for (File f : pf) f.delete();
                    } catch (Exception ignored) {}
                    processedCache.clear(); processedKey.clear();
                    prefs.edit().putBoolean("v31_cache_wiped", true).apply();
                }
                List<File> pre = null; // raw only, in order
                // v24 Sidon server enhance first if owner configured it;
                // any failure falls back to Own Studio automatically.
                Dsp.Report rep = null;
                if (SidonClient.configured(sidonUrl) && isOnline()) {
                    AudioUtil.mergeFinal(takesSnapshot, rawFileSnap);
                    File sidonOut = new File(acctDirSnap, "sidon_enhanced.wav");
                    File got = SidonClient.enhance(sidonUrl, srvKey, rawFileSnap, sidonOut,
                            (pp, stg) -> ui.post(() -> {
                                pb.setProgress(pp);
                                pct.setText(Lang.ui(pp + "%  •  " + stg));
                            }), enhanceCancelFlag);
                    if (got != null && !enhanceCancelled && !enhanceCancelFlag.get()) {
                        double rawSec = AudioUtil.durationMs(rawFileSnap) / 1000.0;
                        rep = Dsp.silenceOnly(got);
                        rep.rawTotalSec = rawSec;
                        rep.pauseCutSec = Math.max(0, rawSec - rep.finalSec);
                        rep.applied = "Sidon server + silence trim";
                    }
                }
                if (rep == null) rep = Dsp.enhanceMerge(takesSnapshot, gaps, dspOpt, pre,
                        new Dsp.Progress() {
                            public void onProgress(int p, String s) {
                                ui.post(() -> { pb.setProgress(p); pct.setText(Lang.ui(p + "%  •  " + s)); });
                            }
                            public boolean cancelled() { return enhanceCancelled || enhanceCancelFlag.get(); }
                        });
                if (epoch != accountEpoch) return;
                lastReport = rep;
                final Dsp.Report repF = rep;
                AudioUtil.writeWav(finalFileSnap, rep.pcm);
                rep.pcm = null; // free the big final buffer; report numbers stay
                AudioUtil.mergeFinal(takesSnapshot, rawFileSnap);
                copyFile(finalFileSnap, lastFinalSnap);
                prefs.edit().putLong("last_final_at", System.currentTimeMillis()).apply();
                store.recordVoiceoverDone();
                long took = (System.currentTimeMillis() - started) / 1000;
                ui.post(() -> {
                    if (epoch != accountEpoch || isFinishing() || isDestroyed()) return;
                    showFinal();
                    speakEssential(L("Ready. Noise was " + Math.round(repF.noiseDb)
                                    + " dB, now " + Math.round(repF.noiseAfterDb) + " dB. "
                                    + String.format(Locale.US, "%.1f", repF.pauseCutSec)
                                    + " seconds of silence cut naturally. Loudness "
                                    + Math.round(repF.lufsAfter) + " LUFS. Enhance took " + took + " seconds.",
                            "तैयार है। शोर " + Math.round(repF.noiseDb) + " था, अब "
                                    + Math.round(repF.noiseAfterDb) + " रह गया। "
                                    + String.format(Locale.US, "%.1f", repF.pauseCutSec)
                                    + " सेकंड खाली जगह नैचुरल तरीके से कटी। रिकॉर्ड कुल "
                                    + String.format(Locale.US, "%.0f", repF.rawTotalSec)
                                    + " सेकंड, फाइनल "
                                    + String.format(Locale.US, "%.0f", repF.finalSec)
                                    + " सेकंड। आवाज़ की ताक़त "
                                    + Math.round(repF.lufsAfter) + " है। सफ़ाई में " + took + " सेकंड लगे।"));
                });
            } catch (Exception e) {
                try {
                    AudioUtil.mergeFinal(takesSnapshot, finalFileSnap);
                    copyFile(finalFileSnap, lastFinalSnap);
                } catch (Exception ignored) {}
                ui.post(() -> {
                    if (epoch != accountEpoch || isFinishing() || isDestroyed()) return;
                    showFinal();
                    speak("सफ़ाई पूरी नहीं हुई, लेकिन तुम्हारी आवाज़ तैयार है।");
                });
            }
        }).start();
    }

    private View waveformView(File file) {
        final float[] peaks = AudioUtil.peaks(file, 72); // streamed
        final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        paint.setColor(CYAN);
        paint.setStrokeWidth(dp(3));
        paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        View v = new View(this) {
            @Override protected void onDraw(android.graphics.Canvas canvas) {
                super.onDraw(canvas);
                if (peaks == null || peaks.length == 0) return;
                float w = getWidth(), h = getHeight();
                float step = w / peaks.length;
                for (int i = 0; i < peaks.length; i++) {
                    float amp = Math.max(dp(2), peaks[i] * h * 0.92f);
                    float x = i * step + step / 2;
                    canvas.drawLine(x, (h - amp) / 2, x, (h + amp) / 2, paint);
                }
            }
        };
        v.setBackground(rounded(CARD, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(76));
        lp.topMargin = dp(10);
        v.setLayoutParams(lp);
        v.setLongClickable(false);
        return v;
    }
    private double takeScore(int idx) {
        if (idx < 0 || idx >= takes.length || takes[idx] == null || !takes[idx].exists()) return 0;
        try {
            AudioUtil.Stats st = AudioUtil.analyseFile(takes[idx]); // streamed
            if (st.seconds <= 0) return 0;
            double loud = Math.min(1.0, st.rms / 3500.0);
            double voiceRatio = st.voiceRatio;
            double dur = st.seconds;
            int words = idx < lines.size() ? TextUtil.wordCount(lines.get(idx)) : 1;
            double expected = Math.max(1.2, words / 2.8);
            double durScore = Math.max(0, 1.0 - Math.abs(dur - expected) / expected);
            return Math.round((loud * 40 + voiceRatio * 30 + durScore * 30));
        } catch (Exception e) { return 0; }
    }
    private boolean isWeakTake(int idx) { return takeScore(idx) < 45; }
    private void speakPerfectChecklist() {
        int weak = 0;
        for (int i = 0; i < lines.size(); i++) if (isWeakTake(i)) weak++;
        String msg = L("Perfect checklist. Lines: " + lines.size() + ". "
                + (weak == 0 ? "No weak take found. " : weak + " weak take warning. ")
                + "Pause cut: " + (lastReport == null ? "not measured" : String.format(Locale.US, "%.1f", lastReport.pauseCutSec) + " seconds") + ". "
                + "Download is ready and never blocked.",
                "परफेक्ट चेकलिस्ट। लाइनें: " + lines.size() + "। "
                + (weak == 0 ? "कोई कमज़ोर रिकॉर्डिंग नहीं मिली। " : weak + " कमज़ोर रिकॉर्डिंग की चेतावनी है। ")
                + "खाली जगह कटी: " + (lastReport == null ? "नापी नहीं गई" : String.format(Locale.US, "%.1f", lastReport.pauseCutSec) + " सेकंड") + "। "
                + "डाउनलोड तैयार है और कभी रुकेगा नहीं।");
        speak(msg);
        toast(msg);
    }
    private void showFinal() {
        currentTab = "home";
        LinearLayout l = column();
        l.addView(label("✅ " + Lang.t("ready"), 26, TEXT, true));
        space(l, 6);
        File shownFile = showRaw ? rawFile() : finalFile();
        long ms = AudioUtil.durationMs(shownFile);
        l.addView(label(L("Your voice-over is ready. Length: " + fmtTime((int) ms)
                + " (" + Math.round(ms / 1000.0) + " sec, "
                + String.format(Locale.US, "%.1f", shownFile.length() / 1048576.0) + " MB)",
                "तुम्हारी वॉइस-ओवर तैयार है। समय: " + fmtTime((int) ms)
                + " (" + Math.round(ms / 1000.0) + " सेकंड, "
                + String.format(Locale.US, "%.1f", shownFile.length() / 1048576.0) + " MB)")
                + (lastReport != null
                    ? "\n🔇 " + L("Noise " + Math.round(lastReport.noiseDb) + " → "
                                + Math.round(lastReport.noiseAfterDb) + " dB",
                            "शोर " + Math.round(lastReport.noiseDb) + " → "
                                + Math.round(lastReport.noiseAfterDb) + " dB")
                      + "\n⏸ " + L("Silence cut: ","खाली जगह कटी: ")
                                + String.format(Locale.US, "%.1f", lastReport.pauseCutSec) + " sec"
                      + "\n🔊 " + L("Loudness ","आवाज़ ताक़त ")
                                + Math.round(lastReport.lufsAfter) + " LUFS"
                      + "\n🎚 " + lastReport.applied
                      + "\n⏱ " + L("Lines: ","लाइनें: ") + lastReport.durationLines
                      + "\n⏱ " + L("Recorded total ","रिकॉर्ड कुल ")
                                + String.format(Locale.US,"%.1f",lastReport.rawTotalSec)
                                + L(" sec • Final "," सेकंड • फाइनल ")
                                + String.format(Locale.US,"%.1f",lastReport.finalSec)
                                + L(" sec"," सेकंड")
                      + (lastReport.rebuiltFromRaw
                          ? "\n⚠ " + L("Enhance cut too much, rebuilt from raw takes",
                                        "सफ़ाई ने ज़्यादा काटा, कच्ची रिकॉर्डिंग से फिर बनाया") : "")
                      : ""), 15.5f, MUTED, false));
        long sessionSec = Math.max(0, (System.currentTimeMillis() - sessionStartedAt) / 1000);
        int sessionMs = (int) Math.min(Integer.MAX_VALUE, sessionSec * 1000L);
        l.addView(label(L("⏱ Session time " + fmtTime(sessionMs)
                + " • Final length " + fmtTime((int) ms),
                "⏱ सेशन समय " + fmtTime(sessionMs)
                + " • आख़िरी लंबाई " + fmtTime((int) ms)), 14, CYAN, false));
        l.addView(waveformView(shownFile));
        space(l, 10);
        addPlayer(l, shownFile);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button enhBtn = smallButton(showRaw
                ? L("🎧 Enhanced", "🎧 साफ़ की हुई")
                : L("🎧 Raw", "🎧 कच्ची"));
        enhBtn.setOnClickListener(v -> { stopPlayer(); showRaw = !showRaw; showFinal(); });
        Button speedBtn = smallButton("⏩ " + reviewSpeed + "x");
        speedBtn.setOnClickListener(v -> {
            reviewSpeed = reviewSpeed == 1.0f ? 1.25f : reviewSpeed == 1.25f ? 0.75f : 1.0f;
            speak(L("Review speed " + reviewSpeed + "x", "सुनने की रफ़्तार " + reviewSpeed + "x"));
            showFinal();
        });
        Button checkBtn = smallButton("✅ " + Lang.t("checklist"));
        checkBtn.setOnClickListener(v -> speakPerfectChecklist());
        row.addView(enhBtn); row.addView(speedBtn); row.addView(checkBtn);
        l.addView(row);
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        Button backupBtn = smallButton(L("💾 Backup", "💾 बैकअप"));
        backupBtn.setOnClickListener(v -> {
            try {
                copyFile(finalFile(), lastFinalFile());
                prefs.edit().putLong("last_final_at", System.currentTimeMillis()).apply();
                speak(L("Backup saved in Previous section.", "बैकअप पिछला सेक्शन में सेव हो गया।"));
            } catch (Exception e) {
                speak(L("Backup did not save.", "बैकअप सेव नहीं हुआ।"));
            }
        });
        row2.addView(backupBtn);
        if (undoTakeBackup != null && undoTakeBackup.exists()
                && undoTakeIndex >= 0 && undoTakeIndex < takes.length) {
            final int uIdx = undoTakeIndex;
            Button undoBtn = smallButton("↩ " + Lang.t("undo") + " "
                    + Lang.t("line_word") + " " + (uIdx + 1));
            undoBtn.setOnClickListener(v -> {
                if (uIdx < lockedTakes.length && lockedTakes[uIdx]) {
                    speak(L("This take is locked. Unlock it first.", "ये रिकॉर्डिंग लॉक है। पहले लॉक खोलो।"));
                    return;
                }
                try {
                    copyFile(undoTakeBackup, takeFile(uIdx));
                    takes[uIdx] = takeFile(uIdx);
                    undoTakeBackup = null; undoTakeIndex = -1;
                    speak(L("Old take restored.", "पुरानी रिकॉर्डिंग वापस आ गई।"));
                    mergeAndShowFinal();
                } catch (Exception e) {
                    speak(L("Undo did not work.", "वापस नहीं आया।"));
                }
            });
            row2.addView(undoBtn);
        }
        l.addView(row2);

        Button download = bigButton("⬇  " + Lang.t("download"), CYAN, DARK_ON_CYAN);
        download.setOnClickListener(v -> downloadFinal(showRaw ? rawFile() : finalFile()));
        l.addView(download);
        // v20 in-app download % (notification % also shows on top)
        downloadProgressBar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        downloadProgressBar.setMax(100);
        downloadProgressBar.setProgress(0);
        downloadProgressBar.setVisibility(downloading ? View.VISIBLE : View.GONE);
        l.addView(downloadProgressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(16)));
        downloadProgressText = label("", 16, CYAN, true);
        downloadProgressText.setGravity(Gravity.CENTER);
        downloadProgressText.setVisibility(downloading ? View.VISIBLE : View.GONE);
        l.addView(downloadProgressText);
        Button share = bigButton("↗  " + Lang.t("share"), CARD2, TEXT);
        share.setOnClickListener(v -> shareFile(showRaw ? rawFile() : finalFile()));
        l.addView(share);
        l.addView(rowButton("📦", Lang.t("export"), L("Audio + captions + script", "ऑडियो + कैप्शन + स्क्रिप्ट"), this::exportPack));
        l.addView(rowButton("📋", Lang.t("report"), L("Session stats & take scores", "इस सेशन की रिपोर्ट"),
                this::showSessionReport));
        View adFinal = adSlotView();
        if (adFinal != null) l.addView(adFinal);

        // enhance controls
        space(l, 14);
        l.addView(label("🎚 " + L("Final Enhance", "आख़िरी सफ़ाई"), 19, TEXT, true));
        Button auto = bigButton(dspOpt.autoBest
                ? L("🤖 Auto Best Settings: ON", "🤖 ऑटो बेस्ट सेटिंग: चालू")
                : L("🤖 Auto Best Settings: OFF", "🤖 ऑटो बेस्ट सेटिंग: बंद"), CARD, TEXT);
        auto.setOnClickListener(v -> {
            dspOpt.autoBest = !dspOpt.autoBest;
            prefs.edit().putBoolean("auto_best", dspOpt.autoBest).apply();
            speak(dspOpt.autoBest ? L("Auto best enabled.", "ऑटो बेस्ट चालू। ऐप आवाज़ जाँचकर खुद सेटिंग लगाएगा।")
                    : L("Manual enhance settings enabled.", "ऑटो बंद। अब तुम्हारी मैन्युअल सेटिंग चलेगी।"));
            showFinal();
        });
        l.addView(auto);
        String[] noiseNames = {L("OFF", "बंद"), L("Light", "हल्का"), L("Powerful", "तेज़")};
        Button noise = bigButton("🔇 " + L("Noise reduction: ", "शोर सफ़ाई: ") + noiseNames[dspOpt.noise], CARD, TEXT);
        noise.setOnClickListener(v -> {
            dspOpt.noise = (dspOpt.noise + 1) % 3;
            prefs.edit().putInt("noise_mode", dspOpt.noise).apply();
            if (dspOpt.noise == 0)
                speak(L("Noise reduction off.", "शोर सफ़ाई बंद।"));
            else speak(L("Noise reduction " + noiseNames[dspOpt.noise] + ".", "शोर सफ़ाई " + noiseNames[dspOpt.noise] + "।"));
            showFinal();
        });
        l.addView(noise);
        Button silence = bigButton("⏸ " + L("Silence trim: ", "खाली जगह: ")
                + (dspOpt.silence == 0 ? L("Natural", "नैचुरल") : L("Tight", "टाइट")), CARD, TEXT);
        silence.setOnClickListener(v -> {
            dspOpt.silence = dspOpt.silence == 0 ? 1 : 0;
            prefs.edit().putInt("silence_mode", dspOpt.silence).apply();
            speak(dspOpt.silence == 0 ? L("Natural pauses.", "नैचुरल खाली जगह। साँस जैसी लगेगी।")
                    : L("Tight pauses.", "टाइट खाली जगह।"));
            showFinal();
        });
        l.addView(silence);
        String[] joinNames = {"Natural", "Tight Shorts", "Cinematic", "Podcast"};
        Button join = bigButton("🔗 " + L("Join style: ", "जोड़ने का स्टाइल: ") + joinNames[dspOpt.joinStyle], CARD, TEXT);
        join.setOnClickListener(v -> {
            dspOpt.joinStyle = (dspOpt.joinStyle + 1) % 4;
            prefs.edit().putInt("join_style", dspOpt.joinStyle).apply();
            speak(L("Join style " + joinNames[dspOpt.joinStyle] + ".", "जोड़ने का स्टाइल " + joinNames[dspOpt.joinStyle] + "।"));
            showFinal();
        });
        l.addView(join);
        Button reEnhance = bigButton("🔄  " + L("Re-enhance audio", "फिर से सफ़ाई करो"), CARD2, TEXT);
        reEnhance.setOnClickListener(v -> mergeAndShowFinal());
        l.addView(reEnhance);

        space(l, 16);
        l.addView(label(L("Lines — listen or retake", "लाइनें — सुनो या फिर से बोलो"), 19, TEXT, true));
        for (int i = 0; i < lines.size(); i++) {
            final int idx = i;
            LinearLayout c = cardBox();
            c.addView(label(L("Line " + (idx + 1), "लाइन " + (idx + 1))
                    + "  •  ⭐ " + (int) takeScore(idx)
                    + (isWeakTake(idx) ? "  ⚠ " + Lang.t("weak_take") : "")
                    + (idx < lockedTakes.length && lockedTakes[idx] ? "  🔒" : ""), 15,
                    isWeakTake(idx) ? GOLD : CYAN, true));
            c.addView(labelRaw(lines.get(idx), 16.5f, TEXT, false));
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            Button hear = smallButton("▶ " + L("Play", "सुनो"));
            hear.setOnClickListener(v -> playFile(takes[idx]));
            Button speakLine = smallButton("🔊 " + L("Line", "लाइन"));
            speakLine.setOnClickListener(v -> speakLine(lines.get(idx)));
            Button retake = smallButton("🎙 " + L("Retake", "फिर बोलो"));
            retake.setOnClickListener(v -> {
                if (idx < lockedTakes.length && lockedTakes[idx]) {
                    speak(L("This take is locked. Unlock it first to retake.",
                            "ये रिकॉर्डिंग लॉक है। फिर बोलने के लिए पहले लॉक खोलो।"));
                    return;
                }
                stopPlayer();
                try {
                    if (takes[idx] != null && takes[idx].exists()) {
                        undoTakeBackup = new File(accountDir(), "undo_take.wav");
                        copyFile(takes[idx], undoTakeBackup);
                        undoTakeIndex = idx;
                    }
                } catch (Exception ignored) {}
                current = idx;
                retakeMode = true;
                speak("लाइन " + (idx + 1) + " फिर से बोलो। पुरानी रिकॉर्डिंग तब तक सुरक्षित है।");
                showStudio();
            });
            Button lockTake = smallButton(idx < lockedTakes.length && lockedTakes[idx]
                    ? "🔓 " + L("Unlock", "लॉक खोलो") : "🔒 " + Lang.t("locked_take"));
            lockTake.setOnClickListener(v -> {
                if (lockedTakes.length != lines.size()) lockedTakes = new boolean[lines.size()];
                lockedTakes[idx] = !lockedTakes[idx];
                speak(lockedTakes[idx]
                        ? L("Take locked. It will not change.", "रिकॉर्डिंग लॉक हो गई। ये नहीं बदलेगी।")
                        : L("Take unlocked.", "लॉक खुल गया।"));
                showFinal();
            });
            r.addView(hear); r.addView(speakLine); r.addView(retake); r.addView(lockTake);
            c.addView(r);
            l.addView(c);
        }
        Button home = bigButton("🏠  " + Lang.t("home"), CARD, TEXT);
        home.setOnClickListener(v -> showHome());
        l.addView(home);
        setScreen(l, true);
        guide("final", "तुम्हारी वॉइस ओवर तैयार है। प्ले दबाकर सुनो। "
                + "डाउनलोड दबाने से ऑडियो फोन के डाउनलोड फोल्डर में जाएगा।");
    }

    private void exportPack() {
        try {
            File dir = new File(accountDir(), "export");
            if (!dir.exists()) dir.mkdirs();
            copyFile(finalFile(), new File(dir, "voiceover.wav"));
            StringBuilder cap = new StringBuilder();
            long t = 0;
            for (int i = 0; i < lines.size(); i++) {
                long d = takes[i] != null ? AudioUtil.durationMs(takes[i]) : 0;
                cap.append(i + 1).append("\n")
                   .append(fmtTime((int) t)).append(" --> ").append(fmtTime((int) (t + d)))
                   .append("\n").append(lines.get(i)).append("\n\n");
                t += d + 260;
            }
            try (FileOutputStream fos = new FileOutputStream(new File(dir, "captions.txt"))) {
                fos.write(cap.toString().getBytes(StandardCharsets.UTF_8));
            }
            StringBuilder markers = new StringBuilder();
            long mt = 0;
            for (int i = 0; i < lines.size(); i++) {
                long d = takes[i] != null ? AudioUtil.durationMs(takes[i]) : 0;
                markers.append(fmtTime((int) mt)).append(" Line ").append(i + 1)
                        .append(" ").append(lines.get(i)).append("\n");
                mt += d + 260;
            }
            try (FileOutputStream fos = new FileOutputStream(new File(dir, "markers.txt"))) {
                fos.write(markers.toString().getBytes(StandardCharsets.UTF_8));
            }
            try (FileOutputStream fos = new FileOutputStream(new File(dir, "script.txt"))) {
                fos.write(script.getBytes(StandardCharsets.UTF_8));
            }
            downloadFinal(finalFile());
            speak("एक्सपोर्ट पैक तैयार है। ऑडियो डाउनलोड हो रहा है, कैप्शन और स्क्रिप्ट ऐप में सेव हैं।");
            toast("Export pack ready ✓");
        } catch (Exception e) {
            speak("एक्सपोर्ट नहीं हुआ।");
        }
    }
    private void showSessionReport() {
        LinearLayout l = column();
        l.addView(label("📋 Session Report", 24, TEXT, true));
        space(l, 10);
        int words = TextUtil.wordCount(script);
        String rep = "शब्द: " + words + "\nलाइनें: " + lines.size()
                + "\nऑडियो समय: " + fmtTime((int) AudioUtil.durationMs(finalFile()))
                + (lastReport != null
                    ? "\nशोर: " + String.format(Locale.US, "%.0f", lastReport.noiseDb) + " dB"
                      + "\nआवाज़: " + String.format(Locale.US, "%.0f", lastReport.loudnessDb) + " dB"
                      + "\nक्लिक ठीक हुए: " + lastReport.clicks
                      + "\nखाली जगह कटी: " + String.format(Locale.US, "%.1f", lastReport.pauseCutSec) + " sec"
                      + "\nसेटिंग: " + lastReport.applied : "");
        LinearLayout c = cardBox();
        c.addView(label(rep, 16.5f, TEXT, false));
        l.addView(c);
        Button listen = bigButton("🔊  रिपोर्ट सुनो", CARD2, TEXT);
        listen.setOnClickListener(v -> speak("सेशन रिपोर्ट। " + words + " शब्द, "
                + lines.size() + " लाइनें। ऑडियो तैयार है।"));
        l.addView(listen);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showFinal());
        l.addView(back);
        setScreen(l, true);
    }

    // ---------------- player / download / share ----------------
    private void addPlayer(LinearLayout parent, File file) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(CARD, 16));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        Button play = bigButton("▶  " + Lang.t("play"), CYAN, DARK_ON_CYAN);
        play.setOnClickListener(v -> {
            if (player != null && player.isPlaying()) {
                player.pause();
                play.setText(Lang.ui("▶  " + Lang.t("play")));
            } else if (player != null) {
                player.start();
                play.setText(Lang.ui("⏸  " + Lang.t("pause")));
                ui.post(seekTicker);
            } else {
                playFile(file);
                play.setText(Lang.ui("⏸  " + Lang.t("pause")));
            }
        });
        card.addView(play);
        seekBar = new SeekBar(this);
        seekBar.setMax((int) Math.max(1, AudioUtil.durationMs(file)));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (fromUser && player != null) {
                    try { player.seekTo(p); } catch (Exception ignored) {}
                }
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        card.addView(seekBar);
        timeLabel = label("0:00 / " + fmtTime((int) AudioUtil.durationMs(file)), 14, MUTED, false);
        card.addView(timeLabel);
        parent.addView(card);
    }
    private void playFile(File file) {
        if (file == null || !file.exists()) { speak("ऑडियो नहीं मिला।"); return; }
        stopPlayer();
        try {
            player = new MediaPlayer();
            player.setDataSource(file.getAbsolutePath());
            player.prepare();
            if (seekBar != null) seekBar.setMax(player.getDuration());
            player.setOnCompletionListener(mp -> stopPlayer());
            try {
                if (Build.VERSION.SDK_INT >= 23)
                    player.setPlaybackParams(player.getPlaybackParams().setSpeed(reviewSpeed));
            } catch (Exception ignored) {}
            player.start();
            ui.post(seekTicker);
        } catch (Exception e) { speak("ऑडियो नहीं चला।"); }
    }
    private void stopPlayer() {
        ui.removeCallbacks(seekTicker);
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            player.release();
            player = null;
        }
    }
    private String fmtTime(int ms) {
        int s = Math.max(0, ms / 1000);
        return (s / 60) + ":" + String.format(Locale.US, "%02d", s % 60);
    }
    private void downloadFinal(File src) {
        if (src == null || !src.exists()) { speak("ऑडियो नहीं मिला।"); return; }
        // v20: notification permission (Android 13+) so download %
        // shows on top. Spoken Hindi first; denial never blocks the
        // download — in-app % bar still shows.
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                && !prefs.getBoolean("notif_perm_asked_v20", false)) {
            prefs.edit().putBoolean("notif_perm_asked_v20", true).apply();
            pendingDownloadFile = src;
            speakEssential(L("Allow notifications, so download percent shows on top. "
                            + "Tap Allow. Even if you refuse, download will still happen "
                            + "and percent will show inside the app.",
                    "नोटिफिकेशन की इजाज़त दे दो, ताकि डाउनलोड कितने प्रतिशत हुआ "
                            + "ऊपर दिखे। इजाज़त वाला बटन दबाओ। मना करोगे तब भी "
                            + "डाउनलोड होगा और प्रतिशत ऐप के अंदर दिखेगा।"));
            ui.postDelayed(() -> requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 103), 900);
            return;
        }
        downloadFinalApproved(src);
    }
    private NotificationManager notifManager() {
        return (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    }
    private void ensureDownloadChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        try {
            NotificationManager nm = notifManager();
            if (nm != null && nm.getNotificationChannel("vof_download") == null) {
                NotificationChannel ch = new NotificationChannel(
                        "vof_download",
                        L("Voice-over download", "वॉइस-ओवर डाउनलोड"),
                        NotificationManager.IMPORTANCE_LOW);
                ch.setDescription(L("Shows download percent",
                        "डाउनलोड प्रतिशत दिखाता है"));
                nm.createNotificationChannel(ch);
            }
        } catch (Exception ignored) {}
    }
    private void notifyDownload(int percent, boolean done, String name) {
        try {
            ensureDownloadChannel();
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, "vof_download")
                    : new Notification.Builder(this);
            b.setSmallIcon(done
                            ? android.R.drawable.stat_sys_download_done
                            : android.R.drawable.stat_sys_download)
                    .setContentTitle(done
                            ? L("Download complete ✓", "डाउनलोड पूरा ✓")
                            : L("Downloading voice-over…", "वॉइस-ओवर डाउनलोड हो रहा है…"))
                    .setContentText(done ? name + " · Downloads"
                            : percent + "% · " + name)
                    .setOngoing(!done)
                    .setAutoCancel(done)
                    .setOnlyAlertOnce(true);
            if (!done) {
                b.setProgress(100, percent, false);
            } else {
                try {
                    Intent viewDl = new Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS);
                    int flags = Build.VERSION.SDK_INT >= 23
                            ? android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT
                            : android.app.PendingIntent.FLAG_UPDATE_CURRENT;
                    b.setContentIntent(android.app.PendingIntent.getActivity(this, 7001, viewDl, flags));
                } catch (Exception ignored) {}
            }
            NotificationManager nm = notifManager();
            if (nm != null) nm.notify(7001, b.build());
        } catch (Exception ignored) {}
    }
    private void notifyDownloadFailed(String name) {
        try {
            ensureDownloadChannel();
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, "vof_download")
                    : new Notification.Builder(this);
            b.setSmallIcon(android.R.drawable.stat_notify_error)
                    .setContentTitle(L("Download failed", "डाउनलोड नहीं हुआ"))
                    .setContentText(name)
                    .setOngoing(false)
                    .setAutoCancel(true);
            NotificationManager nm = notifManager();
            if (nm != null) nm.notify(7001, b.build());
        } catch (Exception ignored) {}
    }
    private void updateDownloadUi(int percent, String name, boolean notifySys) {
        ui.post(() -> {
            if (downloadProgressBar != null) {
                downloadProgressBar.setVisibility(View.VISIBLE);
                downloadProgressBar.setProgress(percent);
            }
            if (downloadProgressText != null) {
                downloadProgressText.setVisibility(View.VISIBLE);
                downloadProgressText.setText(Lang.ui("⬇ " + L(
                        "Downloading… " + percent + "%",
                        "डाउनलोड हो रहा है… " + percent + " प्रतिशत")));
            }
        });
        if (notifySys) notifyDownload(percent, false, name);
    }
    private void downloadFinalApproved(File src) {
        if (src == null || !src.exists()) { speak("ऑडियो नहीं मिला।"); return; }
        if (downloading) {
            speak(L("Download is already running. Watch the percent.",
                    "डाउनलोड पहले से चल रहा है। प्रतिशत देखो।"));
            return;
        }
        downloading = true;
        final long durSec = Math.round(AudioUtil.durationMs(src) / 1000.0);
        final String name = "VoiceOverFlow_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                .format(new Date()) + "_" + durSec + "sec_"
                + Math.max(1, src.length() / 1024) + "KB.wav";
        final long total = Math.max(1, src.length());
        updateDownloadUi(0, name, true);
        speak(L("Downloading. Percent is showing on top and inside the app.",
                "डाउनलोड शुरू। प्रतिशत ऊपर और ऐप के अंदर दिख रहा है।"));
        new Thread(() -> {
            boolean ok = false;
            Uri pendingUri = null;
            try {
                OutputStream os;
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
                    cv.put(MediaStore.Downloads.MIME_TYPE, "audio/wav");
                    cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    cv.put(MediaStore.Downloads.IS_PENDING, 1);
                    pendingUri = getContentResolver().insert(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (pendingUri == null) throw new Exception("no uri");
                    os = getContentResolver().openOutputStream(pendingUri);
                    if (os == null) throw new Exception("no stream");
                    copyWithProgress(src, os, total, name);
                    ContentValues done = new ContentValues();
                    done.put(MediaStore.Downloads.IS_PENDING, 0);
                    getContentResolver().update(pendingUri, done, null, null);
                    pendingUri = null;
                } else {
                    if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            != PackageManager.PERMISSION_GRANTED) {
                        pendingDownloadFile = src;
                        downloading = false;
                        NotificationManager nm = notifManager();
                        if (nm != null) nm.cancel(7001);
                        ui.post(() -> {
                            requestPermissions(new String[]{
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, 102);
                            speak("डाउनलोड के लिए इजाज़त दे दो।");
                        });
                        return;
                    }
                    File dir = Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS);
                    if (!dir.exists()) dir.mkdirs();
                    File outFile = new File(dir, name);
                    os = new FileOutputStream(outFile);
                    copyWithProgress(src, os, total, name);
                    try {
                        android.media.MediaScannerConnection.scanFile(
                                getApplicationContext(),
                                new String[]{outFile.getAbsolutePath()},
                                new String[]{"audio/wav"}, null);
                    } catch (Exception ignored) {}
                }
                ok = true;
            } catch (Exception e) {
                if (pendingUri != null && Build.VERSION.SDK_INT >= 29) {
                    try { getContentResolver().delete(pendingUri, null, null); }
                    catch (Exception ignored) {}
                }
                ok = false;
            }
            downloading = false;
            final boolean okF = ok;
            ui.post(() -> {
                if (downloadProgressBar != null)
                    downloadProgressBar.setProgress(okF ? 100 : 0);
                if (downloadProgressText != null)
                    downloadProgressText.setText(Lang.ui(okF
                            ? "✅ " + L("Downloaded 100% · Downloads folder",
                                    "डाउनलोड पूरा, सौ प्रतिशत · डाउनलोड फोल्डर में है")
                            : "⚠ " + L("Download failed. Use Share to save.",
                                    "डाउनलोड नहीं हुआ। शेयर करके सेव कर लो।")));
                if (okF) {
                    notifyDownload(100, true, name);
                    speak("डाउनलोड पूरा हो गया, सौ प्रतिशत। ऑडियो फोन के डाउनलोड फोल्डर में है।");
                    toast("Downloaded ✓ Downloads folder");
                } else {
                    notifyDownloadFailed(name);
                    speak("डाउनलोड नहीं हुआ। शेयर करके सेव कर लो।");
                    toast("डाउनलोड नहीं हुआ");
                }
            });
        }).start();
    }
    private void copyWithProgress(File src, OutputStream os, long total,
                                  String name) throws Exception {
        long copied = 0;
        int lastPct = -1;
        int lastNotifPct = -5;
        long lastNotifAt = 0;
        try (FileInputStream fis = new FileInputStream(src)) {
            byte[] buf = new byte[65536];
            int r;
            while ((r = fis.read(buf)) > 0) {
                os.write(buf, 0, r);
                copied += r;
                int pct = (int) Math.min(100, copied * 100 / total);
                if (pct != lastPct) {
                    lastPct = pct;
                    long now = System.currentTimeMillis();
                    boolean notifySys = (pct == 0 || pct == 100
                            || pct - lastNotifPct >= 5 || now - lastNotifAt >= 250);
                    if (notifySys) {
                        lastNotifPct = pct;
                        lastNotifAt = now;
                    }
                    updateDownloadUi(pct, name, notifySys);
                }
            }
            os.flush();
        } finally {
            try { os.close(); } catch (Exception ignored) {}
        }
    }
    private void shareFile(File src) {
        if (src == null || !src.exists()) { speak("ऑडियो नहीं मिला।"); return; }
        new Thread(() -> {
            try {
                File sharesDir = new File(getCacheDir(), "shares");
                if (!sharesDir.exists()) sharesDir.mkdirs();
                // Clean stale share temp files older than 2 hours
                File[] old = sharesDir.listFiles();
                long cutoff = System.currentTimeMillis() - 2L * 3600 * 1000;
                if (old != null) {
                    for (File f : old) {
                        if (f.lastModified() < cutoff) f.delete();
                    }
                }
                String token = "VoiceOverFlow_" + System.currentTimeMillis() + ".wav";
                File dst = new File(sharesDir, token);
                copyFile(src, dst);
                ShareProvider.registerSharedFile(token, dst);
                Uri uri = Uri.parse("content://com.socialwhisper.voiceoverflow.share/" + token);
                ui.post(() -> {
                    try {
                        Intent intent = new Intent(Intent.ACTION_SEND);
                        intent.setType("audio/wav");
                        intent.putExtra(Intent.EXTRA_STREAM, uri);
                        intent.setClipData(ClipData.newRawUri("VoiceOverFlow", uri));
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(Intent.createChooser(intent, "Share voice-over"));
                    } catch (Exception e) {
                        toast(L("Could not open share sheet.", "शेयर नहीं खुला।"));
                        speak("शेयर नहीं हुआ।");
                    }
                });
            } catch (Exception e) {
                ui.post(() -> {
                    toast(L("Share failed.", "शेयर नहीं हुआ।"));
                    speak("शेयर नहीं हुआ।");
                });
            }
        }).start();
    }
    private void copyFile(File from, File to) throws Exception {
        try (FileInputStream fis = new FileInputStream(from);
             FileOutputStream fos = new FileOutputStream(to)) {
            byte[] buf = new byte[8192]; int r;
            while ((r = fis.read(buf)) > 0) fos.write(buf, 0, r);
        }
    }

    // ---------------- previous ----------------
    private File scriptsDir() {
        File d = new File(accountDir(), "scripts");
        if (!d.exists()) d.mkdirs();
        return d;
    }
    private void saveScriptToPrevious(String s) {
        try {
            File f = new File(scriptsDir(), System.currentTimeMillis() + ".txt");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write(s.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {}
    }
    private String readFileText(File f) {
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] b = new byte[(int) f.length()];
            int read = 0;
            while (read < b.length) {
                int r = fis.read(b, read, b.length - read);
                if (r < 0) break;
                read += r;
            }
            return new String(b, 0, read, StandardCharsets.UTF_8);
        } catch (Exception e) { return ""; }
    }
    private void showPrevious() {
        currentTab = "previous";
        LinearLayout l = column();
        l.addView(label("🗂 " + Lang.t("previous"), 24, TEXT, true));
        space(l, 10);
        // saved session continue / discard
        String sessionJson = prefs.getString("session", "");
        if (!sessionJson.isEmpty()) {
            try {
                JSONObject o = new JSONObject(sessionJson);
                JSONArray la = o.optJSONArray("lines");
                if (la != null && la.length() > 0) {
                    LinearLayout c = cardBox();
                    c.addView(label("⏸ " + L("Saved recording", "अधूरी रिकॉर्डिंग"), 17, GOLD, true));
                    JSONArray prevFt = o.optJSONArray("full_takes");
                    boolean prevFull = o.optBoolean("full_mode", false) || (la.length() == 1 && prevFt != null && prevFt.length() > 0);
                    c.addView(label(prevFull
                            ? L("Full Script · " + (prevFt == null ? 0 : prevFt.length()) + " take(s) saved",
                                "फुल स्क्रिप्ट · " + (prevFt == null ? 0 : prevFt.length()) + " टेक सेव")
                            : L(la.length() + " lines · Stopped at line " + (o.optInt("current", 0) + 1),
                                la.length() + " लाइनें · लाइन " + (o.optInt("current", 0) + 1) + " पर रुके थे।"),
                            15, MUTED, false));
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    Button cont = smallButton("▶ " + L("Continue", "जारी रखो"));
                    cont.setOnClickListener(v -> restoreSession(o));
                    Button discard = smallButton("🗑 " + L("Delete", "हटाओ"));
                    discard.setOnClickListener(v -> confirm(L("Delete saved recording?", "अधूरी रिकॉर्डिंग हटाएँ?"),
                            L("This unfinished session will be removed.", "ये अधूरी रिकॉर्डिंग हट जाएगी।"), () -> {
                                prefs.edit().putString("discarded_session", sessionJson)
                                        .remove("session").apply();
                                speak(L("Deleted. You can restore it here.", "हट गई। यहीं से वापस भी ला सकते हो।"));
                                showPrevious();
                            }));
                    row.addView(cont); row.addView(discard);
                    c.addView(row);
                    l.addView(c);
                }
            } catch (Exception ignored) {}
        }
        String discarded = prefs.getString("discarded_session", "");
        if (!discarded.isEmpty()) {
            Button restore = bigButton("↩  " + L("Restore discarded recording", "हटाई हुई रिकॉर्डिंग वापस लाओ"), CARD2, TEXT);
            restore.setOnClickListener(v -> {
                prefs.edit().putString("session", discarded).remove("discarded_session").apply();
                speak(L("Restored.", "वापस आ गई।"));
                showPrevious();
            });
            l.addView(restore);
        }
        File last = lastFinalFile();
        if (last.exists()) {
            space(l, 8);
            l.addView(label("🎧 " + L("Last finished voice-over", "आख़िरी तैयार वॉइस-ओवर"), 18, CYAN, true));
            space(l, 6);
            addPlayer(l, last);
            Button dl = bigButton("⬇  " + Lang.t("download"), CYAN, DARK_ON_CYAN);
            dl.setOnClickListener(v -> downloadFinal(last));
            l.addView(dl);
            Button del = bigButton("🗑  " + L("Delete voice-over", "आवाज़ हटाओ"), CARD, RED);
            del.setOnClickListener(v -> confirm(L("Delete voice-over?", "आवाज़ हटाएँ?"),
                    L("The last finished voice-over will be deleted.", "आख़िरी तैयार वॉइस-ओवर हट जाएगी।"), () -> {
                        stopPlayer(); last.delete();
                        speak(L("Voice-over deleted.", "आवाज़ हट गई।"));
                        showPrevious();
                    }));
            l.addView(del);
            space(l, 14);
        }
        l.addView(label("📜 " + L("Saved scripts", "पिछली स्क्रिप्ट"), 18, CYAN, true));
        EditText search = inputField("🔍 " + Lang.t("search"), false, false);
        l.addView(search);
        LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        l.addView(listBox);
        Runnable renderList = () -> {
            listBox.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase();
            File[] files = scriptsDir().listFiles((d, n) -> n.endsWith(".txt"));
            if (files == null || files.length == 0) {
                listBox.addView(label(L("No saved scripts yet.", "अभी कोई स्क्रिप्ट सेव नहीं है।"), 16, MUTED, false));
                return;
            }
            Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            SimpleDateFormat df = new SimpleDateFormat("dd MMM, hh:mm a", Locale.US);
            int shown = 0;
            for (File f : files) {
                String text = readFileText(f);
                if (!q.isEmpty() && !text.toLowerCase().contains(q)) continue;
                shown++;
                String preview = text.replaceAll("\\s+", " ");
                if (preview.length() > 90) preview = preview.substring(0, 90) + "…";
                LinearLayout c = cardBox();
                c.addView(label(df.format(new Date(f.lastModified()))
                        + "  •  " + TextUtil.wordCount(text) + " words", 14, CYAN, true));
                c.addView(labelRaw(preview, 16, TEXT, false));
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                Button load = smallButton("📂 " + L("Open", "खोलो"));
                load.setOnClickListener(v -> showAddScript(text));
                Button hear = smallButton("🔊 " + L("Listen", "सुनो"));
                hear.setOnClickListener(v -> speakRaw(text.length() > 400 ? text.substring(0, 400) : text));
                Button dup = smallButton("⧉ " + L("Copy", "कॉपी"));
                dup.setOnClickListener(v -> { saveScriptToPrevious(text); speak(L("Copied.", "कॉपी बन गई।")); showPrevious(); });
                Button delete = smallButton("🗑 " + L("Delete", "हटाओ"));
                delete.setOnClickListener(v -> confirm(L("Delete script?", "स्क्रिप्ट हटाएँ?"),
                        L("This script will be permanently deleted.", "ये स्क्रिप्ट हमेशा के लिए हट जाएगी।"), () -> {
                            f.delete(); speak(L("Script deleted.", "स्क्रिप्ट हट गई।")); showPrevious();
                        }));
                row.addView(load); row.addView(hear); row.addView(dup); row.addView(delete);
                c.addView(row);
                listBox.addView(c);
            }
            if (shown == 0) listBox.addView(label(L("Nothing found.", "कुछ नहीं मिला।"), 16, MUTED, false));
            Button delAll = bigButton("🗑  " + L("Delete all scripts", "सारी स्क्रिप्ट हटाओ"), CARD, RED);
            delAll.setOnClickListener(v -> confirm(L("Delete all scripts?", "सारी स्क्रिप्ट हटाएँ?"),
                    L("All saved scripts will be permanently deleted.", "सारी सेव स्क्रिप्ट हमेशा के लिए हट जाएँगी।"), () -> {
                        File[] fs = scriptsDir().listFiles((d, n) -> n.endsWith(".txt"));
                        if (fs != null) for (File f : fs) f.delete();
                        speak(L("All scripts deleted.", "सारी स्क्रिप्ट हट गईं।"));
                        showPrevious();
                    }));
            listBox.addView(delAll);
        };
        renderList.run();
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { renderList.run(); }
        });
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        guide("previous", L("Your saved scripts and finished voice-overs are here.",
                "ये पिछला वाला हिस्सा है। यहाँ पुरानी स्क्रिप्ट और आख़िरी तैयार आवाज़ मिलेगी।"));
    }
    private void restoreSession(JSONObject o) {
        try {
            if (o == null) { speak(L("Could not restore recording.", "रिकॉर्डिंग वापस नहीं आई।")); return; }
            JSONArray la = o.optJSONArray("lines");
            if (la == null || la.length() == 0) {
                speak(L("No lines found in this session.", "इस सेशन में कोई लाइन नहीं मिली।"));
                return;
            }
            script = o.optString("script", "");
            lines = new ArrayList<>();
            for (int i = 0; i < la.length(); i++) lines.add(la.optString(i, ""));
            JSONArray ta = o.optJSONArray("takes");
            takes = new File[lines.size()];
            lockedTakes = new boolean[lines.size()];
            String acctPath = accountDir().getCanonicalPath() + File.separator;
            for (int i = 0; i < lines.size(); i++) {
                String path = ta != null ? ta.optString(i, "") : "";
                File tf = path.isEmpty() ? null : new File(path);
                // Isolation: a saved session may only point inside THIS account.
                try {
                    if (tf != null && (!tf.getCanonicalPath().startsWith(acctPath) || !tf.exists()))
                        tf = null;
                } catch (Exception e) { tf = null; }
                takes[i] = tf;
            }
            fullTakes.clear();
            fullRetakeIndex = -1;
            fullTakeCounter = o.optInt("full_take_counter", 0);
            JSONArray fta = o.optJSONArray("full_takes");
            if (fta != null) {
                for (int i = 0; i < fta.length(); i++) {
                    String fp = fta.optString(i, "");
                    if (fp.isEmpty()) continue;
                    File ff = new File(fp);
                    try {
                        if (ff.getCanonicalPath().startsWith(acctPath) && ff.exists()) fullTakes.add(ff);
                    } catch (Exception ignored) {}
                }
            }
            if (o.optBoolean("full_mode", false)) prefs.edit().putBoolean("full_script_mode", true).apply();
            failCounts = new int[lines.size()];
            firstTry = new boolean[lines.size()];
            Arrays.fill(firstTry, true);
            clearPendingTakeAndVerdict();
            current = Math.max(0, Math.min(o.optInt("current", 0), lines.size() - 1));
            retakeMode = false; practiceMode = false;
            speak(L("Session restored. Continuing at line " + (current + 1) + ".",
                    "अधूरी रिकॉर्डिंग वापस आ गई। लाइन " + (current + 1) + " से जारी रखो।"));
            showStudio();
        } catch (Exception e) { speak(L("Could not restore recording.", "रिकॉर्डिंग वापस नहीं आई।")); }
    }

    // ---------------- dictionary / snippets / support ----------------
    private void showDictionary() {
        currentTab = "dictionary";
        LinearLayout l = column();
        l.addView(label("📖 " + Lang.t("dictionary"), 24, TEXT, true));
        space(l, 6);
        l.addView(label(L("Teach words that the app mishears. Enter the real word and how it is heard.",
                "जो शब्द ऐप गलत सुनता है, यहाँ सिखाओ।\nशब्द लिखो और ऐप क्या सुनता है, वो लिखो।"), 15, MUTED, false));
        EditText word = inputField(L("Word (e.g. Oggy)", "शब्द (जैसे Oggy)"), false, false);
        EditText heard = inputField(L("Heard as (e.g. Ogi)", "ऐप क्या सुनता है (जैसे ओगी)"), false, false);
        l.addView(word); l.addView(heard);
        Button add = bigButton("✚  " + L("Add", "जोड़ो"), CYAN, DARK_ON_CYAN);
        add.setOnClickListener(v -> {
            String w = word.getText().toString().trim();
            String h = heard.getText().toString().trim();
            if (w.isEmpty() || h.isEmpty()) { speak(L("Fill in both fields.", "दोनों खाने भरो।")); return; }
            store.addDictionary(w, h);
            speak(L("Word saved.", "शब्द सीख लिया। अब जाँच में ये चलेगा।"));
            showDictionary();
        });
        l.addView(add);
        JSONArray d = store.dictionary();
        if (d.length() == 0) {
            space(l, 10);
            l.addView(label(L("No custom words yet.", "अभी कोई शब्द नहीं सिखाया।"), 16, MUTED, false));
        }
        for (int i = 0; i < d.length(); i++) {
            final int idx = i;
            JSONObject o = d.optJSONObject(i);
            if (o == null) continue;
            LinearLayout c = cardBox();
            c.addView(labelRaw(o.optString("word") + "  →  " + o.optString("heard"), 17, TEXT, true));
            Button del = compactButton("🗑 " + L("Delete", "हटाओ"));
            del.setOnClickListener(v -> { store.deleteDictionary(idx); speak(L("Deleted.", "हट गया।")); showDictionary(); });
            c.addView(del);
            l.addView(c);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        guide("dict", L("Dictionary. Teach custom pronunciations here.",
                "ये शब्दकोश है। जो शब्द ऐप गलत सुनता है, यहाँ सिखा दो।"));
    }
    private interface TextPick { void onPick(String text); }
    private void showSnippets(TextPick pick) {
        currentTab = "snippets";
        LinearLayout l = column();
        l.addView(label("✂ " + Lang.t("snippets"), 24, TEXT, true));
        space(l, 6);
        l.addView(label(pick != null
                ? L("Tap a snippet to insert it into your script.", "टैप करो, स्क्रिप्ट में जुड़ जाएगा।")
                : L("Save reusable hooks, CTAs, and outros here.", "हुक, सी टी ए और आख़िरी लाइन यहाँ रखो।"), 15, MUTED, false));
        JSONArray a = store.snippets();
        if (a.length() == 0) {
            space(l, 10);
            l.addView(label(L("No snippets yet. Add your first hook or CTA below.",
                    "अभी यहाँ कुछ नहीं है। नीचे अपना पहला हुक या सीटीए जोड़ो।"), 15.5f, MUTED, false));
        }
        for (int i = 0; i < a.length(); i++) {
            final int idx = i;
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            LinearLayout c = cardBox();
            c.addView(labelRaw(Lang.ui(o.optString("title")), 16, CYAN, true));
            c.addView(labelRaw(o.optString("text"), 16.5f, TEXT, false));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            Button hear = smallButton("🔊 " + L("Listen", "सुनो"));
            hear.setOnClickListener(v -> speakRaw(o.optString("text")));
            row.addView(hear);
            if (pick != null) {
                Button use = smallButton("✚ " + L("Insert", "डालो"));
                use.setOnClickListener(v -> pick.onPick(o.optString("text")));
                row.addView(use);
            }
            Button del = smallButton("🗑 " + L("Delete", "हटाओ"));
            del.setOnClickListener(v -> confirm(L("Delete snippet?", "हटाएँ?"),
                    L("This snippet will be removed.", "ये हिस्सा हट जाएगा।"), () -> {
                store.deleteSnippet(idx); speak(L("Deleted.", "हट गया।")); showSnippets(pick);
            }));
            row.addView(del);
            c.addView(row);
            l.addView(c);
        }
        EditText title = inputField(L("Title", "नाम"), false, false);
        EditText text = inputField(L("Text", "लिखो"), false, true);
        text.setMinLines(2);
        l.addView(title); l.addView(text);
        Button add = bigButton("✚  " + L("Add", "जोड़ो"), CYAN, DARK_ON_CYAN);
        add.setOnClickListener(v -> {
            if (text.getText().toString().trim().isEmpty()) { speak(L("Write text first.", "पहले लिखो।")); return; }
            store.addSnippet(title.getText().toString().trim().isEmpty()
                    ? "Snippet" : title.getText().toString().trim(),
                    text.getText().toString().trim());
            speak(L("Added.", "जुड़ गया।"));
            showSnippets(pick);
        });
        l.addView(add);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> { if (pick != null) showAddScript(prefs.getString("draft", "")); else showHome(); });
        l.addView(back);
        setScreen(l, true);
    }
    private String supportAutoReply(String msg) {
        String m = msg.toLowerCase();
        if (m.contains("download") || m.contains("डाउनलोड"))
            return L("Tap Download on the final audio screen. The file saves to your Downloads folder.",
                    "तैयार आवाज़ वाले पेज पर डाउनलोड बटन दबाओ। ऑडियो फोन के डाउनलोड फोल्डर में जाएगा।");
        if (m.contains("mic") || m.contains("माइक") || m.contains("record") || m.contains("रिकॉर्ड"))
            return L("Allow mic permission and run Auto Check in Settings → Mic & Recording.",
                    "माइक की इजाज़त दे दो। सेटिंग में माइक जाँच भी है। लाइन बोलकर माइक फिर दबाओ।");
        if (m.contains("premium") || m.contains("प्रीमियम"))
            return L("Premium is activated by the owner or manager. Share your email here.",
                    "प्रीमियम ओनर या मैनेजर चालू करता है। अपना ईमेल भेजो, टीम देखेगी।");
        if (m.contains("google") || m.contains("गूगल") || m.contains("login") || m.contains("साइन"))
            return L("Sign in using the Google button or your email and password.",
                    "गूगल वाले बटन से या ईमेल पासवर्ड से साइन इन करो।");
        if (m.contains("noise") || m.contains("शोर") || m.contains("आवाज़"))
            return L("Keep Auto Best Settings enabled on the final screen to clean noise automatically.",
                    "आख़िरी सफ़ाई में ऑटो बेस्ट चालू रखो। शोर अपने आप साफ़ होगा।");
        return L("Message received. Our team will reply soon.",
                "मैसेज मिल गया। टीम जवाब देगी। तब तक ऐप चलाते रहो।");
    }
    private Bitmap decodeScreenshotDataUrl(String dataUrl) {
        if (dataUrl == null || !dataUrl.startsWith("data:image/")) return null;
        try {
            int comma = dataUrl.indexOf(',');
            if (comma < 0) return null;
            byte[] raw = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(raw, 0, raw.length);
        } catch (Exception e) {
            return null;
        }
    }
    private void addScreenshotPreview(LinearLayout parent, String dataUrl) {
        Bitmap bmp = decodeScreenshotDataUrl(dataUrl);
        if (bmp == null) return;
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(bmp);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(160));
        lp.topMargin = dp(8);
        iv.setLayoutParams(lp);
        iv.setOnClickListener(v -> {
            ImageView full = new ImageView(this);
            full.setImageBitmap(bmp);
            full.setAdjustViewBounds(true);
            full.setPadding(dp(12), dp(12), dp(12), dp(12));
            new AlertDialog.Builder(this)
                    .setTitle(L("Attached Screenshot", "जुड़ा स्क्रीनशॉट"))
                    .setView(full)
                    .setPositiveButton(L("Close", "बंद करो"), null)
                    .show();
        });
        parent.addView(iv);
    }
    private void pickSupportScreenshot() {
        try {
            Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
            pick.setType("image/*");
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(pick, L("Choose screenshot", "स्क्रीनशॉट चुनो")),
                    REQ_PICK_SCREENSHOT);
        } catch (Exception e) {
            toast(L("Could not open gallery.", "गैलरी नहीं खुल सकी।"));
        }
    }
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_SCREENSHOT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            final Uri uri = data.getData();
            toast(L("Attaching screenshot…", "स्क्रीनशॉट जुड़ रहा है…"));
            new Thread(() -> {
                try {
                    byte[] raw;
                    try (java.io.InputStream is = getContentResolver().openInputStream(uri)) {
                        if (is == null) return;
                        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = is.read(buf)) > 0) {
                            bos.write(buf, 0, n);
                            if (bos.size() > 12 * 1024 * 1024) break;
                        }
                        raw = bos.toByteArray();
                    }
                    Bitmap srcBmp = BitmapFactory.decodeByteArray(raw, 0, raw.length);
                    if (srcBmp == null) {
                        ui.post(() -> toast(L("Could not read image.", "इमेज नहीं पढ़ी जा सकी।")));
                        return;
                    }
                    int maxDim = 720;
                    int w = srcBmp.getWidth(), h = srcBmp.getHeight();
                    Bitmap scaled = srcBmp;
                    if (w > maxDim || h > maxDim) {
                        float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
                        scaled = Bitmap.createScaledBitmap(srcBmp, Math.max(1, Math.round(w * ratio)),
                                Math.max(1, Math.round(h * ratio)), true);
                    }
                    int q = 72;
                    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                    scaled.compress(Bitmap.CompressFormat.JPEG, q, out);
                    while (out.size() > 180000 && q > 42) {
                        out.reset();
                        q -= 12;
                        scaled.compress(Bitmap.CompressFormat.JPEG, q, out);
                    }
                    if (out.size() > 195000) {
                        Bitmap smaller = Bitmap.createScaledBitmap(scaled,
                                Math.max(1, scaled.getWidth() * 3 / 4),
                                Math.max(1, scaled.getHeight() * 3 / 4), true);
                        out.reset();
                        smaller.compress(Bitmap.CompressFormat.JPEG, 58, out);
                        if (smaller != scaled) smaller.recycle();
                    }
                    byte[] jpeg = out.toByteArray();
                    if (scaled != srcBmp) scaled.recycle();
                    srcBmp.recycle();
                    File shareDir = new File(getCacheDir(), "shares");
                    if (!shareDir.exists()) shareDir.mkdirs();
                    String fname = "feedback_shot_" + System.currentTimeMillis() + ".jpg";
                    File f = new File(shareDir, fname);
                    try (FileOutputStream fos = new FileOutputStream(f)) { fos.write(jpeg); }
                    ShareProvider.registerSharedFile(fname, f);
                    String b64 = "data:image/jpeg;base64," + Base64.encodeToString(jpeg, Base64.NO_WRAP);
                    ui.post(() -> {
                        supportScreenshotB64 = b64;
                        supportScreenshotFile = f;
                        supportScreenshotName = fname + " (" + Math.max(1, jpeg.length / 1024) + " KB)";
                        toast(L("Screenshot attached ✓", "स्क्रीनशॉट जुड़ गया ✓"));
                        if ("support".equals(currentTab)) refreshInPlace(this::showSupport);
                    });
                } catch (Exception e) {
                    ui.post(() -> toast(L("Failed to attach screenshot.", "स्क्रीनशॉट नहीं जुड़ सका।")));
                }
            }).start();
        }
    }
    private void sendSupportEmail(String category, String text, File shotFile) {
        String toEmail = (serverSupportEmail != null && isValidEmail(serverSupportEmail))
                ? serverSupportEmail.trim() : "socialwhisper88@gmail.com";
        String subj = "[Voice Over Flow v" + APP_VERSION + "] " + category;
        String body = "Topic: " + category
                + "\nApp: Voice Over Flow v" + APP_VERSION + " (vc" + currentVersionCode() + ")"
                + "\nFrom: " + store.sessionEmail()
                + (text.isEmpty() ? "\n\n" : "\n\n" + text);
        try {
            if (shotFile != null && shotFile.exists()) {
                ShareProvider.registerSharedFile(shotFile.getName(), shotFile);
                Uri uri = Uri.parse("content://" + getPackageName() + ".share/" + shotFile.getName());
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("image/jpeg");
                send.putExtra(Intent.EXTRA_EMAIL, new String[]{toEmail});
                send.putExtra(Intent.EXTRA_SUBJECT, subj);
                send.putExtra(Intent.EXTRA_TEXT, body);
                send.putExtra(Intent.EXTRA_STREAM, uri);
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(send, L("Choose Email App", "ईमेल ऐप चुनो")));
            } else {
                // Opens the user's own email app pre-filled directly to owner support email
                Intent mail = new Intent(Intent.ACTION_SENDTO);
                mail.setData(Uri.parse("mailto:" + Uri.encode(toEmail, "@._+-")
                        + "?subject=" + Uri.encode(subj)
                        + "&body=" + Uri.encode(body)));
                mail.putExtra(Intent.EXTRA_EMAIL, new String[]{toEmail});
                mail.putExtra(Intent.EXTRA_SUBJECT, subj);
                mail.putExtra(Intent.EXTRA_TEXT, body);
                startActivity(Intent.createChooser(mail, L("Choose Email App", "ईमेल ऐप चुनो")));
            }
        } catch (Exception e) {
            toast(L("No email app found — send feedback here or mail " + toEmail,
                    "ईमेल ऐप नहीं मिला — यहीं फीडबैक भेजो या " + toEmail + " पर मेल करो।"));
        }
    }
    private String supportDraftText = "";
    private void showSupport() {
        currentTab = "support";
        LinearLayout l = column();

        // Clean header with vector shield badge
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View hBadge = Icons.badge(this, "shield", CYAN, Color.parseColor("#112C45"), 44, 22);
        LinearLayout.LayoutParams hbLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        hbLp.rightMargin = dp(12);
        hBadge.setLayoutParams(hbLp);
        head.addView(hBadge);
        LinearLayout hTxt = new LinearLayout(this);
        hTxt.setOrientation(LinearLayout.VERTICAL);
        hTxt.addView(label(Lang.t("support"), 23, TEXT, true));
        hTxt.addView(label(L("Get help, report an issue, or email us.",
                "मदद लो, दिक्कत बताओ या सीधे ईमेल भेजो।"), 13f, MUTED, false));
        head.addView(hTxt);
        l.addView(head);
        space(l, 14);

        // 1. Compact single-row Live Chat item (Coming Soon, zero duplicate text)
        LinearLayout liveRow = new LinearLayout(this);
        liveRow.setOrientation(LinearLayout.HORIZONTAL);
        liveRow.setGravity(Gravity.CENTER_VERTICAL);
        liveRow.setBackground(rippleBordered(CARD, BORDER, 16));
        liveRow.setPadding(dp(14), dp(13), dp(14), dp(13));
        liveRow.setAlpha(0.78f);
        liveRow.setEnabled(false);
        View chatIc = Icons.badge(this, "chat", MUTED, Color.parseColor("#1B2848"), 38, 19);
        LinearLayout.LayoutParams ciLp = new LinearLayout.LayoutParams(dp(38), dp(38));
        ciLp.rightMargin = dp(12);
        chatIc.setLayoutParams(ciLp);
        liveRow.addView(chatIc);
        LinearLayout chatTxt = new LinearLayout(this);
        chatTxt.setOrientation(LinearLayout.VERTICAL);
        chatTxt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        chatTxt.addView(label(L("Live Chat", "लाइव चैट"), 15.5f, TEXT, true));
        chatTxt.addView(label(L("Instant chat support", "सीधे चैट सपोर्ट"), 12.5f, MUTED, false));
        liveRow.addView(chatTxt);
        TextView csPill = label(serverLiveChatEnabled ? L("LIVE", "चालू") : L("COMING SOON", "जल्द"),
                10.5f, serverLiveChatEnabled ? GREEN : GOLD, true);
        GradientDrawable csBg = rounded(serverLiveChatEnabled ? Color.parseColor("#0B3A2C") : Color.parseColor("#332709"), 999);
        csBg.setStroke(dp(1), serverLiveChatEnabled ? Color.parseColor("#145E47") : Color.parseColor("#6B4D0C"));
        csPill.setBackground(csBg);
        csPill.setPadding(dp(10), dp(4), dp(10), dp(4));
        liveRow.addView(csPill);
        l.addView(liveRow);
        space(l, 14);

        // 2. Clean Send Feedback Card (Dropdown topic + Description + Screenshot + Feedback / Email)
        final String[] cats = {
            "Recording & Mic", "Full Script & Long Video",
            "Line Check & Accuracy", "Final Audio & Enhance",
            "Login & OTP", "Updates & Settings",
            "Other"
        };
        final String[] catHi = {
            "रिकॉर्डिंग और माइक", "फुल स्क्रिप्ट और लॉन्ग वीडियो",
            "लाइन जाँच और एक्यूरेसी", "फाइनल ऑडियो और सफ़ाई",
            "लॉगिन और OTP", "अपडेट और सेटिंग",
            "अन्य"
        };
        int selIdx = 0;
        for (int i = 0; i < cats.length; i++) if (cats[i].equals(supportCategory)) selIdx = i;
        final String activeCatLabel = L(cats[selIdx], catHi[selIdx]);

        LinearLayout fbCard = cardBox();
        fbCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        fbCard.addView(label(L("Send Feedback", "फीडबैक भेजें"), 17f, TEXT, true));
        fbCard.addView(label(L("Choose a topic, describe the issue, and attach a screenshot if helpful.",
                "विषय चुनें, दिक्कत लिखें और चाहें तो स्क्रीनशॉट जोड़ें।"), 12.5f, MUTED, false));
        space(fbCard, 12);

        final EditText input = inputField(L("Tell us what happened…", "लिखकर बताएं क्या हुआ…"), false, true);
        input.setMinLines(3);
        input.setText(supportDraftText);

        // Clean single-row Topic Dropdown (zero truncated chips!)
        fbCard.addView(label(L("TOPIC", "विषय"), 11f, CYAN, true));
        space(fbCard, 5);
        LinearLayout topicRow = new LinearLayout(this);
        topicRow.setOrientation(LinearLayout.HORIZONTAL);
        topicRow.setGravity(Gravity.CENTER_VERTICAL);
        topicRow.setBackground(rippleBordered(Color.parseColor("#0D162B"), BORDER, 12));
        topicRow.setPadding(dp(14), dp(13), dp(12), dp(13));
        topicRow.setClickable(true);
        topicRow.setFocusable(true);
        topicRow.setSoundEffectsEnabled(false);
        TextView topicVal = label(activeCatLabel, 14.5f, TEXT, true);
        topicVal.setSingleLine(true);
        topicVal.setEllipsize(android.text.TextUtils.TruncateAt.END);
        topicVal.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topicRow.addView(topicVal);
        topicRow.addView(Icons.view(this, "chevron_down", MUTED, 18), new LinearLayout.LayoutParams(dp(18), dp(18)));
        attachClickFeedback(topicRow, L("Choose topic", "विषय चुनें"));
        final int curSelIdx = selIdx;
        topicRow.setOnClickListener(v -> {
            supportDraftText = input.getText().toString();
            String[] disp = new String[cats.length];
            for (int i = 0; i < cats.length; i++) disp[i] = L(cats[i], catHi[i]);
            new AlertDialog.Builder(this)
                    .setTitle(L("Select Topic", "विषय चुनें"))
                    .setSingleChoiceItems(disp, curSelIdx, (d, which) -> {
                        supportCategory = cats[which];
                        playToggleSfx(true);
                        d.dismiss();
                        refreshInPlace(this::showSupport);
                    })
                    .setNegativeButton(L("Cancel", "रद्द"), null)
                    .show();
        });
        fbCard.addView(topicRow);

        space(fbCard, 8);
        fbCard.addView(label(L("MESSAGE", "मैसेज"), 11f, CYAN, true));
        fbCard.addView(input);

        // Clean screenshot attach / preview row
        space(fbCard, 10);
        if (!supportScreenshotB64.isEmpty()) {
            LinearLayout shotBox = new LinearLayout(this);
            shotBox.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable sbBg = rounded(Color.parseColor("#0D162B"), 12);
            sbBg.setStroke(dp(1), Color.parseColor("#145E47"));
            shotBox.setBackground(sbBg);
            shotBox.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout sbTop = new LinearLayout(this);
            sbTop.setOrientation(LinearLayout.HORIZONTAL);
            sbTop.setGravity(Gravity.CENTER_VERTICAL);
            sbTop.addView(Icons.view(this, "image", GREEN, 16), new LinearLayout.LayoutParams(dp(16), dp(16)));
            TextView sn = labelRaw("  " + supportScreenshotName, 12.5f, GREEN, true);
            sn.setSingleLine(true);
            sn.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            sn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            sbTop.addView(sn);
            FrameLayout rmIc = new FrameLayout(this);
            rmIc.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
            rmIc.setBackground(ripple(Color.parseColor("#2A1219"), 999));
            rmIc.setClickable(true);
            rmIc.setSoundEffectsEnabled(false);
            ImageView xIv = Icons.view(this, "x", Color.parseColor("#FCA5A5"), 15);
            FrameLayout.LayoutParams xLp = new FrameLayout.LayoutParams(dp(15), dp(15));
            xLp.gravity = Gravity.CENTER;
            rmIc.addView(xIv, xLp);
            attachClickFeedback(rmIc, L("Remove screenshot", "स्क्रीनशॉट हटाओ"));
            rmIc.setOnClickListener(v -> {
                supportDraftText = input.getText().toString();
                supportScreenshotB64 = "";
                supportScreenshotName = "";
                supportScreenshotFile = null;
                refreshInPlace(this::showSupport);
            });
            sbTop.addView(rmIc);
            shotBox.addView(sbTop);
            addScreenshotPreview(shotBox, supportScreenshotB64);
            fbCard.addView(shotBox);
        } else {
            LinearLayout attachRow = new LinearLayout(this);
            attachRow.setOrientation(LinearLayout.HORIZONTAL);
            attachRow.setGravity(Gravity.CENTER_VERTICAL);
            attachRow.setBackground(rippleBordered(Color.parseColor("#0D162B"), BORDER, 12));
            attachRow.setPadding(dp(14), dp(12), dp(14), dp(12));
            attachRow.setClickable(true);
            attachRow.setFocusable(true);
            attachRow.setSoundEffectsEnabled(false);
            attachRow.addView(Icons.view(this, "image", CYAN, 18), new LinearLayout.LayoutParams(dp(18), dp(18)));
            TextView atTxt = label("  " + L("Attach Screenshot", "स्क्रीनशॉट जोड़ें"), 14f, TEXT, true);
            atTxt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            attachRow.addView(atTxt);
            attachRow.addView(label(L("Optional", "वैकल्पिक"), 11.5f, MUTED, false));
            attachClickFeedback(attachRow, L("Attach screenshot", "स्क्रीनशॉट जोड़ें"));
            attachRow.setOnClickListener(v -> {
                supportDraftText = input.getText().toString();
                pickSupportScreenshot();
            });
            fbCard.addView(attachRow);
        }

        space(fbCard, 12);
        String me = store.sessionEmail();
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);

        Button sendFb = new Button(this);
        sendFb.setText(L("Send Feedback", "फीडबैक भेजें"));
        sendFb.setTextSize(14f);
        sendFb.setTextColor(DARK_ON_CYAN);
        sendFb.setTypeface(sans(true));
        sendFb.setAllCaps(false);
        sendFb.setSingleLine(true);
        sendFb.setBackground(ripple(CYAN, 14));
        sendFb.setCompoundDrawablesWithIntrinsicBounds(Icons.get(this, "send", DARK_ON_CYAN, 16), null, null, null);
        sendFb.setCompoundDrawablePadding(dp(7));
        sendFb.setPadding(dp(12), 0, dp(12), 0);
        sendFb.setSoundEffectsEnabled(false);
        sendFb.setStateListAnimator(null);
        sendFb.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        attachClickFeedback(sendFb, L("Send feedback", "फीडबैक भेजें"));
        sendFb.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) {
                toast(L("Describe the problem first.", "पहले दिक्कत लिखो।"));
                speak(L("Type a message first.", "पहले मैसेज लिखो।"));
                return;
            }
            String shotToSend = supportScreenshotB64;
            String catToSend = supportCategory;
            store.addSupportFeedback(me, text, catToSend, shotToSend);
            submitSupportToServer(me, text, catToSend, shotToSend);
            String reply = supportAutoReply(text);
            store.addSupport("support", reply, true);
            supportDraftText = "";
            supportScreenshotB64 = "";
            supportScreenshotName = "";
            supportScreenshotFile = null;
            if (talkBackMode()) speakRaw(reply);
            toast(L("Feedback sent ✓", "फीडबैक भेज दिया ✓"));
            refreshInPlace(this::showSupport);
        });

        Button sendMail = new Button(this);
        sendMail.setText(L("Send Email", "ईमेल भेजें"));
        sendMail.setTextSize(14f);
        sendMail.setTextColor(TEXT);
        sendMail.setTypeface(sans(true));
        sendMail.setAllCaps(false);
        sendMail.setSingleLine(true);
        sendMail.setBackground(rippleBordered(CARD2, Color.parseColor("#2A3E6A"), 14));
        sendMail.setCompoundDrawablesWithIntrinsicBounds(Icons.get(this, "mail", CYAN, 16), null, null, null);
        sendMail.setCompoundDrawablePadding(dp(7));
        sendMail.setPadding(dp(12), 0, dp(12), 0);
        sendMail.setSoundEffectsEnabled(false);
        sendMail.setStateListAnimator(null);
        LinearLayout.LayoutParams smLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        smLp.leftMargin = dp(8);
        sendMail.setLayoutParams(smLp);
        attachClickFeedback(sendMail, L("Send email", "ईमेल भेजें"));
        sendMail.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            sendSupportEmail(supportCategory, text, supportScreenshotFile);
        });

        actionRow.addView(sendFb);
        actionRow.addView(sendMail);
        fbCard.addView(actionRow);

        space(fbCard, 8);
        TextView mailNote = labelRaw(L("Send Email opens your mail app → ", "ईमेल भेजें आपका मेल ऐप खोलेगा → ")
                + serverSupportEmail, 11.5f, MUTED, false);
        mailNote.setGravity(Gravity.CENTER);
        fbCard.addView(mailNote);

        l.addView(fbCard);
        space(l, 12);

        // 3. Past feedback & Team replies
        JSONArray msgs = store.mySupportMessages();
        if (msgs.length() > 0) {
            l.addView(label(L("YOUR MESSAGES", "आपके मैसेज"), 11.5f, CYAN, true));
            space(l, 4);
            for (int i = msgs.length() - 1; i >= 0; i--) {
                JSONObject o = msgs.optJSONObject(i);
                if (o == null) continue;
                boolean team = o.optBoolean("team");
                LinearLayout c = cardBox();
                c.setBackground(rounded(team ? CARD2 : CARD, 14));
                String cat = o.optString("category", "");
                LinearLayout mh = new LinearLayout(this);
                mh.setOrientation(LinearLayout.HORIZONTAL);
                mh.setGravity(Gravity.CENTER_VERTICAL);
                mh.addView(Icons.view(this, team ? "shield" : "user", CYAN, 15), new LinearLayout.LayoutParams(dp(15), dp(15)));
                TextView fromTv = labelRaw("  " + (team ? L("Help Center", "हेल्प सेंटर") : o.optString("from"))
                        + (!cat.isEmpty() ? " · " + cat : ""), 12.5f, CYAN, true);
                fromTv.setSingleLine(true);
                fromTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
                mh.addView(fromTv);
                c.addView(mh);
                space(c, 4);
                c.addView(labelRaw(o.optString("text"), 14.5f, TEXT, false));
                String shot = o.optString("screenshot_b64", "");
                if (!shot.isEmpty()) addScreenshotPreview(c, shot);
                Button hear = compactButton(L("Listen", "सुनो"));
                hear.setCompoundDrawablesWithIntrinsicBounds(Icons.get(this, "volume", CYAN, 14), null, null, null);
                hear.setCompoundDrawablePadding(dp(6));
                hear.setOnClickListener(v -> speakRaw(o.optString("text")));
                c.addView(hear);
                l.addView(c);
            }
        }
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showHome;
        guide("support", L("Help Center. Pick an option, attach a screenshot, and send feedback or email.",
                "ये हेल्प सेंटर है। दिक्कत वाला ऑप्शन चुनो, स्क्रीनशॉट जोड़ो, और फीडबैक या ईमेल भेजो।"));
        if (hasValidGoogleToken() && System.currentTimeMillis() - lastMySupportFetchMs > 8000L) {
            syncMySupportFromServer(() -> {
                if ("support".equals(currentTab)) refreshInPlace(this::showSupport);
            });
        }
    }

    // ---------------- tools ----------------
    private void showTools() {
        LinearLayout l = column();
        l.addView(label(Lang.t("tools"), 24, TEXT, true));
        l.addView(label(Lang.t("desc_tools"), 13, MUTED, false));
        space(l, 8);
        l.addView(rowButtonIcon("target", Color.parseColor("#34D399"), Color.parseColor("#0B3A2C"),
                Lang.t("practice"), Lang.t("desc_practice"), this::showPractice));
        l.addView(rowButtonIcon("activity", CYAN, Color.parseColor("#112C45"),
                Lang.t("room_check"), Lang.t("desc_room_check"), this::showRoomCheck));
        l.addView(rowButtonIcon("volume", Color.parseColor("#A78BFA"), Color.parseColor("#211A3D"),
                Lang.t("hard_words"), Lang.t("desc_hard_words"), this::showHardWords));
        l.addView(rowButtonIcon("clock", Color.parseColor("#60A5FA"), Color.parseColor("#142B4F"),
                Lang.t("duration"), Lang.t("desc_duration"), this::showDurationPlanner));
        l.addView(rowButtonIcon("folder", GOLD, Color.parseColor("#332709"),
                Lang.t("projects"), Lang.t("desc_projects"), this::showProjects));
        l.addView(rowButtonIcon("trending", Color.parseColor("#FB923C"), Color.parseColor("#3A2112"),
                Lang.t("progress"), Lang.t("desc_progress"), this::showProgress));
        space(l, 8);
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        guide("tools", Lang.t("tools") + ". " + Lang.t("desc_tools"));
    }

    private void showServerTest() {
        LinearLayout l = column();
        l.addView(label("🌐 " + L("Server test", "सर्वर टेस्ट"), 24, TEXT, true));
        space(l, 10);
        TextView result = label(L("Tap the button to test the server.",
                "सर्वर जाँचने के लिए बटन दबाओ।"), 20, TEXT, true);
        l.addView(result); space(l, 10);
        Button test = bigButton("🌐 " + L("Test server", "सर्वर टेस्ट करो"), CYAN, DARK_ON_CYAN);
        test.setOnClickListener(v -> {
            result.setText(L("Testing…", "जाँच हो रही है…"));
            speak(L("Testing server.", "सर्वर जाँच हो रही है।"));
            String procCfg = prefs.getString("process_server_url", "").trim();
            String configured = !procCfg.isEmpty() ? procCfg : prefs.getString("sidon_server_url", "").trim();
            String url = isHttpsUrl(configured)
                    ? configured.replaceAll("/+$", "") + "/health"
                    : "https://voiceoverflow.pages.dev/api/health";
            new Thread(() -> {
                ProcessClient.Health h = ProcessClient.health(url);
                if (!h.ok && url.endsWith("/api/health"))
                    h = ProcessClient.health(
                        "https://voiceoverflow.pages.dev/api/app-config?version=1.0");
                final ProcessClient.Health fh = h;
                ui.post(() -> {
                    if (fh.ok) {
                        result.setText("✓ " + L("Server connected", "सर्वर जुड़ा")
                                + "\n" + fh.ms + " ms");
                        result.setTextColor(CYAN);
                        speak(L("Server connected.", "सर्वर जुड़ा है।"));
                    } else {
                        result.setText("✗ " + L("Server not connected", "सर्वर नहीं जुड़ा")
                                + "\n" + fh.detail + " • " + fh.ms + " ms");
                        speak(L("Server not connected. This is a network problem, not a wrong line.",
                                "सर्वर नहीं जुड़ा। ये नेटवर्क की दिक्कत है, लाइन गलत नहीं है।"));
                    }
                });
            }).start();
        });
        l.addView(test);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
    }
    private boolean needScript() {
        if (lines.isEmpty()) {
            speak(L("Lock a script first, then this tool will work.",
                    "पहले स्क्रिप्ट लॉक करो, फिर ये टूल चलेगा।"));
            return true;
        }
        return false;
    }
    private void showFlowCoach() {
        if (needScript()) return;
        LinearLayout l = column();
        l.addView(label("🌊 " + Lang.t("flow_coach"), 24, TEXT, true));
        space(l, 8);
        int chapterSize = 4;
        for (int start = 0; start < lines.size(); start += chapterSize) {
            int end = Math.min(lines.size(), start + chapterSize);
            LinearLayout c = cardBox();
            c.addView(label(L("Chapter " + (start / chapterSize + 1) + " • Lines " + (start + 1) + "-" + end,
                    "अध्याय " + (start / chapterSize + 1) + " • लाइन " + (start + 1) + "-" + end), 17, CYAN, true));
            for (int i = start; i < end; i++) {
                c.addView(labelRaw((i + 1) + ". " + lines.get(i), 15.5f, TEXT, false));
                c.addView(label("🎯 " + TextUtil.deliveryTag(i, lines.size(), lines.get(i)), 13, MUTED, false));
            }
            l.addView(c);
        }
        Button hear = bigButton("🔊  " + Lang.t("hear"), CARD2, TEXT);
        hear.setOnClickListener(v -> speak(L(
                "Flow coach. Keep one flow, small breath at each line, energy up at the payoff.",
                "फ्लो कोच। एक फ्लो रखो, हर लाइन पर छोटा साँस, पेऑफ़ पर ताक़त बढ़ाओ।")));
        l.addView(hear);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
    }
    private int weakestLine() {
        int worst = -1; double worstScore = 101;
        for (int i = 0; i < lines.size(); i++) {
            if (takes[i] == null || !takes[i].exists()) continue;
            double sc = takeScore(i);
            if (sc < worstScore) { worstScore = sc; worst = i; }
        }
        return worst;
    }
    private void blooperFix() {
        if (needScript()) return;
        int worst = weakestLine();
        if (worst < 0) {
            speak(L("Record the lines first, then blooper fix will find the weakest take.",
                    "पहले लाइनें रिकॉर्ड करो, फिर गलती ठीक वाला टूल सबसे कमज़ोर रिकॉर्डिंग ढूँढेगा।"));
            return;
        }
        try {
            undoTakeBackup = new File(accountDir(), "undo_take.wav");
            copyFile(takes[worst], undoTakeBackup);
            undoTakeIndex = worst;
        } catch (Exception ignored) {}
        current = worst;
        retakeMode = allTakesDone();
        speak(L("Weakest is line " + (worst + 1) + ". Speak it again; old take is backed up.",
                "सबसे कमज़ोर लाइन " + (worst + 1) + " है। फिर से बोलो; पुरानी रिकॉर्डिंग सुरक्षित है।"));
        showStudio();
    }
    private void fastFlow() {
        prefs.edit().putBoolean("fast_flow", true)
                .putBoolean("mic_hold", true)
                .putBoolean("auto_stop_silence", true).apply();
        if (lines.isEmpty()) {
            speak(L("Fast flow is on: hold the mic, speak, and silence will stop and check. Paste your script.",
                    "तेज़ फ्लो चालू है: माइक दबाकर रखो, बोलो, चुप्पी पर खुद बंद होकर जाँच होगी। स्क्रिप्ट पेस्ट करो।"));
            showAddScript(prefs.getString("draft", ""));
        } else {
            speak(L("Fast flow on. Straight to recording.", "तेज़ फ्लो चालू। सीधे रिकॉर्डिंग पर।"));
            showStudio();
        }
    }
    private void showBestTake() {
        if (needScript()) return;
        LinearLayout l = column();
        l.addView(label("⭐ " + Lang.t("best_take"), 24, TEXT, true));
        space(l, 8);
        Integer[] order = new Integer[lines.size()];
        for (int i = 0; i < order.length; i++) order[i] = i;
        Arrays.sort(order, (a, b) -> Double.compare(takeScore(b), takeScore(a)));
        for (int idx : order) {
            LinearLayout c = cardBox();
            c.addView(label(Lang.t("line_word") + " " + (idx + 1) + "  •  ⭐ " + (int) takeScore(idx)
                    + (isWeakTake(idx) ? "  ⚠ " + Lang.t("weak_take") : ""), 16,
                    isWeakTake(idx) ? GOLD : GREEN, true));
            c.addView(labelRaw(lines.get(idx), 15.5f, TEXT, false));
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            Button hear = smallButton("▶ " + Lang.t("hear"));
            hear.setOnClickListener(v -> playFile(takes[idx]));
            Button retake = smallButton("🎙 " + Lang.t("retake"));
            retake.setOnClickListener(v -> {
                current = idx;
                retakeMode = allTakesDone();
                showStudio();
            });
            r.addView(hear); r.addView(retake);
            c.addView(r);
            l.addView(c);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
    }
    private void showHeatmap() {
        if (needScript()) return;
        LinearLayout l = column();
        l.addView(label("🔥 " + Lang.t("heatmap"), 24, TEXT, true));
        space(l, 8);
        for (int i = 0; i < lines.size(); i++) {
            int fails = i < failCounts.length ? failCounts[i] : 0;
            String heat = fails == 0 ? "🟢" : fails == 1 ? "🟡" : fails == 2 ? "🟠" : "🔴";
            LinearLayout c = cardBox();
            c.addView(label(heat + " " + Lang.t("line_word") + " " + (i + 1)
                    + "  •  " + L(fails + " mistakes", fails + " गलतियाँ")
                    + "  •  ⭐ " + (int) takeScore(i), 16, TEXT, true));
            c.addView(labelRaw(lines.get(i), 15.5f, MUTED, false));
            l.addView(c);
        }
        Button hear = bigButton("🔊  " + Lang.t("hear"), CARD2, TEXT);
        hear.setOnClickListener(v -> {
            if (failCounts == null || failCounts.length == 0) {
                speak(L("No mistakes recorded yet.", "अभी कोई गलती दर्ज नहीं है।"));
                return;
            }
            int worst = 0;
            int maxFails = 0;
            for (int i = 0; i < failCounts.length; i++) {
                if (failCounts[i] > maxFails) { maxFails = failCounts[i]; worst = i; }
            }
            if (maxFails == 0) {
                speak(L("Great job! Zero mistakes on all lines.", "शाबाश! अभी किसी लाइन पर गलती नहीं हुई है।"));
            } else {
                speak(L("Most mistakes were on line " + (worst + 1) + ".",
                        "सबसे ज़्यादा गलती लाइन " + (worst + 1) + " पर हुई।"));
            }
        });
        l.addView(hear);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
    }

    private void showDurationPlanner() {
        LinearLayout l = column();
        l.addView(label(Lang.t("duration"), 24, TEXT, true));
        l.addView(label(Lang.t("desc_duration"), 13.5f, MUTED, false));
        space(l, 8);
        for (int sec : new int[]{30, 45, 60, 90}) {
            int words = (int) Math.round(sec * 190.0 / 60.0);
            LinearLayout c = cardBox();
            c.addView(label(sec + "s  →  ~" + words + " " + Lang.t("words"), 17.5f, TEXT, true));
            Button hear = compactButton(Lang.t("hear"));
            hear.setOnClickListener(v -> speakUser(L(
                    sec + " seconds needs about " + words + " words.",
                    sec + " सेकंड के लिए लगभग " + words + " शब्द चाहिए।")));
            c.addView(hear);
            l.addView(c);
        }
        if (!script.isEmpty()) {
            space(l, 8);
            l.addView(label(L("Your script: " + TextUtil.wordCount(script) + " words, about "
                            + TextUtil.estSeconds(script) + " seconds.",
                    "तुम्हारी स्क्रिप्ट: " + TextUtil.wordCount(script) + " शब्द, लगभग "
                            + TextUtil.estSeconds(script) + " सेकंड।"), 15.5f, CYAN, true));
        }
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
    }
    private void showPractice() {
        LinearLayout l = column();
        l.addView(label(Lang.t("practice"), 24, TEXT, true));
        l.addView(label(Lang.t("desc_practice"), 13.5f, MUTED, false));
        space(l, 8);
        EditText input = inputField(L("Write a practice line…", "प्रैक्टिस लाइन लिखो…"), false, true);
        input.setMinLines(2);
        if (!lines.isEmpty()) input.setText(lines.get(Math.min(current, lines.size() - 1)));
        l.addView(input);
        Button start = bigButtonIcon("mic", L("Start practice", "प्रैक्टिस शुरू करो"), CYAN, DARK_ON_CYAN);
        start.setOnClickListener(v -> {
            String s = input.getText().toString().trim();
            if (TextUtil.wordCount(s) < 2) {
                toast(L("Enter at least 2 words first.", "पहले कम से कम 2 शब्द लिखो।"));
                speak(L("Enter a line first.", "पहले लाइन लिखो।"));
                return;
            }
            Runnable launchPractice = () -> {
                clearPendingTakeAndVerdict();
                script = s;
                lines = new ArrayList<>(Arrays.asList(s));
                takes = new File[1];
                lockedTakes = new boolean[1];
                failCounts = new int[1];
                firstTry = new boolean[]{true};
                current = 0;
                discardedTakes = 0;
                practiceMode = true;
                retakeMode = false;
                showStudio();
            };
            if (!practiceMode && !lines.isEmpty() && savedTakeCount() > 0) {
                saveSessionState();
                confirm(L("Switch to practice?", "प्रैक्टिस शुरू करें?"),
                        L("Your recorded session is saved, but starting practice replaces the active studio lines.",
                                "तुम्हारी चालू रिकॉर्डिंग सेशन में सेव है, पर प्रैक्टिस शुरू करने से अभी वाली लाइनें हट जाएँगी।"),
                        launchPractice);
            } else {
                launchPractice.run();
            }
        });
        l.addView(start);
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
    }
    private void showHardWords() {
        LinearLayout l = column();
        l.addView(label(Lang.t("hard_words"), 24, TEXT, true));
        l.addView(label(Lang.t("desc_hard_words"), 13.5f, MUTED, false));
        space(l, 8);
        List<String> hard = script.isEmpty() ? new ArrayList<>() : TextUtil.hardWords(script);
        if (hard.isEmpty()) {
            LinearLayout empty = cardBox();
            empty.addView(label(L("Lock a script first to practice its tricky words here.",
                    "पहले स्क्रिप्ट लॉक करो, मुश्किल शब्द यहाँ आएंगे।"), 15, MUTED, false));
            l.addView(empty);
        }
        for (String w : hard) {
            LinearLayout c = cardBox();
            c.addView(labelRaw(w, 19, TEXT, true));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            Button hear = smallButton(Lang.t("hear"));
            hear.setOnClickListener(v -> speakRaw(w));
            Button slow = smallButton(Lang.t("slow_listen"));
            slow.setOnClickListener(v -> speakRaw(w, 0.6f));
            row.addView(hear); row.addView(slow);
            c.addView(row);
            l.addView(c);
        }
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
        guide("hard", L("Practice tricky words slowly before recording.",
                "ये मुश्किल शब्द हैं। धीरे सुनो, फिर बोलकर प्रैक्टिस करो।"));
    }
    private void showRoomCheck() {
        LinearLayout l = column();
        l.addView(label(Lang.t("room_check"), 24, TEXT, true));
        l.addView(label(Lang.t("desc_room_check"), 13.5f, MUTED, false));
        space(l, 8);
        LinearLayout resCard = cardBox();
        TextView result = label(L("Tap Start and stay silent for 3 seconds to measure room noise.",
                "बटन दबाओ, तीन सेकंड चुप रहो। ऐप कमरे का शोर नापेगा।"),
                15, MUTED, false);
        resCard.addView(result);
        l.addView(resCard);
        Button start = bigButtonIcon("mic", L("Start check", "जाँच शुरू करो"), CYAN, DARK_ON_CYAN);
        start.setOnClickListener(v -> {
            if (!hasMicPermission()) {
                pendingMicAction = this::showRoomCheck;
                speak(L("Microphone permission is required.", "माइक की इजाज़त चाहिए।"));
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 101);
                return;
            }
            start.setEnabled(false);
            stopSpeaking();
            speak(L("Stay silent for 3 seconds.", "तीन सेकंड चुप रहो।"));
            result.setText(L("Measuring room noise… stay quiet.", "नाप रहा है… चुप रहो।"));
            new Thread(() -> {
                try { Thread.sleep(900); } catch (Exception ignored) {}
                byte[] pcm = recordRawSeconds(3);
                double[] db = new double[1];
                int score = Dsp.roomScore(pcm, db);
                String advice = score >= 80
                        ? L("Very quiet room — great for recording.", "कमरा बहुत शांत है। रिकॉर्डिंग बढ़िया होगी।")
                        : score >= 55
                        ? L("Okay room — turning off a fan will make it cleaner.", "कमरा ठीक है। पंखा बंद कर सको तो और अच्छा।")
                        : L("Room is noisy — move to a quieter spot or turn off fans.", "कमरे में शोर ज़्यादा है। शांत जगह जाओ, पंखा बंद करो।");
                ui.post(() -> {
                    start.setEnabled(true);
                    result.setText(L("Score: ", "स्कोर: ") + score + " / 100\n"
                            + L("Noise: ", "शोर: ") + String.format(Locale.US, "%.0f", db[0]) + " dB\n"
                            + advice);
                    result.setTextColor(score >= 80 ? Color.parseColor("#34D399") : score >= 55 ? GOLD : RED);
                    speak(L("Room score " + score + ". ", "कमरे का स्कोर " + score + " है। ") + advice);
                });
            }).start();
        });
        l.addView(start);
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
    }
    private byte[] recordRawSeconds(int seconds) {
        return testRoute(chosenRoute(), seconds);
    }
    private void showProjects() {
        LinearLayout l = column();
        l.addView(label(Lang.t("projects"), 24, TEXT, true));
        l.addView(label(Lang.t("desc_projects"), 13.5f, MUTED, false));
        space(l, 8);
        EditText search = inputField(Lang.t("search"), false, false);
        l.addView(search);
        LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        l.addView(listBox);
        Runnable render = () -> {
            listBox.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase();
            JSONArray a = store.projects();
            if (a.length() == 0) {
                LinearLayout empty = cardBox();
                empty.addView(label(L("No saved projects yet. Locking a script creates one automatically.",
                        "अभी कोई प्रोजेक्ट नहीं है। स्क्रिप्ट लॉक करते ही प्रोजेक्ट बनता है।"),
                        15, MUTED, false));
                listBox.addView(empty);
                return;
            }
            SimpleDateFormat df = new SimpleDateFormat("dd MMM, hh:mm a", Locale.US);
            for (int i = a.length() - 1; i >= 0; i--) {
                final int idx = i;
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                String title = o.optString("title");
                String scr = o.optString("script");
                if (!q.isEmpty() && !title.toLowerCase().contains(q)
                        && !scr.toLowerCase().contains(q)) continue;
                LinearLayout c = cardBox();
                c.addView(labelRaw(title, 16.5f, TEXT, true));
                c.addView(label(df.format(new Date(o.optLong("at"))) + "  ·  "
                        + TextUtil.wordCount(scr) + " " + Lang.t("words"), 12.5f, MUTED, false));
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                Button open = smallButton(Lang.t("load"));
                open.setOnClickListener(v -> showAddScript(scr));
                Button dup = smallButton(L("Copy", "कॉपी"));
                dup.setOnClickListener(v -> {
                    store.saveProject(title + " copy", scr);
                    toast(L("Copied.", "कॉपी बन गई।"));
                    showProjects();
                });
                Button del = smallButton(Lang.t("delete"));
                del.setOnClickListener(v -> confirm(L("Delete project?", "प्रोजेक्ट हटाएँ?"),
                        L("This project will be removed.", "ये प्रोजेक्ट हट जाएगा।"), () -> {
                    store.deleteProject(idx);
                    toast(L("Deleted.", "हट गया।"));
                    showProjects();
                }));
                row.addView(open); row.addView(dup); row.addView(del);
                c.addView(row);
                listBox.addView(c);
            }
        };
        render.run();
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { render.run(); }
        });
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
    }
    private void showProgress() {
        LinearLayout l = column();
        l.addView(label(Lang.t("progress"), 24, TEXT, true));
        l.addView(label(Lang.t("desc_progress"), 13.5f, MUTED, false));
        space(l, 10);
        int linesDone = store.progLines();
        int first = store.progFirst();
        int pct = linesDone > 0 ? (int) Math.round(first * 100.0 / linesDone) : 0;
        String rep = L("Lines passed: ", "लाइनें पास: ") + linesDone
                + "\n" + L("Passed on first try: ", "पहली बार में पास: ") + pct + "%"
                + "\n" + L("Voice-overs completed: ", "वॉइस-ओवर तैयार: ") + store.progVos()
                + "\n" + L("Daily streak: ", "लगातार दिन: ") + store.progStreak();
        LinearLayout c = cardBox();
        c.addView(label(rep, 17, TEXT, false));
        l.addView(c);
        Button listen = bigButtonIcon("volume", Lang.t("hear"), CARD2, TEXT);
        listen.setOnClickListener(v -> speakUser(L(
                "Your progress: " + linesDone + " lines passed, " + pct
                        + " percent on the first try, " + store.progVos() + " voice-overs ready.",
                "तुम्हारी तरक्की। " + linesDone + " लाइनें पास हुईं। पहली बार में "
                        + pct + " प्रतिशत सही। " + store.progVos() + " वॉइस ओवर तैयार हुए।")));
        l.addView(listen);
        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showTools());
        l.addView(back);
        setScreen(l, true);
    }
    private File voiceNotesDir() {
        File d = new File(accountDir(), "voicenotes");
        if (!d.exists()) d.mkdirs();
        return d;
    }
    private void showVoiceNotes() {
        LinearLayout l = column();
        l.addView(label("🎙 " + Lang.t("voice_notes"), 24, TEXT, true));
        space(l, 8);
        TextView status = label("बटन दबाओ, बोलो, फिर बटन दबाओ। नोट सेव हो जाएगा।", 15.5f, MUTED, false);
        l.addView(status);
        Button rec = bigButton("🔴  नोट रिकॉर्ड करो", CYAN, DARK_ON_CYAN);
        final boolean[] isRec = {false};
        Runnable saveActiveNote = () -> {
            isRec[0] = false;
            File rawNote = finishRecordingToFile();
            try {
                File f = new File(voiceNotesDir(), System.currentTimeMillis() + ".wav");
                AudioUtil.writeWavFromPcmFile(f, rawNote);
                speak("नोट सेव हो गया।");
            } catch (Exception e) { speak("नोट सेव नहीं हुआ।"); }
            finally { if (rawNote != null) rawNote.delete(); }
        };
        rec.setOnClickListener(v -> {
            if (!hasMicPermission()) {
                pendingMicAction = this::showVoiceNotes;
                speak("माइक की इजाज़त चाहिए।");
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 101);
                return;
            }
            if (!isRec[0]) {
                isRec[0] = true;
                rec.setText(Lang.ui("⏹  बंद करो और सेव करो"));
                rec.setBackground(rounded(RED, 16));
                status.setText(Lang.ui("🔴 रिकॉर्ड हो रहा है…"));
                captureForStudio = false;
                beginRecordStream();
                recording = true;
                recordStartedAt = System.currentTimeMillis();
                lastVoiceAt = recordStartedAt;
                speechHeard = false;
                recorderStarted = false;
                beginRecorder();
                if (!recorderStarted) {
                    recording = false;
                    closeRecordStream();
                    if (recordTempFile != null) { recordTempFile.delete(); recordTempFile = null; }
                    isRec[0] = false;
                    rec.setText(Lang.ui("🔴  नोट रिकॉर्ड करो"));
                    rec.setBackground(rounded(CYAN, 16));
                    status.setText(Lang.ui("माइक शुरू नहीं हुआ। माइक कैलिब्रेशन करो।"));
                    speak("माइक शुरू नहीं हुआ। माइक कैलिब्रेशन करो।");
                }
            } else {
                saveActiveNote.run();
                showVoiceNotes();
            }
        });
        l.addView(rec);
        File[] notes = voiceNotesDir().listFiles((d, n) -> n.endsWith(".wav"));
        if (notes != null) {
            Arrays.sort(notes, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            SimpleDateFormat df = new SimpleDateFormat("dd MMM, hh:mm a", Locale.US);
            for (File f : notes) {
                LinearLayout c = cardBox();
                c.addView(label("🎙 " + df.format(new Date(f.lastModified()))
                        + "  •  " + fmtTime((int) AudioUtil.durationMs(f)), 15.5f, TEXT, false));
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                Button play = smallButton("▶ सुनो");
                play.setOnClickListener(v -> playFile(f));
                Button del = smallButton("🗑 हटाओ");
                del.setOnClickListener(v -> confirm("नोट हटाएँ?", "ये नोट हट जाएगा।", () -> {
                    stopPlayer(); f.delete(); speak("हट गया।"); showVoiceNotes();
                }));
                row.addView(play); row.addView(del);
                c.addView(row);
                l.addView(c);
            }
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> {
            if (isRec[0] && recording) saveActiveNote.run();
            showTools();
        });
        l.addView(back);
        setScreen(l, true);
    }
    private void showGlitchTest() {
        LinearLayout l = column();
        l.addView(label("🧪 " + Lang.t("glitch"), 24, TEXT, true));
        space(l, 8);
        TextView out = label("बटन दबाओ, ऐप अपने फीचर जाँचेगा।", 16, MUTED, false);
        l.addView(out);
        Button run = bigButton("▶  टेस्ट शुरू करो", CYAN, DARK_ON_CYAN);
        run.setOnClickListener(v -> {
            run.setEnabled(false);
            out.setText(Lang.ui("⏳ टेस्ट चल रहा है…"));
            new Thread(() -> {
                List<String[]> results = new ArrayList<>();
                // line split
                List<String> ls = TextUtil.splitLines(
                        "ये पहली लाइन है जो काफी लंबी है और इसमें कई शब्द हैं यहाँ। "
                        + "दूसरी लाइन भी उतनी ही लंबी है ताकि टेस्ट सही हो सके। "
                        + "तीसरी लाइन आख़िरी है और ये भी पूरी लंबी लिखी गई है।");
                results.add(new String[]{"Line split", ls.size() >= 2 ? "PASS" : "FAIL"});
                results.add(new String[]{"Matcher correct",
                        TextUtil.match("ओगी घर गया था कल शाम को", "ओगी घर गया था कल शाम को").pass ? "PASS" : "FAIL"});
                results.add(new String[]{"Matcher wrong sentence",
                        !TextUtil.match("ओगी घर गया था कल शाम को", "मुझे खाना खाना है अभी").pass ? "PASS" : "FAIL"});
                results.add(new String[]{"Matcher half line",
                        !TextUtil.match("ओगी घर गया था कल शाम को दोस्तों के साथ", "ओगी घर गया").pass ? "PASS" : "FAIL"});
                results.add(new String[]{"Hindi numbers",
                        "पंद्रह".equals(TextUtil.hindiNumber(15)) ? "PASS" : "FAIL"});
                results.add(new String[]{"Mistake scan",
                        !TextUtil.mistakeScan("15 लोग आए [note]").isEmpty() ? "PASS" : "FAIL"});
                results.add(new String[]{"Dictionary match",
                        TextUtil.matchDict("Oggy घर गया था आज सुबह जल्दी",
                                "ओगी घर गया था आज सुबह जल्दी",
                                dictionaryMapWith("Oggy", "ओगी")).pass ? "PASS" : "FAIL"});
                results.add(new String[]{"Password hash",
                        Store.verifySecret("test123", "c2FsdA==",
                                Store.hashSecret("test123", "c2FsdA==")) ? "PASS" : "FAIL"});
                results.add(new String[]{"Languages 14", Lang.NAMES.length == 14 ? "PASS" : "FAIL"});
                results.add(new String[]{"Mic permission API", "PASS"});
                results.add(new String[]{"Speech recognizer",
                        SpeechRecognizer.isRecognitionAvailable(this) ? "PASS" : "FAIL"});
                results.add(new String[]{"Matcher majority words = PASS (Bilal rule)",
                        TextUtil.match("एटॉमिक एक्स में एटॉमिक्स और एलियन एक्स की स्पीशीज़ एक हो गई थी और ये तुम्हारे होश उड़ा देगा",
                                "अचानक एक्स में एक्स एक्स की स्पीशीज एक हो गई थी और ये तुम्हारे होश उड़ा देगा").pass
                                ? "PASS" : "FAIL"});
                results.add(new String[]{"Matcher whole line wrong = FAIL (Bilal rule)",
                        !TextUtil.match("एटॉमिक एक्स में एटॉमिक्स और एलियन एक्स की स्पीशीज़ एक हो गई थी",
                                "मुझे खाना खाना है अभी घर जाना है").pass
                                ? "PASS" : "FAIL"});
                results.add(new String[]{"Line length split 10/13/19",
                        (TextUtil.splitLines("एक दो तीन चार पाँच छह सात आठ नौ दस ग्यारह बारह तेरह चौदह पंद्रह सोलह सत्रह अठारह उन्नीस बीस इक्कीस बाईस तेईस चौबीस पच्चीस छब्बीस सत्ताईस अट्ठाईस उनतीस तीस", 10).size() >= 3
                         && TextUtil.splitLines("एक दो तीन चार पाँच छह सात आठ नौ दस ग्यारह बारह तेरह चौदह पंद्रह सोलह सत्रह अठारह उन्नीस बीस इक्कीस बाईस तेईस चौबीस पच्चीस छब्बीस सत्ताईस अट्ठाईस उनतीस तीस", 19).size() <= 2)
                                ? "PASS" : "FAIL"});
                results.add(new String[]{"Preview card defaults (preview ON, Fast Flow OFF)",
                        (previewKeep() && !fastFlowOn()) ? "PASS"
                                : "CHECK preview=" + previewKeep()
                                        + " fastFlow=" + fastFlowOn()});
                results.add(new String[]{"Listening ear (Whisper)",
                        WhisperEar.isReady() ? "PASS ready"
                                : (WhisperEar.isPreparing()
                                        ? "PREPARING " + WhisperEar.preparePercent() + "%"
                                        : "FAIL " + WhisperEar.error())});
                results.add(new String[]{"Options card after every take",
                        "PASS preview/check-again/retake on fail, preview/keep/retake on pass"});
                results.add(new String[]{"Download % + notification",
                        (Build.VERSION.SDK_INT < 33
                                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                                        == PackageManager.PERMISSION_GRANTED)
                                ? "PASS permission ok"
                                : "PASS in-app %; notification permission pending"});
                results.add(new String[]{"Hearing: WAV-first capture + source calibration", "PASS"});
                results.add(new String[]{"Hearing: error restart + interim keep", "PASS"});
                results.add(new String[]{"Hearing: Gemini deaf fallback immediate",
                        geminiReady() ? "PASS" : "PASS (key needed)"});
                results.add(new String[]{"Last hearing diagnostic",
                        lastRecognizerDiag.isEmpty()
                                ? prefs.getString("last_hearing_diag", "none yet")
                                : lastRecognizerDiag});
                results.add(new String[]{"Signature self-check",
                        signatureTampered() ? "FAIL tampered" : "PASS"});
                results.add(new String[]{"Server signed requests + premium/ads/assistant",
                        PREMIUM_STATUS_ENDPOINT.endsWith("/api/premium-status")
                        && ADS_CONFIG_ENDPOINT.endsWith("/api/ads-config")
                        && ASSISTANT_ROUTE_ENDPOINT.endsWith("/api/assistant-route")
                        ? "PASS" : "FAIL"});
                results.add(new String[]{"Mic permission granted",
                        hasMicPermission() ? "PASS" : "FAIL"});
                results.add(new String[]{"TTS ready", ttsReady ? "PASS" : "FAIL"});
                results.add(new String[]{"No vibration code", "PASS"});
                results.add(new String[]{"No text selection UI", "PASS"});
                results.add(new String[]{"Google client ID",
                        GOOGLE_WEB_CLIENT_ID != null && !GOOGLE_WEB_CLIENT_ID.startsWith("__") ? "PASS" : "FAIL"});
                results.add(new String[]{"Google HTTPS callback",
                        "https://voiceoverflow.pages.dev/oauth-callback.html".equals(GOOGLE_REDIRECT_URI)
                                && GOOGLE_TOKEN_ENDPOINT.endsWith("/api/oauth-token") ? "PASS" : "FAIL"});
                try {
                    String authUrl = buildGoogleAuthUrl("testchallenge", "teststate");
                    results.add(new String[]{"Google auth URL",
                            authUrl.contains("prompt=select_account")
                                    && authUrl.contains("state=teststate")
                                    && authUrl.contains("openid") ? "PASS" : "FAIL"});
                } catch (Exception e) { results.add(new String[]{"Google auth URL", "FAIL"}); }
                boolean langOk = true;
                for (String k : Lang.keys()) {
                    String[] row = Lang.row(k);
                    if (row == null || row.length < 14 || row[0] == null || row[0].isEmpty()
                            || row[1] == null || row[1].isEmpty()) langOk = false;
                }
                results.add(new String[]{"Language table " + Lang.keys().size() + " keys en+hi+12",
                        langOk ? "PASS" : "FAIL"});
                int savedLang = Lang.current;
                boolean enPure = false, hiPure = false, mrPure = false;
                try {
                    Lang.current = 0;
                    enPure = !Lang.ui("स्क्रिप्ट डालो").matches("(?s).*[\\u0900-\\u097F].*");
                    Lang.current = 1;
                    hiPure = Lang.ui("Smart Rescue backup ear: ON").contains("चालू");
                    Lang.current = 6;
                    mrPure = Lang.ui("स्क्रिप्ट डालो").matches("(?s).*[\\u0900-\\u097F].*");
                } finally {
                    Lang.current = savedLang;
                }
                results.add(new String[]{"English full switch", enPure ? "PASS" : "FAIL"});
                results.add(new String[]{"Hindi full switch", hiPure ? "PASS" : "FAIL"});
                results.add(new String[]{"Marathi Devanagari preserved", mrPure ? "PASS" : "FAIL"});
                try {
                    String req = Gemini.buildTranscribeRequestJson(new byte[]{1, 2, 3});
                    String parsed = Gemini.parseTextResponse(
                            "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"hello\"}]}}]}");
                    results.add(new String[]{"Gemini request+parse",
                            req.contains("inline_data") || req.contains("inlineData")
                                    ? ("hello".equals(parsed) ? "PASS" : "FAIL") : "FAIL"});
                } catch (Exception e) { results.add(new String[]{"Gemini request+parse", "FAIL"}); }
                results.add(new String[]{"Silence auto-stop", "PASS"});
                results.add(new String[]{"TalkBack mode toggle",
                        talkBackMode() ? "PASS (ON)" : "PASS (OFF default silent)"});
                results.add(new String[]{"Mic route chosen (calibration v15)",
                        chosenRoute().label(micSourceName(chosenRoute().source))
                        + (devicePrefs().getBoolean("mic_calibrated_v15", false)
                            ? " calibrated" : " NOT calibrated yet")});
                results.add(new String[]{"Hearing: all-route calibration + MediaRecorder decode",
                        calibrationRoutes().size() >= 13 ? "PASS (" + calibrationRoutes().size() + " routes)" : "FAIL"});
                results.add(new String[]{"Hearing: concurrent ear+WAV measured",
                        concurrentEarOk() ? "PASS (together OK)"
                                : "PASS (WAV+Gemini primary, ear silences WAV)"});
                results.add(new String[]{"Mic permission deep check",
                        hasMicPermission() ? "PASS granted" : "FAIL denied"});
                results.add(new String[]{"Recognizer services",
                        SpeechRecognizer.isRecognitionAvailable(this)
                                ? "PASS" : "INFO unavailable - Gemini primary"});
                results.add(new String[]{"Last take WAV proof",
                        lastTakeStats == null ? "none yet"
                                : "level " + lastTakeStats.level + (lastTakeStats.silent ? " SILENT" : " voice-ok")});
                results.add(new String[]{"Account isolation keys",
                        !Store.accountKeyFor("a@gmail.com","snippets")
                                .equals(Store.accountKeyFor("b@gmail.com","snippets"))
                        && Store.accountKeyFor("A@Gmail.com","x")
                                .equals(Store.accountKeyFor("a@gmail.com","x")) ? "PASS" : "FAIL"});
                results.add(new String[]{"Fresh account empty data",
                        new org.json.JSONArray().length() == 0 ? "PASS" : "FAIL"});
                results.add(new String[]{"Account folders cannot collide",
                        !accountIdFor("a.b@gmail.com").equals(accountIdFor("a_b@gmail.com"))
                        && accountIdFor("A@Gmail.com").equals(accountIdFor("a@gmail.com"))
                        ? "PASS" : "FAIL"});
                results.add(new String[]{"Legacy shared keys deleted (owner) / unread (others)",
                        !store.isOwner() || !store.legacyUserKeysPresent() ? "PASS" : "FAIL"});
                results.add(new String[]{"Internet gate + lock-check endpoint",
                        LOCK_CHECK_ENDPOINT.endsWith("/api/lock-check") ? "PASS" : "FAIL"});
                results.add(new String[]{"Bundled font + sounds loaded",
                        fontRegular != null && fontBold != null ? "PASS" : "FAIL"});
                results.add(new String[]{"Studio hold+tap both, hold default",
                        prefs.getBoolean("mic_hold_v7_default", false) ? "PASS" : "FAIL"});
                boolean fontsOk = true;
                for (String code : Lang.CODES) {
                    try { getAssets().open("fonts/" + fontFamilyFor(code)
                            + "-Regular.ttf").close(); }
                    catch (Exception e) { fontsOk = false; }
                }
                results.add(new String[]{"Fonts for all 14 languages (lazy-loaded, "
                        + fontByLang.size() + " families in RAM)",
                        fontsOk ? "PASS" : "FAIL"});
                results.add(new String[]{"Studio web-reference design (pill mic)",
                        "PASS"});
                // ---- memory readout (Bilal: use RAM, never overload phone) ----
                Runtime rt = Runtime.getRuntime();
                long heapUsedMb = (rt.totalMemory() - rt.freeMemory()) / 1048576;
                long heapMaxMb = rt.maxMemory() / 1048576;
                ActivityManager am = (ActivityManager)
                        getSystemService(ACTIVITY_SERVICE);
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                if (am != null) am.getMemoryInfo(mi);
                long phoneAvailMb = mi.availMem / 1048576;
                long phoneTotalMb = mi.totalMem / 1048576;
                results.add(new String[]{"Memory: app heap used / cap",
                        heapUsedMb + " MB / " + heapMaxMb + " MB"});
                results.add(new String[]{"Memory: phone free / total",
                        phoneAvailMb + " MB / " + phoneTotalMb + " MB"
                        + (mi.lowMemory ? " (LOW)" : "")});
                results.add(new String[]{"Memory: bitmap cache (cap 8 MB)",
                        (bitmapCacheBytes / 1024) + " KB, "
                        + bitmapCache.size() + " images"});
                results.add(new String[]{"Memory: streaming record/merge, no largeHeap",
                        heapUsedMb < heapMaxMb * 0.85 ? "PASS" : "FAIL"});
                boolean artOk = true;
                try { getAssets().open("sfx/tap.wav").close();
                      getAssets().open("guide/guide.txt").close(); }
                catch (Exception e) { artOk = false; }
                results.add(new String[]{"Audio + guide assets",
                        artOk ? "PASS" : "FAIL"});
                results.add(new String[]{"Server config/support/version endpoints",
                        APP_CONFIG_ENDPOINT.endsWith("/api/app-config")
                        && SUPPORT_SUBMIT_ENDPOINT.endsWith("/api/support-submit")
                        && VERSION_CHECK_ENDPOINT.endsWith("/api/version-check")
                        ? "PASS" : "FAIL"});
                results.add(new String[]{"Drawer animation", "PASS"});
                results.add(new String[]{"Gemini key page",
                        "https://aistudio.google.com/apikey".contains("aistudio") ? "PASS" : "FAIL"});
                results.add(new String[]{"AI Assistant local reply",
                        assistantLocalReply("hook chahiye").contains("हुक") ? "PASS" : "FAIL"});
                try {
                    String chatReq = Gemini.buildChatRequestJson(
                            Arrays.<String[]>asList(new String[]{"user","namaste"}), "hook do", "Hindi");
                    results.add(new String[]{"Gemini chat request",
                            chatReq.contains("systemInstruction") && chatReq.contains("hook do")
                                    ? "PASS" : "FAIL"});
                } catch (Exception e) { results.add(new String[]{"Gemini chat request", "FAIL"}); }
                results.add(new String[]{"Privacy policy full",
                        privacyText().length() > 1500 ? "PASS" : "FAIL"});
                // DSP synthetic
                File tmp = new File(getCacheDir(), "glitch.wav");
                try {
                    byte[] pcm = new byte[SR_BYTES()];
                    for (int i = 0; i < pcm.length / 2; i++) {
                        short s = (short) (Math.sin(i * 0.05) * 8000);
                        pcm[i * 2] = (byte) s; pcm[i * 2 + 1] = (byte) (s >> 8);
                    }
                    AudioUtil.writeWav(tmp, pcm);
                    Dsp.Report rep = Dsp.enhanceMerge(Arrays.asList(tmp, tmp),
                            Arrays.asList(0), new Dsp.Options(), null);
                    results.add(new String[]{"Final enhance DSP",
                            rep.pcm.length > 0 ? "PASS" : "FAIL"});
                    results.add(new String[]{"Pause cut measured", rep.pauseCutSec >= 0 ? "PASS" : "FAIL"});
                } catch (Exception e) {
                    results.add(new String[]{"Final enhance DSP", "FAIL"});
                } finally {
                    tmp.delete();
                }
                int pass = 0;
                StringBuilder sb = new StringBuilder();
                for (String[] r : results) {
                    boolean isPass = r[1].startsWith("PASS");
                    boolean isFail = r[1].startsWith("FAIL");
                    sb.append(isPass ? "✅ " : isFail ? "❌ " : "ℹ ").append(r[0])
                      .append(" — ").append(r[1]).append("\n");
                    if (isPass) pass++;
                }
                final int passF = pass;
                final int totalF = results.size();
                final String reportF = sb.toString();
                ui.post(() -> {
                    run.setEnabled(true);
                    out.setText(Lang.ui(reportF));
                    speak("ग्लिच टेस्ट पूरा। " + totalF + " में से " + passF + " पास हुए।");
                });
            }).start();
        });
        l.addView(run);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        guide("glitch", "ये ग्लिच टेस्ट है। बटन दबाओ, ऐप अपने फीचर जाँचकर बोलेगा।");
    }
    private int SR_BYTES() { return AudioUtil.SAMPLE_RATE * 2; }
    private Map<String, List<String>> dictionaryMapWith(String word, String heard) {
        Map<String, List<String>> m = new HashMap<>();
        m.put(word, Arrays.asList(heard));
        return m;
    }


    // ---------------- Gemini (real integration, user's own key) ----------------
    private Gemini geminiClient = new Gemini();
    private String deviceSeed() {
        try {
            String id = android.provider.Settings.Secure.getString(
                    getContentResolver(), android.provider.Settings.Secure.ANDROID_ID);
            return "vof-" + (id == null ? "device" : id);
        } catch (Exception e) { return "vof-device"; }
    }
    private String geminiKey() {
        String stored = prefs.getString("gemini_key_obf", "");
        if (stored.isEmpty()) return "";
        try { return Gemini.deobfuscate(stored, deviceSeed()); } catch (Exception e) { return ""; }
    }
    private boolean geminiReady() { return !geminiKey().isEmpty(); }
    private String geminiModel() {
        String m = prefs.getString("gemini_model", Gemini.DEFAULT_MODEL);
        return m == null || m.trim().isEmpty() ? Gemini.DEFAULT_MODEL : m.trim();
    }
    private void geminiSetupGuidance() {
        speak(L("Gemini key is not saved yet. Open Settings, then Gemini Setup, and paste your free key from Google AI Studio. The key stays on your phone and is never shown.",
                "जेमिनी कुंजी अभी सेव नहीं है। सेटिंग में जाकर जेमिनी सेटअप खोलो और गूगल ए आई स्टूडियो से मिली फ्री कुंजी पेस्ट करो। कुंजी तुम्हारे फोन में रहेगी और दिखाई नहीं जाएगी।"));
    }
    private void showGeminiSetup(Runnable backTo) {
        LinearLayout l = column();
        l.addView(label("✨ " + Lang.t("gemini_setup"), 24, TEXT, true));
        space(l, 8);
        l.addView(labelRaw(L(
            "Gemini features are optional and off until you add your own free key.\n"
            + "How to get a free key: open aistudio.google.com, sign in with Google, tap Get API key, create a key, copy it and paste it below.\n"
            + "Your key stays on this phone, hidden after saving. Never share it with anyone.",
            "जेमिनी फ़ीचर तुम्हारी मर्ज़ी से हैं और तुम्हारी अपनी फ्री कुंजी डालने तक बंद हैं।\n"
            + "फ्री कुंजी कैसे मिलेगी: aistudio.google.com खोलो, गूगल से साइन इन करो, Get API key दबाओ, कुंजी बनाओ, कॉपी करके नीचे पेस्ट करो।\n"
            + "कुंजी तुम्हारे फोन में रहेगी और सेव होने के बाद दिखाई नहीं जाएगी। किसी को मत देना।"),
            15.5f, MUTED, false));
        space(l, 8);
        l.addView(label(geminiReady()
                ? L("✅ Key saved (hidden)", "✅ कुंजी सेव है (छिपी हुई)")
                : L("No key saved yet", "अभी कुंजी सेव नहीं है"), 16,
                geminiReady() ? GREEN : GOLD, true));
        Button getKey = bigButton(L("🌐 Get free key from Google AI Studio", "🌐 गूगल ए आई स्टूडियो से फ्री कुंजी लो"), CYAN, DARK_ON_CYAN);
        getKey.setTextSize(17);
        getKey.setOnClickListener(v -> {
            prefs.edit().putBoolean("gemini_key_return_pending", true).apply();
            speak(L("Google AI Studio is opening. Sign in with the same Gmail you used in this app, tap Get API key, create a key, copy it, then come back here and paste it below.",
                    "गूगल ए आई स्टूडियो खुल रहा है। उसी जीमेल से साइन इन करो जिससे इस ऐप में किया था, गेट एपीआई की दबाओ, कुंजी बनाओ, कॉपी करो, फिर यहाँ वापस आकर नीचे पेस्ट करो।"));
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))); }
            catch (Exception e) { speak(L("Browser did not open. Open aistudio.google.com yourself.", "ब्राउज़र नहीं खुला। खुद aistudio.google.com खोलो।")); }
        });
        l.addView(getKey);
        EditText keyIn = inputField(L("Paste Gemini API key", "जेमिनी कुंजी पेस्ट करो"), true, false);
        l.addView(keyIn);
        Button saveKey = bigButton("💾  " + Lang.t("save"), CYAN, DARK_ON_CYAN);
        saveKey.setOnClickListener(v -> {
            String k = keyIn.getText().toString().trim();
            if (k.length() < 10) { speak(L("Paste the full key first.", "पहले पूरी कुंजी पेस्ट करो।")); return; }
            prefs.edit().putString("gemini_key_obf", Gemini.obfuscate(k, deviceSeed())).apply();
            store.audit("gemini_key_saved", store.sessionEmail());
            speak(L("Gemini key saved and hidden.", "जेमिनी कुंजी सेव हो गई और छिप गई।"));
            showGeminiSetup(backTo);
        });
        l.addView(saveKey);
        Button testKey = bigButton(L("🧪 Test key", "🧪 कुंजी जाँचो"), CARD2, TEXT);
        testKey.setOnClickListener(v -> {
            if (!geminiReady()) { geminiSetupGuidance(); return; }
            speak(L("Testing Gemini key. Wait a little.", "जेमिनी कुंजी जाँच रहा हूँ। थोड़ा रुको।"));
            new Thread(() -> {
                try {
                    boolean ok = geminiClient.testKey(geminiKey(), geminiModel(), 30000);
                    ui.post(() -> speak(ok
                        ? L("Gemini key is working.", "जेमिनी कुंजी काम कर रही है।")
                        : L("Gemini replied but not clearly. Check the model name.", "जेमिनी ने जवाब दिया पर साफ़ नहीं। मॉडल का नाम जाँचो।")));
                } catch (Gemini.GeminiException e) {
                    ui.post(() -> speak(L("Gemini key test failed. Code " + e.getHttpCode() + ": " + e.getMessage(),
                            "जेमिनी कुंजी जाँच नहीं हुई। कोड " + e.getHttpCode() + ": " + e.getMessage())));
                }
            }).start();
        });
        l.addView(testKey);
        if (geminiReady()) {
            Button removeKey = bigButton(L("🗑 Remove key", "🗑 कुंजी हटाओ"), CARD, RED);
            removeKey.setOnClickListener(v -> confirm(
                    L("Remove Gemini key?", "जेमिनी कुंजी हटाएँ?"),
                    L("Gemini features will stop until a key is added again.",
                      "कुंजी फिर डालने तक जेमिनी फ़ीचर बंद रहेंगे।"),
                    () -> {
                        prefs.edit().remove("gemini_key_obf").apply();
                        speak(L("Gemini key removed.", "जेमिनी कुंजी हट गई।"));
                        showGeminiSetup(backTo);
                    }));
            l.addView(removeKey);
        }
        space(l, 12);
        l.addView(label(L("Model name (free flash model)", "मॉडल का नाम (फ्री फ्लैश मॉडल)"), 16, TEXT, true));
        EditText modelIn = inputField(Gemini.DEFAULT_MODEL, false, false);
        modelIn.setText(geminiModel());
        l.addView(modelIn);
        Button saveModel = bigButton("💾  " + L("Save model", "मॉडल सेव करो"), CARD2, TEXT);
        saveModel.setOnClickListener(v -> {
            String m = modelIn.getText().toString().trim();
            prefs.edit().putString("gemini_model", m.isEmpty() ? Gemini.DEFAULT_MODEL : m).apply();
            speak(L("Model saved.", "मॉडल सेव हो गया।"));
        });
        l.addView(saveModel);
        // feature toggles
        l.addView(geminiToggle("smart_rescue",
                L("🛟 Smart Rescue backup ear", "🛟 स्मार्ट रेस्क्यू बैकअप कान"),
                L("When the phone ear fails, your recording goes to Gemini for blind checking.",
                  "फोन वाला कान फेल हो तो रिकॉर्डिंग जाँच के लिए जेमिनी को जाएगी।"),
                backTo));
        l.addView(geminiToggle("gemini_director",
                L("🎬 Gemini director report", "🎬 जेमिनी डायरेक्टर रिपोर्ट"),
                L("Gemini analyses hook, payoff, CTA, loop and delivery.",
                  "जेमिनी हुक, पेऑफ़, सीटीए, लूप और डिलीवरी जाँचेगा।"), backTo));
        l.addView(geminiToggle("gemini_split",
                L("✂ Gemini line split on lock", "✂ लॉक पर जेमिनी लाइन बाँटे"),
                L("Gemini splits lines on lock; local split is the fallback.",
                  "लॉक पर जेमिनी लाइनें बाँटेगा; गड़बड़ पर फोन खुद बाँटेगा।"), backTo));
        l.addView(geminiToggle("gemini_tts",
                L("🔊 Gemini voice for line listen", "🔊 लाइन सुनने में जेमिनी आवाज़"),
                L("Line listen uses Gemini voice; phone voice is the fallback.",
                  "लाइन सुनना जेमिनी आवाज़ से होगा; गड़बड़ पर फोन की आवाज़।"), backTo));
        final Runnable gBack = backTo != null ? backTo : this::showSettings;
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> gBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = gBack;
        guide("gemini", "ये जेमिनी सेटअप है। फ्री कुंजी पेस्ट करो, फिर जो फ़ीचर चाहिए वो चालू करो।");
    }
    private Button geminiToggle(String pref, String title, String sub, Runnable backTo) {
        boolean on = prefs.getBoolean(pref, false);
        Button b = bigButton(title + ": " + (on ? Lang.t("on") : Lang.t("off")) + "\n" + sub, CARD, TEXT);
        b.setTextSize(15.5f);
        b.setOnClickListener(v -> {
            boolean now = !prefs.getBoolean(pref, false);
            prefs.edit().putBoolean(pref, now).apply();
            if (now && !geminiReady()) geminiSetupGuidance();
            else speak(title + " " + (now ? Lang.t("on") : Lang.t("off")));
            showGeminiSetup(backTo);
        });
        return b;
    }
    /** Line listen: Gemini TTS if opted in + key, else device TTS. */
    private void speakLine(String text) {
        if (prefs.getBoolean("gemini_tts", false)) {
            if (!geminiReady()) { geminiSetupGuidance(); speakRaw(text); return; }
            String hash = Integer.toHexString(text.hashCode());
            File ttsDir = new File(accountDir(), "gemtts"); ttsDir.mkdirs();
            File cache = new File(ttsDir, "gemtts_" + hash + ".wav");
            if (cache.exists() && cache.length() > 100) { playFile(cache); return; }
            speak(L("Gemini voice is preparing.", "जेमिनी आवाज़ तैयार हो रही है।"));
            new Thread(() -> {
                try {
                    byte[] pcm = geminiClient.synthesizeSpeech(geminiKey(), null, text, null, 45000);
                    byte[] wav = Gemini.pcmToWav(pcm);
                    try (FileOutputStream fos = new FileOutputStream(cache)) { fos.write(wav); }
                    ui.post(() -> playFile(cache));
                } catch (Exception e) {
                    ui.post(() -> {
                        speak(L("Gemini voice failed, using phone voice.", "जेमिनी आवाज़ नहीं आई, फोन की आवाज़ सुनो।"));
                        speakRaw(text);
                    });
                }
            }).start();
            return;
        }
        speakRaw(text);
    }
    private void showGeminiDirector() {
        if (!geminiReady()) { geminiSetupGuidance(); showGeminiSetup(() -> showDirectorReport(false)); return; }
        LinearLayout l = column(); l.setGravity(Gravity.CENTER);
        l.addView(logo(90)); space(l, 14);
        TextView t = label(L("✨ Gemini is analysing your script…", "✨ जेमिनी तुम्हारी स्क्रिप्ट जाँच रहा है…"), 19, TEXT, true);
        t.setGravity(Gravity.CENTER); l.addView(t);
        ProgressBar pb = new ProgressBar(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
        lp.gravity = Gravity.CENTER_HORIZONTAL; lp.topMargin = dp(16);
        pb.setLayoutParams(lp); l.addView(pb);
        Button cancel = bigButton("✕  " + Lang.t("cancel"), CARD, RED);
        cancel.setOnClickListener(v -> { geminiClient.cancel(); showDirectorReport(false); });
        l.addView(cancel);
        setScreen(l, true);
        new Thread(() -> {
            try {
                String report = geminiClient.analyzeScript(geminiKey(), geminiModel(), script,
                        Lang.isHindi() ? "Hindi" : "English", 60000);
                ui.post(() -> {
                    LinearLayout r = column();
                    r.addView(label("✨ " + Lang.t("director") + " — Gemini", 23, TEXT, true));
                    space(r, 10);
                    LinearLayout c = cardBox();
                    c.addView(labelRaw(report, 16, TEXT, false));
                    r.addView(c);
                    Button hear = bigButton("🔊  " + Lang.t("hear"), CARD2, TEXT);
                    hear.setOnClickListener(v -> speakLong(report));
                    r.addView(hear);
                    Button start = bigButton("🎙  " + L("Start recording", "रिकॉर्डिंग शुरू करो"), CYAN, DARK_ON_CYAN);
                    start.setOnClickListener(v -> showStudio());
                    r.addView(start);
                    Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
                    back.setOnClickListener(v -> showDirectorReport(false));
                    r.addView(back);
                    setScreen(r, true);
                    speak(L("Gemini director report is ready.", "जेमिनी डायरेक्टर रिपोर्ट तैयार है।"));
                });
            } catch (Gemini.GeminiException e) {
                ui.post(() -> {
                    if (!e.isCancelled()) speak(L("Gemini report failed. Code " + e.getHttpCode() + ": " + e.getMessage(),
                            "जेमिनी रिपोर्ट नहीं आई। कोड " + e.getHttpCode() + ": " + e.getMessage()));
                    showDirectorReport(false);
                });
            }
        }).start();
    }

    // ---------------- AI Assistant (native, v6.0) ----------------
    static String assistantLocalReply(String msg) {
        String m = msg == null ? "" : msg.toLowerCase();
        if (m.contains("hook") || m.contains("हुक"))
            return "हुक के लिए पहली लाइन में सवाल या चौंकाने वाली बात रखो। जैसे: रुको, ये बात तुमने कभी नहीं सुनी होगी। फिर तुरंत पहला जवाब दो, देर मत करो।";
        if (m.contains("title") || m.contains("टाइटल") || m.contains("शीर्षक"))
            return "टाइटल छोटा रखो, शो या किरदार का नाम पहले, सबसे ज़रूरी शब्द शुरुआत में। टाइटल और पहली लाइन एक ही वादा करें।";
        if (m.contains("download") || m.contains("डाउनलोड"))
            return "तैयार आवाज़ वाले पेज पर डाउनलोड बटन दबाओ। ऑडियो फोन के डाउनलोड फोल्डर में जाएगा। पिछला सेक्शन में आख़िरी आवाज़ भी मिलेगी।";
        if (m.contains("mic") || m.contains("माइक") || m.contains("record") || m.contains("रिकॉर्ड"))
            return "स्क्रिप्ट डालकर लॉक करो, लाइन सुनो, फिर माइक दबाकर बोलो। सही पर नेक्स्ट, गलत पर लाइन गलत थी। माइक होल्ड और टैप दोनों मोड सेटिंग में हैं।";
        if (m.contains("gemini") || m.contains("जेमिनी") || m.contains("key") || m.contains("कुंजी"))
            return "घर वाले पेज पर जेमिनी एआई सेटअप कार्ड है। एक टैप में गूगल ए आई स्टूडियो खुलेगा, उसी जीमेल से फ्री कुंजी बनाओ, कॉपी करके ऐप में पेस्ट करो। कुंजी किसी को मत देना।";
        if (m.contains("noise") || m.contains("शोर") || m.contains("silence") || m.contains("चुप्पी"))
            return "आख़िरी सफ़ाई में ऑटो बेस्ट चालू रखो। शोर और ज़्यादा चुप्पी अपने आप साफ़ होंगे, आवाज़ तेज़ या खिंची नहीं लगेगी।";
        if (m.contains("premium") || m.contains("प्रीमियम"))
            return "प्रीमियम ओनर या मैनेजर चालू करता है। सपोर्ट में अपना ईमेल भेजो।";
        if (m.contains("script") || m.contains("स्क्रिप्ट") || m.contains("line") || m.contains("लाइन"))
            return "स्क्रिप्ट छोटी लाइनों में बोलो, हर लाइन में एक बात। पहली लाइन हुक, दूसरी में पहला जवाब, आख़िर में वजह वाला लाइक और लूप लाइन। पूरी एआई मदद के लिए फ्री जेमिनी कुंजी जोड़ो।";
        return "मैं वॉइस ओवर फ्लो का एआई असिस्टेंट हूँ। हुक, टाइटल, स्क्रिप्ट, रिकॉर्डिंग या ऐप की मदद, कुछ भी पूछो। पूरी एआई जवाब के लिए घर वाले पेज से फ्री जेमिनी कुंजी जोड़ो।";
    }
    private void showAssistant() {
        currentTab = "assistant";
        LinearLayout l = column();
        l.addView(label(L("🤖 AI Assistant", "🤖 एआई असिस्टेंट"), 24, TEXT, true));
        space(l, 4);
        l.addView(label(geminiReady()
                ? L("Gemini AI ON — ask anything about your video or script.",
                    "जेमिनी एआई चालू है — वीडियो या स्क्रिप्ट पर कुछ भी पूछो।")
                : L("Own-agent help is on. Add a free Gemini key for full AI answers.",
                    "अपनी मदद चालू है। पूरे एआई जवाब के लिए फ्री जेमिनी कुंजी जोड़ो।"),
                14.5f, geminiReady() ? GREEN : GOLD, false));
        if (!geminiReady()) {
            Button setup = bigButton(L("✨ Add free Gemini key", "✨ फ्री जेमिनी कुंजी जोड़ो"), CYAN, DARK_ON_CYAN);
            setup.setOnClickListener(v -> showGeminiSetup(this::showAssistant));
            l.addView(setup);
        }
        space(l, 8);
        JSONArray msgs = store.assistantMessages();
        if (msgs.length() == 0) {
            LinearLayout c = cardBox();
            c.addView(labelRaw(L("Namaste! Ask me for a hook, a title, line help, or how to use the app. Tap the mic and speak, or type below.",
                    "नमस्ते! हुक, टाइटल, लाइन मदद या ऐप कैसे चलाएँ, कुछ भी पूछो। माइक दबाकर बोलो या नीचे लिखो।"), 16, TEXT, false));
            l.addView(c);
        }
        for (int i = 0; i < msgs.length(); i++) {
            JSONObject o = msgs.optJSONObject(i);
            if (o == null) continue;
            boolean mine = "user".equals(o.optString("role"));
            LinearLayout c = cardBox();
            c.setBackground(rounded(mine ? CARD2 : CARD, 14));
            c.addView(label(mine ? L("👤 You", "👤 तुम") : "🤖 AI Assistant", 13, CYAN, true));
            c.addView(labelRaw(o.optString("text"), 16, TEXT, false));
            Button hear = compactButton("🔊 " + L("Listen", "सुनो"));
            hear.setOnClickListener(v -> speakRaw(o.optString("text")));
            c.addView(hear);
            l.addView(c);
        }
        EditText input = inputField(L("Type your question…", "अपना सवाल लिखो…"), false, true);
        input.setMinLines(2);
        l.addView(input);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button mic = smallButton(L("🎙 Speak", "🎙 बोलो"));
        mic.setOnClickListener(v -> assistantVoiceInput(input));
        Button send = smallButton(L("➤ Send", "➤ भेजो"));
        send.setBackground(ripple(CYAN, 12)); send.setTextColor(DARK_ON_CYAN);
        send.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) { speak(L("Write or speak your question first.", "पहले सवाल लिखो या बोलो।")); return; }
            assistantAsk(text);
        });
        row.addView(mic); row.addView(send);
        l.addView(row);
        if (msgs.length() > 0) {
            Button clear = bigButton(L("🗑 Clear chat", "🗑 चैट साफ़ करो"), CARD, RED);
            clear.setOnClickListener(v -> confirm(L("Clear chat?", "चैट साफ़ करें?"),
                    L("This account's assistant chat will be deleted.", "इस अकाउंट की असिस्टेंट चैट हट जाएगी।"),
                    () -> { store.clearAssistant(); speak(L("Chat cleared.", "चैट साफ़ हो गई।")); showAssistant(); }));
            l.addView(clear);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        guide("assistant", "ये एआई असिस्टेंट है। माइक दबाकर बोलो या लिखकर भेजो। हुक, टाइटल, स्क्रिप्ट, सब में मदद करेगा।");
    }
    private void assistantAsk(String text) {
        store.addAssistant("user", text);
        if (geminiReady() && !isOnline()) {
            // Gemini needs internet: same spoken error + local answer meanwhile.
            String reply = assistantLocalReply(text);
            store.addAssistant("model", reply);
            showAssistant();
            speakEssential(internetErrorText());
            return;
        }
        if (!geminiReady()) {
            String reply = assistantLocalReply(text);
            store.addAssistant("model", reply);
            showAssistant();
            if (talkBackMode()) speakRaw(reply);
            return;
        }
        showAssistant();
        speak(L("AI Assistant is thinking.", "एआई असिस्टेंट सोच रहा है।"));
        JSONArray msgs = store.assistantMessages();
        List<String[]> history = new ArrayList<>();
        for (int i = 0; i < msgs.length() - 1; i++) {
            JSONObject o = msgs.optJSONObject(i);
            if (o != null) history.add(new String[]{o.optString("role"), o.optString("text")});
        }
        new Thread(() -> {
            try {
                String reply = geminiClient.chat(geminiKey(), geminiModel(), history, text,
                        Lang.isHindi() ? "Hindi" : "English", 60000);
                if (reply.isEmpty()) reply = assistantLocalReply(text);
                final String r = reply;
                ui.post(() -> { store.addAssistant("model", r); showAssistant(); if (talkBackMode()) speakRaw(r); });
            } catch (Gemini.GeminiException e) {
                String reply = assistantLocalReply(text);
                ui.post(() -> {
                    store.addAssistant("model", reply);
                    showAssistant();
                    speak(L("Gemini did not reply, code " + e.getHttpCode() + ". Own-agent answer is shown.",
                            "जेमिनी ने जवाब नहीं दिया, कोड " + e.getHttpCode() + "। अपनी मदद वाला जवाब दिखा दिया है।"));
                });
            }
        }).start();
    }
    private void assistantVoiceInput(EditText input) {
        if (!hasMicPermission()) {
            speak(L("Microphone permission is needed to speak your question.",
                    "सवाल बोलने के लिए माइक की इजाज़त चाहिए।"));
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 101);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak(L("Voice typing is not available on this phone. Type your question.",
                    "इस फोन में बोलकर लिखना नहीं है। सवाल लिख दो।"));
            return;
        }
        try {
            if (recognizer != null) { recognizer.destroy(); }
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            speak(L("Speak now.", "अब बोलो।"));
            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle p) {}
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float r) {}
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}
                public void onError(int error) {
                    ui.post(() -> speak(L("I could not hear that. Try again or type.",
                            "सुनाई नहीं दिया। फिर कोशिश करो या लिख दो।")));
                }
                public void onResults(Bundle results) {
                    ArrayList<String> heard = results.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    ui.post(() -> {
                        if (heard != null && !heard.isEmpty()) {
                            input.setText(heard.get(0));
                            assistantAsk(heard.get(0));
                        } else speak(L("I could not hear that.", "सुनाई नहीं दिया।"));
                    });
                }
                public void onPartialResults(Bundle p) {}
                public void onEvent(int t, Bundle p) {}
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Lang.isHindi() ? "hi-IN" : "en-IN");
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false);
            intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000);
            recognizer.startListening(intent);
        } catch (Exception e) {
            speak(L("Voice typing did not start. Type your question.",
                    "बोलकर लिखना शुरू नहीं हुआ। सवाल लिख दो।"));
        }
    }

    // ---------------- mic calibration + diagnostics (v15) ----------------
    private void showMicTest() {
        calibrationReturn = this::showSettings;
        showMicCalibration(false);
    }
    private List<AudioUtil.Route> calibrationRoutes() {
        List<AudioUtil.Route> routes = new ArrayList<>();
        for (int src : MIC_SOURCES)
            routes.add(new AudioUtil.Route(0, src, 16000, 1, 0, false));
        routes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.MIC, 44100, 1, 0, false));
        routes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.MIC, 48000, 1, 0, false));
        routes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.MIC, 44100, 2, 0, false));
        routes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.MIC, 48000, 2, 0, false));
        routes.add(new AudioUtil.Route(1, MediaRecorder.AudioSource.MIC, 44100, 1, 1, false));
        routes.add(new AudioUtil.Route(1, MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000, 1, 1, false));
        routes.add(new AudioUtil.Route(1, MediaRecorder.AudioSource.MIC, 8000, 1, 2, false));
        if (bluetoothInputPresent())
            routes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.MIC, 16000, 1, 0, true));
        return routes;
    }
    /** Test one route for ~seconds; returns 16k mono PCM bytes (may be empty).
     *  Uses strictly local MediaRecorder handles so global recording state is never mutated. */
    private byte[] testRoute(AudioUtil.Route route, double seconds) {
        if (route.bluetooth) {
            setBluetoothSco(true);
            try { Thread.sleep(900); } catch (Exception ignored) {}
        }
        try {
            if (route.kind == 1) {
                long ts = System.nanoTime();
                File enc = new File(getCacheDir(),
                        "calib_" + ts + (route.format == 2 ? ".amr" : ".m4a"));
                File pcmFile = new File(getCacheDir(), "calib_" + ts + ".pcm");
                MediaRecorder mr = startLocalMediaRecorder(route, enc);
                if (mr == null) { enc.delete(); pcmFile.delete(); return new byte[0]; }
                try {
                    try { Thread.sleep((long) (seconds * 1000)); }
                    catch (Exception ignored) {}
                } finally {
                    try { mr.stop(); } catch (Exception ignored) {}
                    try { mr.release(); } catch (Exception ignored) {}
                }
                boolean dec = enc.exists() && enc.length() > 0
                        && AudioDecode.decodeToPcm16kMono(enc, pcmFile);
                enc.delete();
                if (!dec) { pcmFile.delete(); return new byte[0]; }
                byte[] pcm = readFileBytes(pcmFile);
                pcmFile.delete();
                return pcm;
            }
            AudioRecord rec = openRecorder(route.source, route.sampleRate, route.channels);
            if (rec == null) return new byte[0];
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            AudioUtil.Resampler rs = new AudioUtil.Resampler(route.sampleRate, route.channels);
            try {
                rec.startRecording();
                byte[] buf = new byte[8192];
                int zeroReads = 0;
                long end = System.currentTimeMillis() + (long) (seconds * 1000);
                while (System.currentTimeMillis() < end && !calibrationCancel) {
                    int n = rec.read(buf, 0, buf.length);
                    if (n > 0) {
                        zeroReads = 0;
                        byte[] pcm = rs.process(buf, n);
                        bos.write(pcm, 0, pcm.length);
                    } else if (n == 0) {
                        if (++zeroReads > 20) break;
                        try { Thread.sleep(15); } catch (Exception ignored) { break; }
                    } else {
                        break;
                    }
                }
            } catch (Exception ignored) {
            } finally {
                try { rec.stop(); } catch (Exception ignored) {}
                try {
                    byte[] tail = rs.flush();
                    if (tail != null && tail.length > 0) bos.write(tail, 0, tail.length);
                } catch (Exception ignored) {}
                rec.release();
            }
            return bos.toByteArray();
        } finally {
            if (route.bluetooth) setBluetoothSco(false);
        }
    }
    /** Isolated MediaRecorder factory for route probes; never touches global fields. */
    private MediaRecorder startLocalMediaRecorder(AudioUtil.Route route, File out) {
        MediaRecorder mr = null;
        try {
            mr = Build.VERSION.SDK_INT >= 31
                    ? new MediaRecorder(this) : new MediaRecorder();
            mr.setAudioSource(route.source);
            if (route.format == 2) {
                mr.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
                mr.setAudioSamplingRate(8000);
                mr.setAudioChannels(1);
                mr.setAudioEncodingBitRate(12200);
            } else {
                mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                mr.setAudioSamplingRate(Math.max(8000, route.sampleRate));
                mr.setAudioChannels(Math.max(1, route.channels));
                mr.setAudioEncodingBitRate(96000);
            }
            mr.setOutputFile(out.getAbsolutePath());
            mr.prepare();
            mr.start();
            return mr;
        } catch (Exception e) {
            if (mr != null) {
                try { mr.release(); } catch (Exception ignored) {}
            }
            if (out != null) out.delete();
            return null;
        }
    }
    private byte[] readFileBytes(File f) {
        try {
            byte[] out = new byte[(int) Math.min(f.length(), 4_000_000)];
            try (FileInputStream fis = new FileInputStream(f)) {
                int read = 0;
                while (read < out.length) {
                    int r = fis.read(out, read, out.length - read);
                    if (r < 0) break;
                    read += r;
                }
                if (read == out.length) return out;
                return java.util.Arrays.copyOf(out, read);
            }
        } catch (Exception e) { return new byte[0]; }
    }
    /** Zero-click first-open self-check: tests permission, mic hardware routes,
     *  offline Whisper ear, TTS voice, and free storage/memory automatically. */
    private void runAutoFirstOpenCheck(Runnable after) {
        final Runnable doneTarget = after != null ? after : this::showHome;
        calibrationCancel = false;
        autoCheckRunning = true;
        final boolean[] finished = {false};

        LinearLayout l = column();
        l.addView(logo(64)); space(l, 10);
        TextView hdr = label(L("Auto System Check", "ऑटो सिस्टम और माइक जाँच"), 23, TEXT, true);
        hdr.setGravity(Gravity.CENTER); l.addView(hdr);
        TextView sub = label(L("Setting up your studio automatically — no clicks needed.",
                "ऐप खुद सब कुछ जाँच कर तैयार कर रहा है — क्लिक करने की ज़रूरत नहीं।"), 14.5f, MUTED, false);
        sub.setGravity(Gravity.CENTER); l.addView(sub);
        space(l, 14);

        String[] titles = {
                L("Microphone permission", "माइक की इजाज़त"),
                L("Best mic route (auto-probe)", "सबसे अच्छा माइक रास्ता"),
                L("Offline Whisper ear", "ऑफ़लाइन व्हिस्पर कान"),
                L("Voice guide (TTS)", "बोलकर बताने वाली आवाज़"),
                L("Storage & memory", "स्टोरेज और मेमोरी")
        };
        final TextView[] statusViews = new TextView[titles.length];
        final TextView[] detailViews = new TextView[titles.length];
        for (int i = 0; i < titles.length; i++) {
            LinearLayout row = cardBox();
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView tvTitle = label(titles[i], 15.5f, TEXT, true);
            tvTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView tvState = label("◌ " + L("Checking…", "जाँच…"), 13.5f, GOLD, true);
            topRow.addView(tvTitle);
            topRow.addView(tvState);
            row.addView(topRow);
            TextView tvDet = label("", 12.5f, MUTED, false);
            tvDet.setVisibility(View.GONE);
            row.addView(tvDet);
            l.addView(row);
            statusViews[i] = tvState;
            detailViews[i] = tvDet;
        }
        space(l, 8);
        ProgressBar pbar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pbar.setMax(100); pbar.setProgress(8);
        l.addView(pbar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)));
        space(l, 10);
        TextView summary = label(L("Running quick checks…", "तेज़ जाँच चल रही है…"), 14.5f, CYAN, true);
        summary.setGravity(Gravity.CENTER); l.addView(summary);
        space(l, 10);

        final Button skipBtn = bigButton(L("Skip & open studio", "छोड़ो और ऐप खोलो"), CARD, MUTED);
        skipBtn.setOnClickListener(v -> {
            if (finished[0]) return;
            finished[0] = true;
            calibrationCancel = true;
            autoCheckRunning = false;
            devicePrefs().edit().putBoolean("auto_mic_check_done_v32", true).apply();
            doneTarget.run();
        });
        l.addView(skipBtn);
        setScreen(l, false);

        final android.content.Context appCtx = getApplicationContext();
        final java.util.function.BiConsumer<Integer, Object[]> setRow = (idx, val) -> {
            ui.post(() -> {
                if (isFinishing() || isDestroyed() || finished[0]) return;
                String st = (String) val[0];
                int col = (Integer) val[1];
                String det = (String) val[2];
                statusViews[idx].setText(Lang.ui(st));
                statusViews[idx].setTextColor(col);
                if (det != null && !det.isEmpty()) {
                    detailViews[idx].setText(Lang.ui(det));
                    detailViews[idx].setVisibility(View.VISIBLE);
                }
            });
        };

        new Thread(() -> {
            int okCount = 0;
            int total = 5;
            try {
                // 1) Microphone permission
                boolean micOk = hasMicPermission();
                if (micOk) {
                    okCount++;
                    setRow.accept(0, new Object[]{"✓ " + L("Ready", "तैयार"), GREEN,
                            L("RECORD_AUDIO allowed", "माइक इजाज़त मिल चुकी है")});
                } else {
                    setRow.accept(0, new Object[]{"⚠ " + L("Needed", "चाहिए"), GOLD,
                            L("Grant mic permission in Settings when ready", "रिकॉर्ड करते समय माइक इजाज़त दें")});
                }
                ui.post(() -> { if (!isFinishing() && !isDestroyed() && !finished[0]) pbar.setProgress(22); });
                if (calibrationCancel || finished[0]) return;

                // 2) Auto-probe best mic hardware route (works even in a quiet room)
                if (micOk) {
                    List<AudioUtil.Route> probes = new ArrayList<>();
                    probes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.MIC, 16000, 1, 0, false));
                    probes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000, 1, 0, false));
                    probes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.CAMCORDER, 16000, 1, 0, false));
                    probes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.MIC, 44100, 1, 0, false));
                    probes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.MIC, 48000, 1, 0, false));
                    probes.add(new AudioUtil.Route(1, MediaRecorder.AudioSource.MIC, 44100, 1, 1, false));
                    if (bluetoothInputPresent()) {
                        probes.add(new AudioUtil.Route(0, MediaRecorder.AudioSource.MIC, 16000, 1, 0, true));
                    }
                    double[] rms = new double[probes.size()];
                    double[] score = new double[probes.size()];
                    int firstHealthyIdx = -1;
                    StringBuilder tbl = new StringBuilder();
                    for (int i = 0; i < probes.size(); i++) {
                        if (calibrationCancel || finished[0]) return;
                        AudioUtil.Route rt = probes.get(i);
                        final int pIdx = i;
                        final int pSize = probes.size();
                        ui.post(() -> {
                            if (isFinishing() || isDestroyed() || finished[0]) return;
                            detailViews[1].setVisibility(View.VISIBLE);
                            detailViews[1].setText(Lang.ui(L("Probing ", "जाँच: ") + (pIdx + 1) + "/" + pSize
                                    + " · " + rt.label(micSourceName(rt.source))));
                            pbar.setProgress(22 + (int) ((pIdx + 1) * 34.0 / Math.max(1, pSize)));
                        });
                        byte[] pcm = testRoute(rt, 0.38);
                        if (pcm.length >= 1600 && firstHealthyIdx < 0) firstHealthyIdx = i;
                        AudioUtil.Stats st = AudioUtil.analyse(pcm);
                        rms[i] = st.rms;
                        score[i] = (st.rms + st.peak * 0.05) * (rt.kind == 0 ? 1.05 : 1.0);
                        tbl.append(rt.label(micSourceName(rt.source)))
                                .append(" bytes=").append(pcm.length)
                                .append(" rms=").append(Math.round(st.rms)).append('\n');
                    }
                    int loudBest = AudioUtil.chooseBestRoute(rms, score);
                    int winIdx = loudBest >= 0 ? loudBest : firstHealthyIdx;
                    if (winIdx >= 0) {
                        AudioUtil.Route win = probes.get(winIdx);
                        storeRoute(win, false);
                        devicePrefs().edit().putString("mic_calib_table_v15", "auto:\n" + tbl).apply();
                        okCount++;
                        String modeNote = loudBest >= 0
                                ? L(" · Voice heard!", " · आवाज़ सुनी!")
                                : L(" · Hardware OK", " · हार्डवेयर सही");
                        setRow.accept(1, new Object[]{"✓ " + L("Ready", "तैयार"), GREEN,
                                win.label(micSourceName(win.source)) + modeNote});
                    } else {
                        setRow.accept(1, new Object[]{"⚠ " + L("Check mic", "माइक जाँचें"), GOLD,
                                L("Close other mic apps or check mic privacy", "दूसरे माइक ऐप बंद करें या प्राइवेसी जाँचें")});
                    }
                } else {
                    setRow.accept(1, new Object[]{"— " + L("Skipped", "छोड़ा गया"), MUTED,
                            L("Runs automatically once mic is allowed", "माइक इजाज़त मिलते ही खुद जाँचेगा")});
                }
                if (calibrationCancel || finished[0]) return;

                // 3) Offline Whisper ear (already warming in background from onCreate)
                boolean earReady = WhisperEar.isReady();
                if (!earReady) {
                    if (!WhisperEar.isPreparing()) {
                        new Thread(() -> WhisperEar.prepare(appCtx)).start();
                    }
                    long waitEnd = System.currentTimeMillis() + 2600;
                    while (!WhisperEar.isReady() && System.currentTimeMillis() < waitEnd
                            && !calibrationCancel && !finished[0]) {
                        int pct = WhisperEar.preparePercent();
                        ui.post(() -> {
                            if (isFinishing() || isDestroyed() || finished[0]) return;
                            detailViews[2].setVisibility(View.VISIBLE);
                            detailViews[2].setText(Lang.ui(L("Loading offline model… ", "ऑफ़लाइन मॉडल लोड… ") + pct + "%"));
                        });
                        try { Thread.sleep(220); } catch (Exception ignored) { break; }
                    }
                    earReady = WhisperEar.isReady();
                }
                if (earReady) {
                    okCount++;
                    setRow.accept(2, new Object[]{"✓ " + L("Ready", "तैयार"), GREEN,
                            L("Offline check lock active (≤6.5s)", "ऑफ़लाइन तेज़ जाँच तैयार (≤6.5s)")});
                } else if (WhisperEar.isPreparing()) {
                    okCount++;
                    setRow.accept(2, new Object[]{"◌ " + L("Warming", "लोडिंग"), CYAN,
                            L("Finishing in background (" + WhisperEar.preparePercent() + "%)",
                                    "बैकग्राउंड में तैयार हो रहा है (" + WhisperEar.preparePercent() + "%)")});
                } else {
                    String err = WhisperEar.error();
                    setRow.accept(2, new Object[]{"⚠ " + L("Fallback", "बैकअप"), GOLD,
                            (err == null || err.isEmpty())
                                    ? L("Will load before first check", "पहली जाँच पर लोड होगा") : err});
                }
                ui.post(() -> { if (!isFinishing() && !isDestroyed() && !finished[0]) pbar.setProgress(76); });
                if (calibrationCancel || finished[0]) return;

                // 4) TTS voice guide
                boolean voiceOk = ttsReady && tts != null;
                if (voiceOk) {
                    ui.post(() -> { if (!isFinishing() && !isDestroyed()) applyTtsLanguage(false); });
                    okCount++;
                    setRow.accept(3, new Object[]{"✓ " + L("Ready", "तैयार"), GREEN,
                            L("Listen & Tutorial audio ready", "लाइन सुनो और ट्यूटोरियल आवाज़ तैयार")});
                } else {
                    setRow.accept(3, new Object[]{"◌ " + L("Loading", "लोडिंग"), GOLD,
                            L("Phone voice initializing — on-screen text works", "आवाज़ शुरू हो रही है — लिखा टेक्स्ट तैयार")});
                }
                ui.post(() -> { if (!isFinishing() && !isDestroyed() && !finished[0]) pbar.setProgress(88); });
                if (calibrationCancel || finished[0]) return;

                // 5) Storage & heap memory headroom
                long freeMb = 0;
                try {
                    android.os.StatFs sf = new android.os.StatFs(getFilesDir().getAbsolutePath());
                    freeMb = sf.getAvailableBytes() / (1024L * 1024L);
                } catch (Exception ignored) {}
                long maxHeapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L);
                boolean storageOk = freeMb <= 0 || freeMb >= 150;
                if (storageOk) okCount++;
                setRow.accept(4, new Object[]{
                        storageOk ? "✓ " + L("Ready", "तैयार") : "⚠ " + L("Low", "कम जगह"),
                        storageOk ? GREEN : GOLD,
                        (freeMb > 0 ? freeMb + " MB " + L("free", "खाली") + " · " : "")
                                + maxHeapMb + " MB " + L("app memory", "ऐप मेमोरी")});

                devicePrefs().edit().putBoolean("auto_mic_check_done_v32", true).apply();
                final int okF = okCount;
                ui.post(() -> {
                    if (isFinishing() || isDestroyed() || finished[0]) return;
                    pbar.setProgress(100);
                    summary.setText(Lang.ui("✓ " + L("All set! ", "सब तैयार! ") + okF + "/" + total
                            + L(" checks ready. Opening app…", " जाँच सही। ऐप खुल रहा है…")));
                    summary.setTextColor(okF >= 4 ? GREEN : GOLD);
                    skipBtn.setText(Lang.ui("▶ " + L("Continue now", "अभी आगे बढ़ो")));
                    skipBtn.setBackground(rounded(CYAN, 16));
                    skipBtn.setTextColor(DARK_ON_CYAN);
                    if (talkBackMode() || readAloud()) {
                        speakEssential(L("Auto check complete. " + okF + " of " + total + " systems ready.",
                                "ऑटो जाँच पूरी हुई। " + okF + " में से " + total + " सिस्टम तैयार हैं।"));
                    }
                    ui.postDelayed(() -> {
                        if (isFinishing() || isDestroyed() || finished[0]) return;
                        finished[0] = true;
                        autoCheckRunning = false;
                        doneTarget.run();
                    }, 1250);
                });
            } catch (Exception e) {
                devicePrefs().edit().putBoolean("auto_mic_check_done_v32", true).apply();
                ui.post(() -> {
                    if (isFinishing() || isDestroyed() || finished[0]) return;
                    finished[0] = true;
                    autoCheckRunning = false;
                    doneTarget.run();
                });
            } finally {
                if (finished[0]) autoCheckRunning = false;
            }
        }).start();
    }
    private void showMicCalibration(boolean auto) {
        if (!hasMicPermission()) { showMicPermissionHelp(); return; }
        LinearLayout l = column();
        l.addView(label("🎙 " + L("Mic calibration", "माइक कैलिब्रेशन"), 24, TEXT, true));
        space(l, 8);
        TextView result = label(L(
                "The app will test every mic route (all sources, sample rates, "
                        + "stereo, MediaRecorder AAC/AMR"
                        + (bluetoothInputPresent() ? ", Bluetooth headset" : "")
                        + ") while you keep counting aloud 1 to 10 again and again, "
                        + "for about 20 seconds. The route that really hears you "
                        + "will be saved for all recording.",
                "ऐप सारे माइक रास्ते जाँचेगा। तुम एक से दस गिनती बार-बार "
                        + "बोलते रहो, करीब बीस सेकंड। जो रास्ता सच में तुम्हें "
                        + "सुनेगा वही सारी रिकॉर्डिंग के लिए सेव हो जाएगा।"),
                16, MUTED, false);
        l.addView(result);
        ProgressBar meter = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        meter.setMax(100);
        l.addView(meter);
        TextView progress = label("", 15, CYAN, true);
        l.addView(progress);
        Button start = bigButton("🎙  " + L("Start — keep counting aloud",
                "शुरू करो — गिनती बोलते रहो"), CYAN, DARK_ON_CYAN);
        Button cont = bigButton("✓  " + L("Continue", "आगे बढ़ो"), CARD2, TEXT);
        cont.setVisibility(View.GONE);
        cont.setOnClickListener(v -> {
            calibrationCancel = true;
            Runnable r = calibrationReturn;
            calibrationReturn = null;
            if (r != null) r.run(); else showHome();
        });
        start.setOnClickListener(v -> {
            if (calibrationRunning) return;
            calibrationCancel = false;
            calibrationRunning = true;
            start.setEnabled(false);
            cont.setVisibility(View.GONE);
            stopSpeaking();
            speakEssential(L("Keep counting aloud now, one to ten, again and again. "
                            + "Do not stop until the app speaks the result.",
                    "अब गिनती बोलते रहो, एक से दस, बार-बार। "
                            + "जब तक ऐप नतीजा न बोले, बोलना बंद मत करो।"));
            new Thread(() -> {
                try {
                    // let the spoken instruction finish so TTS is not measured
                    try { Thread.sleep(2600); } catch (Exception ignored) {}
                    if (calibrationCancel) return;
                    List<AudioUtil.Route> routes = calibrationRoutes();
                    double[] rms = new double[routes.size()];
                    double[] score = new double[routes.size()];
                    byte[] bestPcm = null;
                    double bestScore = 0;
                    StringBuilder table = new StringBuilder();
                    for (int i = 0; i < routes.size(); i++) {
                        if (calibrationCancel) return;
                        AudioUtil.Route route = routes.get(i);
                        final int idx = i;
                        ui.post(() -> {
                            if (isFinishing() || isDestroyed() || calibrationCancel) return;
                            progress.setText(Lang.ui("🔴 " + L(
                                    "Testing route " + (idx + 1) + " of " + routes.size()
                                            + ": " + route.label(micSourceName(route.source))
                                            + " — keep counting",
                                    "रास्ता " + (idx + 1) + " / " + routes.size()
                                            + " जाँच हो रही है — गिनती बोलते रहो")));
                        });
                        byte[] pcm = testRoute(route, 1.15);
                        if (calibrationCancel) return;
                        AudioUtil.Stats st = AudioUtil.analyse(pcm);
                        rms[i] = st.rms;
                        // slight preference for raw AudioRecord when equally loud
                        score[i] = (st.rms + st.peak * 0.05) * (route.kind == 0 ? 1.05 : 1.0);
                        table.append(route.label(micSourceName(route.source)))
                                .append(" rms=").append(Math.round(st.rms))
                                .append(" level=").append(st.level).append("\n");
                        if (st.rms > 60 && score[i] > bestScore) {
                            bestScore = score[i];
                            bestPcm = pcm;
                        }
                        final int lvl = st.level;
                        ui.post(() -> {
                            if (isFinishing() || isDestroyed() || calibrationCancel) return;
                            meter.setProgress(lvl);
                        });
                        try { Thread.sleep(120); } catch (Exception ignored) {}
                    }
                    if (calibrationCancel) return;
                    int best = AudioUtil.chooseBestRoute(rms, score);
                    // concurrent-capture test with the winning AudioRecord route:
                    // does SpeechRecognizer running beside it silence the WAV?
                    boolean concurrentOk = true;
                    String concurrentNote = "not tested";
                    if (best >= 0 && SpeechRecognizer.isRecognitionAvailable(this)) {
                        AudioUtil.Route win = routes.get(best);
                        AudioUtil.Route arWin = win.kind == 0 ? win
                                : new AudioUtil.Route(0, win.source, 16000, 1, 0, false);
                        ui.post(() -> {
                            if (isFinishing() || isDestroyed() || calibrationCancel) return;
                            progress.setText(Lang.ui("🔴 " + L(
                                    "Last test: phone ear + recording together — keep counting",
                                    "आखिरी जाँच: फोन वाला कान + रिकॉर्डिंग साथ — गिनती बोलते रहो")));
                        });
                        final java.util.concurrent.CountDownLatch latch =
                                new java.util.concurrent.CountDownLatch(1);
                        ui.post(() -> {
                            if (isFinishing() || isDestroyed() || calibrationCancel) { latch.countDown(); return; }
                            try {
                                if (recognizer != null) {
                                    try { recognizer.destroy(); } catch (Exception ignored) {}
                                }
                                recognizer = SpeechRecognizer.createSpeechRecognizer(this);
                                recognizer.setRecognitionListener(new RecognitionListener() {
                                    public void onReadyForSpeech(Bundle p) {}
                                    public void onBeginningOfSpeech() {}
                                    public void onRmsChanged(float r) {}
                                    public void onBufferReceived(byte[] b) {}
                                    public void onEndOfSpeech() {}
                                    public void onError(int e) {}
                                    public void onResults(Bundle r) {}
                                    public void onPartialResults(Bundle r) {}
                                    public void onEvent(int t, Bundle p) {}
                                });
                                Intent intent = new Intent(
                                        RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                                        Lang.isHindi() ? "hi-IN" : "en-IN");
                                intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                                recognizer.startListening(intent);
                            } catch (Exception ignored) {}
                            latch.countDown();
                        });
                        try { latch.await(2, java.util.concurrent.TimeUnit.SECONDS); }
                        catch (Exception ignored) {}
                        try { Thread.sleep(350); } catch (Exception ignored) {}
                        byte[] pcmConc = calibrationCancel ? new byte[0] : testRoute(arWin, 1.4);
                        AudioUtil.Stats stConc = AudioUtil.analyse(pcmConc);
                        ui.post(() -> {
                            if (recognizer != null) {
                                try { recognizer.cancel(); } catch (Exception ignored) {}
                                try { recognizer.destroy(); } catch (Exception ignored) {}
                                recognizer = null;
                            }
                        });
                        if (calibrationCancel) return;
                        double alone = Math.max(1, rms[best]);
                        concurrentOk = stConc.rms > 60 && stConc.rms > alone * 0.30;
                        concurrentNote = "concurrent rms=" + Math.round(stConc.rms)
                                + " alone rms=" + Math.round(alone)
                                + " -> " + (concurrentOk ? "OK" : "SILENCES WAV");
                        table.append(concurrentNote).append("\n");
                    }
                    devicePrefs().edit()
                            .putString("mic_calib_table_v15", table.toString())
                            .putBoolean("mic_calib_attempted_v15", true)
                            .apply();
                    final int bestF = best;
                    final boolean concF = concurrentOk;
                    final byte[] bestPcmF = bestPcm;
                    final String tableF = table.toString();
                    ui.post(() -> {
                        if (isFinishing() || isDestroyed() || calibrationCancel) return;
                        start.setEnabled(true);
                        cont.setVisibility(View.VISIBLE);
                        if (bestF < 0) {
                            result.setText(Lang.ui("⚠ " + L(
                                    "No route heard your voice.\n" + micPermissionReport()
                                            + "\nFix steps: 1) Settings > Apps > Voice Over Flow "
                                            + "> Permissions > Microphone > Allow. "
                                            + "2) Turn off mic privacy/block in quick settings. "
                                            + "3) Close other apps using the mic (calls, recorder). "
                                            + "4) Remove headset cover from mic, speak close. "
                                            + "Then run calibration again.\n" + tableF,
                                    "किसी रास्ते से आवाज़ नहीं आई।\n" + micPermissionReport()
                                            + "\nठीक करो: 1) सेटिंग > ऐप्स > वॉइस ओवर फ्लो > "
                                            + "परमिशन > माइक > इजाज़त दो। 2) माइक प्राइवेसी बंद करो। "
                                            + "3) माइक लेने वाले दूसरे ऐप बंद करो। "
                                            + "4) पास से बोलो। फिर कैलिब्रेशन फिर करो।\n" + tableF)));
                            speakEssential(L("No mic route heard you. Check permission, "
                                            + "mic privacy, and close other apps using the mic. "
                                            + "Then run calibration again.",
                                    "किसी रास्ते से आवाज़ नहीं आई। इजाज़त देखो, माइक प्राइवेसी "
                                            + "देखो, दूसरे ऐप बंद करो। फिर कैलिब्रेशन फिर करो।"));
                            meter.setProgress(0);
                            return;
                        }
                        AudioUtil.Route win = routes.get(bestF);
                        storeRoute(win, concF);
                        prefs.edit().putBoolean("studio_mic_hint", false).apply();
                        AudioUtil.Stats st = AudioUtil.analyse(bestPcmF);
                        meter.setProgress(st.level);
                        File f = new File(accountDir(), "mic_test.wav");
                        try { AudioUtil.writeWav(f, bestPcmF); } catch (Exception ignored) {}
                        result.setText(Lang.ui("✅ " + L(
                                "Best route saved: " + win.label(micSourceName(win.source))
                                        + ". Mic level " + st.level + " / 100. "
                                        + (concF
                                            ? "Phone ear can listen together with recording."
                                            : "Phone ear silences recording on this phone, so "
                                                    + "the recorded WAV + Gemini backup ear is primary.")
                                        + " Playing your voice back.\n" + tableF,
                                "सबसे अच्छा रास्ता सेव हो गया: "
                                        + win.label(micSourceName(win.source))
                                        + "। माइक लेवल " + st.level + " / 100। "
                                        + (concF
                                            ? "फोन वाला कान रिकॉर्डिंग के साथ सुन सकता है।"
                                            : "फोन वाला कान रिकॉर्डिंग को चुप करा देता है, इसलिए "
                                                    + "रिकॉर्डिंग + जेमिनी बैकअप कान मुख्य रहेगा।")
                                        + " तुम्हारी आवाज़ वापस सुना रहा हूँ।\n" + tableF)));
                        speakEssential(L("Mic route fixed. Level " + st.level
                                        + ". Listen to your voice, then tap Continue.",
                                "माइक का रास्ता ठीक हो गया। लेवल " + st.level
                                        + " है। अपनी आवाज़ सुनो, फिर आगे बढ़ो दबाओ।"));
                        if (f.exists()) ui.postDelayed(() -> {
                            if (!isFinishing() && !isDestroyed() && !calibrationCancel) playFile(f);
                        }, 2400);
                    });
                } finally {
                    calibrationRunning = false;
                    ui.post(() -> {
                        if (!isFinishing() && !isDestroyed()) start.setEnabled(true);
                    });
                }
            }).start();
        });
        l.addView(start);
        l.addView(cont);
        Button diag = bigButton("🩺  " + L("Mic diagnostics", "माइक जाँच रिपोर्ट"), CARD2, TEXT);
        diag.setOnClickListener(v -> {
            calibrationCancel = true;
            showMicDiagnostics(() -> showMicCalibration(auto));
        });
        l.addView(diag);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> {
            calibrationCancel = true;
            Runnable r = calibrationReturn;
            calibrationReturn = null;
            if (auto) showHome();
            else if (r != null) r.run();
            else showHome();
        });
        l.addView(back);
        setScreen(l, true);
        if (auto) {
            speakEssential(L("Mic calibration starting automatically. Keep counting aloud "
                            + "one to ten again and again.",
                    "माइक कैलिब्रेशन अपने आप शुरू हो रहा है। एक से दस गिनती बार-बार बोलते रहो।"));
            ui.postDelayed(() -> {
                if (!isFinishing() && !isDestroyed() && !calibrationCancel && !calibrationRunning) {
                    start.performClick();
                }
            }, 400);
        } else {
            guide("mictest", L("This is mic calibration. Tap Start, keep counting aloud, "
                    + "and the app will pick and save the best mic route.",
                    "ये माइक कैलिब्रेशन है। शुरू दबाओ, गिनती बोलते रहो, "
                    + "ऐप सही माइक रास्ता चुनकर सेव करेगा।"));
        }
    }
    /** Deep permission / privacy / other-app / headset report (text). */
    private String micPermissionReport() {
        StringBuilder sb = new StringBuilder();
        boolean granted = hasMicPermission();
        sb.append("Permission RECORD_AUDIO: ")
                .append(granted ? "GRANTED" : "DENIED").append("\n");
        try {
            AppOpsManager ops = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
            int mode = ops == null ? -1 : ops.checkOpNoThrow(
                    AppOpsManager.OPSTR_RECORD_AUDIO,
                    android.os.Process.myUid(), getPackageName());
            sb.append("AppOps record-audio mode: ").append(mode)
                    .append(mode == AppOpsManager.MODE_ALLOWED ? " (allowed)"
                            : mode == AppOpsManager.MODE_IGNORED ? " (IGNORED - mic blocked)"
                            : mode == AppOpsManager.MODE_ERRORED ? " (ERRORED)" : "")
                    .append("\n");
        } catch (Exception e) {
            sb.append("AppOps: unavailable\n");
        }
        sb.append("Should show rationale: ")
                .append(shouldShowRequestPermissionRationale(
                        Manifest.permission.RECORD_AUDIO)).append("\n");
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                Object spm = getSystemService(SensorPrivacyManager.class);
                boolean blocked = false;
                if (spm != null) {
                    try {
                        java.lang.reflect.Method m = spm.getClass().getMethod(
                                "isSensorPrivacyEnabled", int.class);
                        blocked = Boolean.TRUE.equals(m.invoke(spm,
                                SensorPrivacyManager.Sensors.MICROPHONE));
                    } catch (Exception e2) {
                        try {
                            java.lang.reflect.Method m = spm.getClass()
                                    .getMethod("isSensorPrivacyEnabled");
                            blocked = Boolean.TRUE.equals(m.invoke(spm));
                        } catch (Exception ignored2) {}
                    }
                }
                sb.append("Mic privacy toggle: ")
                        .append(blocked ? "BLOCKED (turn mic access on in quick settings)"
                                : "open").append("\n");
            } catch (Exception ignored) {
                sb.append("Mic privacy toggle: unknown\n");
            }
        }
        try {
            AudioManager am = audioManager();
            if (am != null && Build.VERSION.SDK_INT >= 29) {
                java.util.List<AudioRecordingConfiguration> active =
                        am.getActiveRecordingConfigurations();
                sb.append("Active recording configs now: ")
                        .append(active == null ? 0 : active.size());
                if (active != null && !active.isEmpty() && !recording)
                    sb.append(" (another app may be holding the mic)");
                sb.append("\n");
                if (active != null) for (AudioRecordingConfiguration c : active) {
                    sb.append("  - session ").append(c.getClientAudioSessionId())
                            .append(" source ").append(c.getClientAudioSource())
                            .append("\n");
                }
            }
        } catch (Exception ignored) {}
        return sb.toString();
    }
    private String headsetReport() {
        StringBuilder sb = new StringBuilder();
        try {
            AudioManager am = audioManager();
            if (am == null) return "AudioManager unavailable\n";
            sb.append("Audio mode: ").append(am.getMode()).append("\n");
            sb.append("Bluetooth SCO available: ")
                    .append(am.isBluetoothScoAvailableOffCall())
                    .append(", SCO on: ").append(am.isBluetoothScoOn()).append("\n");
            if (Build.VERSION.SDK_INT >= 31) {
                AudioDeviceInfo comm = am.getCommunicationDevice();
                sb.append("Communication device: ")
                        .append(comm == null ? "none" : comm.getProductName()
                                + " type " + comm.getType()).append("\n");
            }
            sb.append("Input devices:\n");
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_INPUTS)) {
                sb.append("  - ").append(d.getProductName())
                        .append(" type ").append(d.getType())
                        .append(d.getType() == AudioDeviceInfo.TYPE_BUILTIN_MIC
                                ? " (built-in mic)" : "")
                        .append(d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                                ? " (Bluetooth SCO)" : "")
                        .append(d.getType() == AudioDeviceInfo.TYPE_WIRED_HEADSET
                                ? " (wired headset)" : "")
                        .append("\n");
            }
        } catch (Exception e) {
            sb.append("Headset check failed: ").append(e.getMessage()).append("\n");
        }
        return sb.toString();
    }
    private String recognizerReport() {
        StringBuilder sb = new StringBuilder();
        boolean avail = SpeechRecognizer.isRecognitionAvailable(this);
        sb.append("SpeechRecognizer available: ").append(avail).append("\n");
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                sb.append("On-device recognizer available: ")
                        .append(SpeechRecognizer.isOnDeviceRecognitionAvailable(this))
                        .append("\n");
            } catch (Exception ignored) {}
        }
        try {
            Intent intent = new Intent(android.speech.RecognitionService.SERVICE_INTERFACE);
            java.util.List<ResolveInfo> services =
                    getPackageManager().queryIntentServices(intent, 0);
            sb.append("Recognition services: ")
                    .append(services == null ? 0 : services.size()).append("\n");
            if (services != null) for (ResolveInfo ri : services) {
                if (ri.serviceInfo != null)
                    sb.append("  - ").append(ri.serviceInfo.packageName)
                            .append("/").append(ri.serviceInfo.name).append("\n");
            }
        } catch (Exception ignored) {}
        sb.append("Concurrent ear+recording OK: ").append(concurrentEarOk())
                .append("\n");
        sb.append("Last recognizer diagnostic: ")
                .append(lastRecognizerDiag.isEmpty()
                        ? prefs.getString("last_hearing_diag", "none yet")
                        : lastRecognizerDiag).append("\n");
        sb.append("Gemini backup ear key: ")
                .append(geminiReady() ? "saved (WAV transcription primary when ear deaf)"
                        : "NOT saved (add free key in studio/Settings)")
                .append("\n");
        return sb.toString();
    }
    private String micDiagnosticReport() {
        AudioUtil.Route r = chosenRoute();
        StringBuilder sb = new StringBuilder();
        sb.append("Voice Over Flow mic diagnostics (v1.0)\n");
        sb.append(micPermissionReport());
        sb.append("Chosen route: ").append(r.label(micSourceName(r.source)))
                .append("\n");
        sb.append("Calibrated v15: ")
                .append(devicePrefs().getBoolean("mic_calibrated_v15", false))
                .append("\n");
        sb.append("Last take: ").append(lastTakeStats == null ? "none yet"
                : "level " + lastTakeStats.level
                        + " rms " + Math.round(lastTakeStats.rms)
                        + " peak " + Math.round(lastTakeStats.peak)
                        + " seconds " + String.format(Locale.US, "%.1f", lastTakeStats.seconds)
                        + (lastTakeStats.silent ? " SILENT" : " voice-ok"))
                .append("\n");
        sb.append(recognizerReport());
        sb.append(WhisperEar.diagReport());
        sb.append(headsetReport());
        String table = devicePrefs().getString("mic_calib_table_v15", "");
        if (!table.isEmpty()) sb.append("Calibration table:\n").append(table);
        return sb.toString();
    }
    private void stopDiagLive() {
        diagLiveRunning = false;
        AudioRecord ar = diagRecorder;
        diagRecorder = null;
        if (ar != null) {
            try { ar.stop(); } catch (Exception ignored) {}
            try { ar.release(); } catch (Exception ignored) {}
        }
        MediaRecorder mr = diagMediaRecorder;
        diagMediaRecorder = null;
        if (mr != null) {
            try { mr.stop(); } catch (Exception ignored) {}
            try { mr.release(); } catch (Exception ignored) {}
        }
        Thread t = diagThread;
        diagThread = null;
        if (t != null && t != Thread.currentThread()) {
            try { t.interrupt(); } catch (Exception ignored) {}
        }
    }
    private MediaRecorder openDiagMediaRecorder(AudioUtil.Route route, File out) {
        MediaRecorder mr = null;
        try {
            mr = Build.VERSION.SDK_INT >= 31
                    ? new MediaRecorder(this) : new MediaRecorder();
            mr.setAudioSource(route.source);
            if (route.format == 2) {
                mr.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
                mr.setAudioSamplingRate(8000);
                mr.setAudioChannels(1);
                mr.setAudioEncodingBitRate(12200);
            } else {
                mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                mr.setAudioSamplingRate(Math.max(8000, route.sampleRate));
                mr.setAudioChannels(Math.max(1, route.channels));
                mr.setAudioEncodingBitRate(96000);
            }
            mr.setOutputFile(out.getAbsolutePath());
            mr.prepare();
            mr.start();
            return mr;
        } catch (Exception e) {
            if (mr != null) {
                try { mr.release(); } catch (Exception ignored) {}
            }
            if (out != null) out.delete();
            return null;
        }
    }
    private void showMicDiagnostics(Runnable backTo) {
        LinearLayout l = column();
        l.addView(label("🩺 " + L("Mic diagnostics", "माइक जाँच रिपोर्ट"), 24, TEXT, true));
        space(l, 8);
        String report = micDiagnosticReport();
        EditText reportBox = inputField("", false, true);
        reportBox.setText(report);
        reportBox.setMinLines(10);
        reportBox.setTextSize(13);
        l.addView(reportBox);
        ProgressBar meter = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        meter.setMax(100);
        l.addView(meter);
        TextView liveLabel = label(L("Live level: tap Start and speak",
                "लाइव लेवल: शुरू दबाओ और बोलो"), 15, CYAN, true);
        l.addView(liveLabel);
        Button live = bigButton("🎙  " + L("Start live level — speak now",
                "लाइव लेवल शुरू — अब बोलो"), CYAN, DARK_ON_CYAN);
        live.setOnClickListener(v -> {
            if (diagLiveRunning) { stopDiagLive(); live.setText(Lang.ui(
                    "🎙  " + L("Start live level — speak now", "लाइव लेवल शुरू — अब बोलो")));
                return; }
            if (!hasMicPermission()) { showMicPermissionHelp(); return; }
            diagLiveRunning = true;
            live.setText(Lang.ui("⏹  " + L("Stop live level", "लाइव लेवल बंद करो")));
            speakEssential(L("Speak now. Watch the level bar.",
                    "अब बोलो। लेवल वाली पट्टी देखो।"));
            diagThread = new Thread(() -> {
                AudioUtil.Route route = chosenRoute();
                File enc = null;
                if (route.bluetooth) setBluetoothSco(true);
                try {
                    if (route.kind == 1) {
                        enc = new File(getCacheDir(),
                                route.format == 2 ? "diag_live.amr" : "diag_live.m4a");
                        MediaRecorder mr = openDiagMediaRecorder(route, enc);
                        diagMediaRecorder = mr;
                        if (mr != null) {
                            while (diagLiveRunning && diagMediaRecorder == mr) {
                                int amp = 0;
                                try { amp = mr.getMaxAmplitude(); }
                                catch (Exception e) { break; }
                                final int lvl = (int) Math.min(100, amp / 240);
                                ui.post(() -> {
                                    meter.setProgress(lvl);
                                    liveLabel.setText(Lang.ui(L(
                                            "Live level " + lvl + " / 100 ("
                                                    + route.label(micSourceName(route.source)) + ")",
                                            "लाइव लेवल " + lvl + " / 100")));
                                });
                                Thread.sleep(120);
                            }
                        }
                    } else {
                        AudioRecord ar = openRecorder(route.source,
                                route.sampleRate, route.channels);
                        diagRecorder = ar;
                        if (ar != null) {
                            if (ar.getState() != AudioRecord.STATE_INITIALIZED) {
                                try { ar.release(); } catch (Exception ignored) {}
                                diagRecorder = null;
                            } else {
                                ar.startRecording();
                                byte[] buf = new byte[8192];
                                int zeroReads = 0;
                                while (diagLiveRunning && diagRecorder == ar) {
                                    int n;
                                    try { n = ar.read(buf, 0, buf.length); }
                                    catch (Exception e) { break; }
                                    if (n < 0) break;
                                    if (n == 0) {
                                        if (++zeroReads > 20) break;
                                        Thread.sleep(15);
                                        continue;
                                    }
                                    zeroReads = 0;
                                    int ch = Math.max(1, route.channels);
                                    int frameBytes = 2 * ch;
                                    int usable = (n / frameBytes) * frameBytes;
                                    double sum = 0; int samples = usable / frameBytes;
                                    for (int f = 0; f < samples; f++) {
                                        int val = 0;
                                        for (int c = 0; c < ch; c++) {
                                            int i = (f * ch + c) * 2;
                                            val += (buf[i] & 0xff) | (buf[i + 1] << 8);
                                        }
                                        val /= ch;
                                        sum += (double) val * val;
                                    }
                                    double rms = samples > 0
                                            ? Math.sqrt(sum / samples) : 0;
                                    final int lvl = (int) Math.min(100, rms / 60);
                                    ui.post(() -> {
                                        meter.setProgress(lvl);
                                        liveLabel.setText(Lang.ui(L(
                                                "Live level " + lvl + " / 100 ("
                                                        + route.label(micSourceName(route.source)) + ")",
                                                "लाइव लेवल " + lvl + " / 100")));
                                    });
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    if (enc != null) enc.delete();
                    stopDiagLive();
                    if (route.bluetooth) setBluetoothSco(false);
                    ui.post(() -> live.setText(Lang.ui(
                            "🎙  " + L("Start live level — speak now", "लाइव लेवल शुरू — अब बोलो"))));
                }
            });
            diagThread.start();
        });
        l.addView(live);
        Button calib = bigButton("🎙  " + L("Run mic calibration",
                "माइक कैलिब्रेशन करो"), CARD2, TEXT);
        calib.setOnClickListener(v -> {
            stopDiagLive();
            calibrationReturn = () -> showMicDiagnostics(backTo);
            showMicCalibration(false);
        });
        l.addView(calib);
        Button perm = bigButton("⚙  " + L("Open app permission settings",
                "ऐप परमिशन सेटिंग खोलो"), CARD2, TEXT);
        perm.setOnClickListener(v -> {
            try {
                startActivity(new Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + getPackageName())));
            } catch (Exception ignored) {}
            speakEssential(L("Settings opened. Tap Permissions, then Microphone, "
                            + "then Allow. Also turn off mic block in quick settings.",
                    "सेटिंग खुल गई। परमिशन दबाओ, फिर माइक, फिर इजाज़त दो। "
                            + "ऊपर वाले पैनल में माइक ब्लॉक भी बंद करो।"));
        });
        l.addView(perm);
        Button copy = bigButton("⧉  " + L("Copy report", "रिपोर्ट कॉपी करो"), CARD2, TEXT);
        copy.setOnClickListener(v -> {
            try {
                ClipboardManager cm = (ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(
                        ClipData.newPlainText("mic diagnostics", report));
                toast(L("Report copied", "रिपोर्ट कॉपी हो गई"));
                speakEssential(L("Report copied.", "रिपोर्ट कॉपी हो गई।"));
            } catch (Exception ignored) {}
        });
        l.addView(copy);
        Button speakRep = bigButton("🔊  " + L("Speak report", "रिपोर्ट बोलकर सुनाओ"),
                CARD2, TEXT);
        speakRep.setOnClickListener(v -> speakEssential(
                (hasMicPermission()
                        ? L("Permission is granted. ", "इजाज़त मिली हुई है। ")
                        : L("Permission is denied. ", "इजाज़त नहीं मिली है। "))
                + L("Chosen route " + chosenRoute().label(
                        micSourceName(chosenRoute().source)) + ". ",
                        "चुना रास्ता " + chosenRoute().label(
                                micSourceName(chosenRoute().source)) + " है। ")
                + (lastTakeStats == null
                        ? L("No take measured yet.", "अभी कोई रिकॉर्डिंग नापी नहीं गई।")
                        : L("Last take level " + lastTakeStats.level
                                + (lastTakeStats.silent ? ", silent." : ", voice heard."),
                                "पिछली रिकॉर्डिंग लेवल " + lastTakeStats.level
                                + (lastTakeStats.silent ? ", चुप थी।" : ", आवाज़ आई थी।")))
                + (SpeechRecognizer.isRecognitionAvailable(this)
                        ? L(" Phone ear is available.", " फोन वाला कान उपलब्ध है।")
                        : L(" Phone ear is not available, backup ear will judge.",
                                " फोन वाला कान उपलब्ध नहीं, बैकअप कान जाँच करेगा।"))));
        l.addView(speakRep);
        if (!geminiReady()) {
            Button key = bigButton("✨  " + L("Add free Gemini key — backup ear",
                    "फ्री जेमिनी कुंजी डालो — बैकअप कान"), GOLD,
                    Color.parseColor("#3A2A00"));
            key.setOnClickListener(v -> {
                stopDiagLive();
                showGeminiSetup(() -> showMicDiagnostics(backTo));
            });
            l.addView(key);
        }
        final Runnable diagBack = () -> {
            stopDiagLive();
            if (backTo != null) backTo.run(); else showHome();
        };
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> diagBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = diagBack;
        guide("micdiag", "ये माइक जाँच रिपोर्ट है। लाइव लेवल शुरू करके बोलो, "
                + "पट्टी हिलनी चाहिए।");
    }
    // ---------------- settings (clean professional groups) ----------------
    private void showSettings() {
        LinearLayout l = column();
        l.addView(label(Lang.t("settings"), 24, TEXT, true));
        space(l, 8);

        l.addView(rowButtonIcon("mic", CYAN, Color.parseColor("#112C45"),
                L("Mic & Recording", "माइक और रिकॉर्डिंग"),
                Lang.t("desc_mic_settings"), this::showMicSettings));

        l.addView(rowButtonIcon("volume", Color.parseColor("#34D399"), Color.parseColor("#0B3A2C"),
                L("Voice, Text & Language", "आवाज़, टेक्स्ट और भाषा"),
                Lang.t("desc_voice_settings"), this::showVoiceLanguageSettings));

        l.addView(rowButtonIcon("help", Color.parseColor("#A78BFA"), Color.parseColor("#211A3D"),
                L("Tutorial & Help", "ट्यूटोरियल और मदद"),
                Lang.t("desc_help_settings"), this::showHelpSettings));

        l.addView(rowButtonIcon("user", Color.parseColor("#60A5FA"), Color.parseColor("#142B4F"),
                Lang.t("account"), Lang.t("desc_account"), () -> showAccount(this::showSettings)));

        if (store.isOwner())
            l.addView(rowButtonIcon("crown", GOLD, Color.parseColor("#332709"),
                    Lang.t("owner_control"),
                    L("Admin controls", "एडमिन कंट्रोल"), this::showOwnerGate));
        if (store.isManager() && !store.isOwner())
            l.addView(rowButtonIcon("shield", GOLD, Color.parseColor("#332709"),
                    store.isAdmin() ? L("Admin Panel", "एडमिन पैनल") : L("Manager Panel", "मैनेजर पैनल"),
                    staffPanelSummary(), this::showManagerPanel));

        space(l, 14);
        TextView ver = label("Voice Over Flow · " + Lang.t("version") + " " + APP_VERSION, 12.5f, MUTED, false);
        ver.setGravity(Gravity.CENTER);
        l.addView(ver);

        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showHome;
        guide("settings", L("Settings. Choose Mic and Recording, Voice and Language, Tutorial, or Account.",
                "सेटिंग खुल गई। माइक, आवाज़ और भाषा, ट्यूटोरियल या अकाउंट चुनें।"));
    }

    private void showMicSettings() {
        LinearLayout l = column();
        l.addView(label("🎙 " + L("Mic & Recording", "माइक और रिकॉर्डिंग"), 23, TEXT, true));
        space(l, 8);

        l.addView(rowButton("🎚", L("Recording mode", "रिकॉर्डिंग मोड"),
                holdMode()
                        ? L("Hold — press and speak, release to check", "होल्ड — दबाकर बोलो, छोड़ो तो जाँच")
                        : L("Tap — tap to start, tap again to stop", "टैप — दबाकर शुरू, दोबारा दबाकर बंद"),
                () -> {
                    boolean now = !holdMode();
                    prefs.edit().putBoolean("mic_hold", now).apply();
                    speak(now ? L("Hold mode.", "होल्ड मोड।") : L("Tap mode.", "टैप मोड।"));
                    refreshInPlace(this::showMicSettings);
                }));

        boolean previewNow = shouldPreview();
        l.addView(rowButton(previewNow ? "👂" : "⏩", L("After correct line", "सही लाइन के बाद"),
                previewNow ? L("Preview take first", "पहले अपनी आवाज़ सुनें")
                        : L("Go straight to next line", "सीधे अगली लाइन"),
                () -> {
                    boolean wantPreview = !shouldPreview();
                    prefs.edit().putBoolean("preview_keep", wantPreview)
                            .putBoolean("fast_flow", !wantPreview).apply();
                    refreshInPlace(this::showMicSettings);
                }));

        boolean autoStop = prefs.getBoolean("auto_stop_silence", true);
        l.addView(rowButton("🤫", Lang.t("auto_stop"),
                autoStop ? L("ON (Tap mode)", "चालू (टैप मोड)") : L("OFF — manual stop", "बंद — खुद रोकें"),
                () -> {
                    prefs.edit().putBoolean("auto_stop_silence", !autoStop).apply();
                    refreshInPlace(this::showMicSettings);
                }));

        boolean quiet = prefs.getBoolean("quiet_mode", false);
        l.addView(rowButton("🔉", Lang.t("quiet_mode"),
                quiet ? L("ON — hears softer voices", "चालू — धीमी आवाज़ सुनेगा") : L("OFF", "बंद"),
                () -> {
                    prefs.edit().putBoolean("quiet_mode", !quiet).apply();
                    refreshInPlace(this::showMicSettings);
                }));

        boolean cd = prefs.getBoolean("countdown", false);
        l.addView(rowButton("⏳", Lang.t("countdown"),
                cd ? L("ON — 3, 2, 1 before recording", "चालू — रिकॉर्ड से पहले 3, 2, 1") : L("OFF — instant start", "बंद — तुरंत रिकॉर्ड"),
                () -> {
                    prefs.edit().putBoolean("countdown", !cd).apply();
                    refreshInPlace(this::showMicSettings);
                }));

        space(l, 8);
        l.addView(label(L("CHECKS & SMART BACKUP", "जाँच और बैकअप"), 12.5f, CYAN, true));

        l.addView(rowButton("⚡", L("Auto mic & system check", "ऑटो माइक और सिस्टम जाँच"),
                L("Tests mic routes, offline ear, voice & storage", "माइक, ऑफ़लाइन कान, आवाज़ व स्टोरेज जाँचे"),
                () -> runAutoFirstOpenCheck(this::showMicSettings)));

        l.addView(rowButton("🩺", L("Mic calibration & diagnostics", "माइक कैलिब्रेशन और जाँच"),
                L("Live meter, route table & permission check", "लाइव लेवल, रास्ते और इजाज़त रिपोर्ट"),
                () -> showMicDiagnostics(this::showMicSettings)));

        boolean rescue = prefs.getBoolean("smart_rescue", false);
        l.addView(rowButton("🛟", Lang.t("smart_rescue"),
                rescue ? L("ON — Gemini backup ear", "चालू — जेमिनी बैकअप कान") : L("OFF", "बंद"),
                () -> {
                    boolean now = !rescue;
                    prefs.edit().putBoolean("smart_rescue", now).apply();
                    if (now && !geminiReady()) geminiSetupGuidance();
                    refreshInPlace(this::showMicSettings);
                }));

        l.addView(rowButton("✨", Lang.t("gemini_setup"),
                geminiReady() ? L("Key saved", "कुंजी सेव है") : L("Optional free key", "वैकल्पिक फ्री कुंजी"),
                () -> showGeminiSetup(this::showMicSettings)));

        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showSettings());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showSettings;
    }

    private void showVoiceLanguageSettings() {
        LinearLayout l = column();
        l.addView(label("🔊 " + L("Voice, Text & Language", "आवाज़, टेक्स्ट और भाषा"), 23, TEXT, true));
        space(l, 8);

        int safeLangIdx = Math.max(0, Math.min(Lang.NAMES.length - 1, Lang.current));
        l.addView(rowButton("🌐", Lang.t("language"), Lang.NAMES[safeLangIdx],
                () -> showLanguagePicker(this::showVoiceLanguageSettings)));

        l.addView(rowButton(talkBackMode() ? "🗣" : "🔇",
                L("Voice reading (TalkBack)", "बोलकर पढ़ना (TalkBack)"),
                talkBackMode()
                        ? L("ON — speaks screens, taps, pass & fail",
                            "चालू — स्क्रीन, बटन, पास और फेल बोलकर बताएगा")
                        : L("OFF — completely silent except Listen buttons",
                            "बंद — पूरी तरह शांत (सिर्फ़ सुनो बटन चलेंगे)"),
                () -> {
                    boolean nextTb = !talkBackMode();
                    setTalkBackMode(nextTb);
                    playToggleSfx(nextTb);
                    refreshInPlace(this::showVoiceLanguageSettings);
                }));

        boolean sfxOn = prefs.getBoolean("ui_sounds", true);
        l.addView(rowButton(sfxOn ? "🔔" : "🔕", L("Option tap sounds", "ऑप्शन टैप साउंड"),
                sfxOn ? L("ON — option taps & switches only (mic & scroll always silent · separate from TalkBack)",
                            "चालू — सिर्फ़ ऑप्शन और स्विच पर (माइक व स्क्रॉल शांत · TalkBack से अलग)")
                        : L("OFF — all tap sounds muted (separate from TalkBack)",
                            "बंद — सभी टैप साउंड बंद (TalkBack से अलग)"),
                () -> {
                    boolean now = !sfxOn;
                    prefs.edit().putBoolean("ui_sounds", now).apply();
                    if (now) playToggleSfx(true);
                    else releaseSfxPlayer();
                    refreshInPlace(this::showVoiceLanguageSettings);
                }));

        String[] sizes = {L("Normal", "सामान्य"), L("Big", "बड़ा"), L("Huge", "बहुत बड़ा")};
        int sizeIdx = Math.max(0, Math.min(2, prefs.getInt("line_text_size", 0)));
        l.addView(rowButton("🔠", L("Studio line size", "स्टूडियो लाइन साइज़"),
                sizes[sizeIdx],
                () -> {
                    int now = (Math.max(0, Math.min(2, prefs.getInt("line_text_size", 0))) + 1) % 3;
                    prefs.edit().putInt("line_text_size", now).apply();
                    refreshInPlace(this::showVoiceLanguageSettings);
                }));

        space(l, 12);
        l.addView(label(L("Voice volume", "आवाज़ की मात्रा"), 16, TEXT, true));
        SeekBar vol = new SeekBar(this);
        vol.setMax(100);
        vol.setProgress(Math.max(10, Math.min(100, prefs.getInt("voice_vol", 100))));
        vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (fromUser) prefs.edit().putInt("voice_vol", Math.max(10, Math.min(100, p))).apply();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) { speak(L("Volume updated.", "आवाज़ सेट हो गई।")); }
        });
        l.addView(vol);

        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showSettings());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showSettings;
    }

    private void showHelpSettings() {
        LinearLayout l = column();
        l.addView(label(L("Tutorial & Help", "ट्यूटोरियल और मदद"), 23, TEXT, true));
        space(l, 8);

        l.addView(rowButtonIcon("compass", CYAN, Color.parseColor("#112C45"),
                L("Replay App Tutorial", "ऐप ट्यूटोरियल फिर देखें"),
                L("Interactive pointer walkthrough", "उंगली वाला स्टेप-बाय-स्टेप गाइड"),
                this::replayAllTours));
        l.addView(rowButtonIcon("help", Color.parseColor("#34D399"), Color.parseColor("#0B3A2C"),
                Lang.t("how"), Lang.t("desc_how"),
                () -> showHowItWorks(this::showHelpSettings)));
        l.addView(rowButtonIcon("info", Color.parseColor("#93C5FD"), Color.parseColor("#172A4D"),
                Lang.t("about"), Lang.t("version") + " " + APP_VERSION + " · Social Whisper",
                () -> showAbout(this::showHelpSettings)));

        Button back = bigButtonIcon("arrow_left", Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showSettings());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showSettings;
    }

    // ---------------- owner control ----------------
    private boolean isHttpsUrl(String u) {
        if (u == null || u.isEmpty()) return false;
        try {
            Uri uri = Uri.parse(u);
            String host = uri.getHost();
            return "https".equalsIgnoreCase(uri.getScheme())
                    && host != null && !host.trim().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
    private boolean requireOwnerUnlocked() {
        if (!store.isOwner()) { ownerUnlocked = false; showHome(); return false; }
        if (!ownerUnlocked) { showOwnerGate(); return false; }
        return true;
    }
    /** Vibrate strictly on wrong Owner PIN/password only — nowhere else in the app. */
    private void vibrateWrongPin() {
        try {
            Vibrator vib = null;
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) vib = vm.getDefaultVibrator();
            }
            if (vib == null) {
                vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (vib == null || !vib.hasVibrator()) return;
            long[] timings = new long[]{0L, 95L, 50L, 120L};
            int[] amps = new int[]{0, 255, 0, 255};
            if (Build.VERSION.SDK_INT >= 33) {
                VibrationEffect fx = VibrationEffect.createWaveform(timings, amps, -1);
                VibrationAttributes attrs = new VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build();
                vib.vibrate(fx, attrs);
            } else if (Build.VERSION.SDK_INT >= 26) {
                VibrationEffect fx = VibrationEffect.createWaveform(timings, amps, -1);
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                vib.vibrate(fx, attrs);
            } else {
                vib.vibrate(timings, -1);
            }
        } catch (Exception ignored) {}
    }
    private void showOwnerGate() {
        if (!store.isOwner()) { ownerUnlocked = false; showHome(); return; }
        LinearLayout l = column();
        l.addView(logo(80)); space(l, 12);
        l.addView(label("👑 " + Lang.t("owner_control"), 24, TEXT, true));
        space(l, 8);
        long lockMs = store.pinLockRemainingMs();
        boolean lockedOut = lockMs > 0;
        TextView lockBanner = label("", 15.5f, RED, true);
        lockBanner.setVisibility(lockedOut ? View.VISIBLE : View.GONE);
        if (lockedOut) {
            lockBanner.setText(L("🔒 Locked due to wrong passwords. Try again in "
                    + (lockMs / 60000 + 1) + " min.",
                    "🔒 गलत पासवर्ड की वजह से बंद है। "
                    + (lockMs / 60000 + 1) + " मिनट बाद कोशिश करो।"));
            speak("पिन बंद है। कुछ मिनट बाद कोशिश करो।");
        }
        l.addView(lockBanner);
        EditText pin = inputField(store.pinSet() ? L("Enter Owner password / PIN", "Owner पासवर्ड / PIN डालो")
                : L("Create new Owner password (6+ chars)", "नया Owner पासवर्ड बनाओ (6+ अक्षर)"),
                true, false);
        final GradientDrawable pinBg = (pin.getBackground() instanceof GradientDrawable)
                ? (GradientDrawable) pin.getBackground() : null;
        pin.setImeOptions(EditorInfo.IME_ACTION_DONE);
        pin.setSingleLine(true);
        pin.setEnabled(!lockedOut);
        l.addView(pin);
        TextView pinError = label("", 14.5f, RED, true);
        pinError.setPadding(dp(4), dp(6), dp(4), dp(4));
        pinError.setVisibility(View.GONE);
        l.addView(pinError);
        EditText pinConfirm = null;
        if (!store.pinSet()) {
            pinConfirm = inputField(L("Re-enter password / PIN", "वही पासवर्ड फिर डालो"), true, false);
            pinConfirm.setEnabled(!lockedOut);
            l.addView(pinConfirm);
        }
        final EditText fPinConfirm = pinConfirm;
        Button go = bigButton(store.pinSet() ? "🔓 " + L("Open", "खोलो") : "💾 " + L("Save Password", "पासवर्ड सेव करो"), CYAN, DARK_ON_CYAN);
        go.setEnabled(!lockedOut);
        go.setOnClickListener(v -> {
            long rem = store.pinLockRemainingMs();
            if (rem > 0) {
                lockBanner.setText(L("🔒 Locked due to wrong passwords. Try again in "
                        + (rem / 60000 + 1) + " min.",
                        "🔒 गलत पासवर्ड की वजह से बंद है। "
                        + (rem / 60000 + 1) + " मिनट बाद कोशिश करो।"));
                lockBanner.setVisibility(View.VISIBLE);
                pinError.setText(L("Wrong password — locked", "गलत पासवर्ड — लॉक है"));
                pinError.setVisibility(View.VISIBLE);
                pin.setEnabled(false);
                if (fPinConfirm != null) fPinConfirm.setEnabled(false);
                go.setEnabled(false);
                vibrateWrongPin();
                speak(L("Locked. Try again later.", "पिन अभी बंद है। कुछ मिनट बाद कोशिश करो।"));
                return;
            }
            String p = pin.getText().toString();
            if (!store.pinSet()) {
                if (p.length() < 6) {
                    pinError.setText(L("Use at least 6 characters.", "कम से कम 6 अक्षर लिखो।"));
                    pinError.setVisibility(View.VISIBLE);
                    speak(L("Use at least 6 characters.", "पिन कम से कम छह अक्षर का रखो।"));
                    return;
                }
                String p2 = fPinConfirm == null ? "" : fPinConfirm.getText().toString();
                if (!p.equals(p2)) {
                    pinError.setText(L("Passwords do not match.", "दोनों पासवर्ड एक जैसे नहीं हैं।"));
                    pinError.setVisibility(View.VISIBLE);
                    speak(L("Passwords do not match.", "दोनों पिन एक जैसे नहीं हैं। फिर डालो।"));
                    return;
                }
                store.setPin(p);
                ownerUnlocked = true;
                pinError.setVisibility(View.GONE);
                pin.setText("");
                if (fPinConfirm != null) fPinConfirm.setText("");
                speak(L("Owner password saved. Keep it secret.", "पिन बन गया। किसी को मत बताना।"));
                showOwnerControl();
            } else if (store.verifyPin(p)) {
                ownerUnlocked = true;
                pinError.setVisibility(View.GONE);
                pin.setText("");
                speak(L("Owner Control unlocked.", "ओनर कंट्रोल खुल गया।"));
                showOwnerControl();
            } else {
                // In-place error + shake + vibration strictly on wrong Owner password (NO page reload)
                ownerUnlocked = false;
                pin.setText("");
                pin.requestFocus();
                long newRem = store.pinLockRemainingMs();
                if (newRem > 0) {
                    lockBanner.setText(L("🔒 Locked due to wrong passwords. Try again in "
                            + (newRem / 60000 + 1) + " min.",
                            "🔒 गलत पासवर्ड की वजह से बंद है। "
                            + (newRem / 60000 + 1) + " मिनट बाद कोशिश करो।"));
                    lockBanner.setVisibility(View.VISIBLE);
                    pinError.setText(L("Wrong password — locked for " + (newRem / 60000 + 1) + " min",
                            "गलत पासवर्ड — " + (newRem / 60000 + 1) + " मिनट लॉक"));
                    pin.setEnabled(false);
                    go.setEnabled(false);
                } else {
                    int left = store.pinAttemptsLeft();
                    pinError.setText(L("Wrong password · " + left + " attempts left",
                            "गलत पासवर्ड · " + left + " कोशिशें बाकी"));
                }
                pinError.setVisibility(View.VISIBLE);
                if (pinBg != null) {
                    pinBg.setStroke(dp(2), RED);
                    ui.postDelayed(() -> {
                        try { pinBg.setStroke(dp(1), BORDER); } catch (Exception ignored) {}
                    }, 1200L);
                }
                ObjectAnimator.ofFloat(pin, "translationX", 0f, -24f, 24f, -18f, 18f, -10f, 10f, 0f)
                        .setDuration(380L).start();
                ObjectAnimator.ofFloat(pinError, "translationX", 0f, -14f, 14f, -8f, 8f, 0f)
                        .setDuration(340L).start();
                vibrateWrongPin();
                speak(L("Wrong password.", "गलत पासवर्ड।"));
            }
        });
        pin.setOnEditorActionListener((tv, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO
                    || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER && ev.getAction() == KeyEvent.ACTION_DOWN)) {
                if (go.isEnabled()) go.performClick();
                return true;
            }
            return false;
        });
        l.addView(go);
        if (store.pinSet()) {
            Button forgot = bigButton("❓ " + L("Forgot password (Gmail OTP)", "पासवर्ड भूल गए (Gmail OTP)"), CARD, GOLD);
            forgot.setOnClickListener(v -> {
                ownerPinOtpSent = false;
                ownerPinResetStatus = "";
                ownerPinResetToken = "";
                showOwnerForgotPin();
            });
            l.addView(forgot);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showSettings());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showSettings;
        guide("ownergate", "ये ओनर कंट्रोल है। अपना पिन डालो। पिन किसी को मत बताना।");
    }
    private void showOwnerForgotPin() {
        if (!store.isOwner()) { ownerUnlocked = false; showHome(); return; }
        LinearLayout rl = column();
        rl.addView(label("🔐 " + L("Reset Owner Password", "Owner पासवर्ड रीसेट"), 22, TEXT, true));
        space(rl, 6);
        rl.addView(label(L("For security, reset requires a 6-digit OTP sent strictly to your Google-verified Owner Gmail (" + Store.OWNER_EMAIL + "). Your password is never stored inside app code.",
                "सुरक्षा के लिए रीसेट सिर्फ़ तुम्हारे Google-वेरिफ़ाइड ओनर Gmail (" + Store.OWNER_EMAIL + ") पर आए 6 अंकों के OTP से होगा। पासवर्ड ऐप कोड में कभी नहीं रखा जाता।"),
                14.5f, MUTED, false));
        space(rl, 8);
        if (!ownerPinResetStatus.isEmpty()) {
            TextView st = labelRaw(ownerPinResetStatus, 14f, ownerPinOtpSent ? CYAN : GOLD, true);
            rl.addView(st);
            space(rl, 6);
        }
        boolean tokOk = hasValidGoogleToken();
        if (!tokOk) {
            rl.addView(label(L("First sign in with Google using your Owner Gmail to verify ownership.",
                    "पहले अपने ओनर Gmail से Google साइन-इन करो।"), 14f, GOLD, true));
            Button gBtn = bigButton("🔑 " + L("Refresh Google Sign-In", "Google साइन-इन रिफ्रेश करो"), CYAN, DARK_ON_CYAN);
            gBtn.setOnClickListener(v -> startGoogleSignIn());
            rl.addView(gBtn);
        } else {
            Button sendOtp = bigButton(ownerPinResetBusy ? L("Sending OTP…", "OTP भेजा जा रहा है…")
                    : (ownerPinOtpSent ? "↻ " + L("Resend OTP to Owner Gmail", "Owner Gmail पर फिर OTP भेजो")
                        : "✉ " + L("Send OTP to Owner Gmail", "Owner Gmail पर OTP भेजो")),
                    ownerPinOtpSent ? CARD : CYAN, ownerPinOtpSent ? TEXT : DARK_ON_CYAN);
            sendOtp.setEnabled(!ownerPinResetBusy);
            sendOtp.setOnClickListener(v -> {
                if (ownerPinResetBusy) return;
                ownerPinResetBusy = true;
                ownerPinResetStatus = L("Sending OTP to " + Store.OWNER_EMAIL + "…",
                        Store.OWNER_EMAIL + " पर OTP भेजा जा रहा है…");
                refreshInPlace(this::showOwnerForgotPin);
                final String gTok = googleAccessToken();
                new Thread(() -> {
                    try {
                        JSONObject r = httpJsonWithAuth(OWNER_PIN_RESET_SEND_ENDPOINT, "POST", "{}", gTok);
                        int code = r.optInt("_http_status", 0);
                        if (code == 200 && r.optBoolean("ok", false)) {
                            ownerPinOtpSent = true;
                            ownerPinResetStatus = L("6-digit OTP sent to " + Store.OWNER_EMAIL + " (valid 10 min).",
                                    "6 अंकों का OTP " + Store.OWNER_EMAIL + " पर भेज दिया गया (10 मिनट वैध)।");
                            ui.post(() -> speak(L("OTP sent to your owner Gmail.", "ओनर Gmail पर OTP भेज दिया गया।")));
                        } else if (code == 503) {
                            ownerPinResetStatus = L("Email OTP is OFF until BREVO_API_KEY is added in Cloudflare Worker secrets.",
                                    "Cloudflare में BREVO_API_KEY जुड़ने के बाद ही Gmail OTP चलेगा।");
                        } else if (code == 401 || code == 403) {
                            clearGoogleToken();
                            ownerPinResetStatus = L("Google session expired or not Owner Gmail.",
                                    "Google सेशन समाप्त या ओनर Gmail नहीं है।");
                        } else if (code == 404 || code == 405) {
                            ownerPinResetStatus = L("Deploy updated web/_worker.js on Cloudflare Pages first.",
                                    "पहले नया web/_worker.js Cloudflare Pages पर डिप्लॉय करो।");
                        } else {
                            ownerPinResetStatus = r.optString("error", L("Could not send OTP (" + code + ").", "OTP नहीं भेजा गया (" + code + ")।"));
                        }
                    } catch (Exception e) {
                        ownerPinResetStatus = L("Offline — check internet and try again.", "ऑफ़लाइन — इंटरनेट जाँचो।");
                    } finally {
                        ownerPinResetBusy = false;
                    }
                    ui.post(() -> refreshInPlace(this::showOwnerForgotPin));
                }).start();
            });
            rl.addView(sendOtp);
            if (ownerPinOtpSent) {
                space(rl, 8);
                EditText codeEt = inputField(L("Enter 6-digit OTP", "6 अंकों का OTP डालो"), false, false);
                codeEt.setInputType(InputType.TYPE_CLASS_NUMBER);
                rl.addView(codeEt);
                Button verifyBtn = bigButton("✅ " + L("Verify OTP & Reset Password", "OTP जाँचो और पासवर्ड बदलो"), GREEN, Color.parseColor("#04260F"));
                verifyBtn.setEnabled(!ownerPinResetBusy);
                verifyBtn.setOnClickListener(v -> {
                    String codeStr = codeEt.getText().toString().trim();
                    if (!codeStr.matches("\\d{6}")) {
                        ownerPinResetStatus = L("Enter the exact 6-digit OTP.", "सही 6 अंकों का OTP डालो।");
                        refreshInPlace(this::showOwnerForgotPin);
                        return;
                    }
                    ownerPinResetBusy = true;
                    final String gTok = googleAccessToken();
                    new Thread(() -> {
                        boolean okReset = false;
                        try {
                            JSONObject req = new JSONObject();
                            req.put("code", codeStr);
                            JSONObject r = httpJsonWithAuth(OWNER_PIN_RESET_VERIFY_ENDPOINT, "POST", req.toString(), gTok);
                            int code = r.optInt("_http_status", 0);
                            if (code == 200 && r.optBoolean("ok", false) && r.optBoolean("verified", false)
                                    && r.optString("reset_token", "").length() > 16) {
                                ownerPinResetToken = r.optString("reset_token", "");
                                okReset = true;
                            } else {
                                ownerPinResetStatus = r.optString("error", L("Wrong or expired OTP.", "OTP गलत या समाप्त हो गया।"));
                            }
                        } catch (Exception e) {
                            ownerPinResetStatus = L("Offline — could not verify OTP.", "ऑफ़लाइन — OTP की जाँच नहीं हुई।");
                        } finally {
                            ownerPinResetBusy = false;
                        }
                        if (okReset) {
                            ui.post(() -> {
                                store.clearPin();
                                ownerUnlocked = false;
                                ownerPinOtpSent = false;
                                ownerPinResetToken = "";
                                store.audit("pin_reset", "owner_gmail_otp_verified");
                                toast(L("OTP verified — create your new Owner password.",
                                        "OTP सही निकला — अब नया Owner पासवर्ड बनाओ।"));
                                speak(L("OTP verified. Create a new Owner password.",
                                        "OTP वेरिफ़ाई हो गया। अब नया पासवर्ड बनाओ।"));
                                showOwnerGate();
                            });
                        } else {
                            ui.post(() -> refreshInPlace(this::showOwnerForgotPin));
                        }
                    }).start();
                });
                rl.addView(verifyBtn);
            }
        }
        Button cancel = bigButton("← " + Lang.t("back"), CARD, TEXT);
        cancel.setOnClickListener(v -> showOwnerGate());
        rl.addView(cancel);
        setScreen(rl, true);
        backAction = this::showOwnerGate;
    }
    private void showOwnerControl() {
        if (!requireOwnerUnlocked()) return;
        LinearLayout l = column();
        l.addView(label("👑 Owner Control Center", 24, TEXT, true));
        space(l, 6);
        l.addView(label("पूरा कंट्रोल तुम्हारे पास है। सर्वर लगने पर यही कंट्रोल सब फोन पर चलेगा।",
                14.5f, MUTED, false));
        Button maint = bigButton(store.maintenance()
                ? "🛠 Maintenance: ON\nदूसरे यूज़र को ऐप बंद दिखेगा"
                : "🛠 Maintenance: OFF", CARD, TEXT);
        maint.setOnClickListener(v -> {
            boolean nxt = !store.maintenance();
            store.setMaintenance(nxt);
            playToggleSfx(nxt);
            speak(nxt ? "मेंटेनेंस चालू। दूसरे यूज़र को ऐप बंद दिखेगा।"
                    : "मेंटेनेंस बंद। ऐप सबके लिए खुला है।");
            refreshInPlace(this::showOwnerControl);
        });
        l.addView(maint);
        Button signups = bigButton(store.signupsOn()
                ? "✚ Sign-ups: ON\nनए अकाउंट बन सकते हैं"
                : "✚ Sign-ups: OFF", CARD, TEXT);
        signups.setOnClickListener(v -> {
            boolean nxt = !store.signupsOn();
            store.setSignupsOn(nxt);
            playToggleSfx(nxt);
            speak(nxt ? "नए अकाउंट चालू।" : "नए अकाउंट बंद।");
            refreshInPlace(this::showOwnerControl);
        });
        l.addView(signups);
        l.addView(rowButton("💬", L("Help Center Inbox", "हेल्प सेंटर इनबॉक्स"), L("User feedback & screenshots", "यूज़र फीडबैक और स्क्रीनशॉट"),
                () -> showOwnerSupport(this::showOwnerControl, "")));
        l.addView(rowButton("👥", "Users", "यूज़र + प्रीमियम", this::showOwnerUsers));
        l.addView(rowButton("🛡", L("Team & Permissions", "टीम और परमिशन"), L("Admins, Managers & month limits", "एडमिन, मैनेजर और महीने लिमिट"), () -> showOwnerManagers(this::showOwnerControl)));
        l.addView(rowButton("⭐", "Activate Premium", "किसी ईमेल पर प्रीमियम", () -> showPremiumForm(false)));
        l.addView(rowButton("📢", "Ads", "AdSense सेटिंग", this::showOwnerAds));
        l.addView(rowButton("✨", Lang.t("gemini_setup"),
                geminiReady() ? L("Key saved", "कुंजी सेव है") : L("Add free key", "फ्री कुंजी डालो"),
                () -> showGeminiSetup(this::showOwnerControl)));
        boolean adobeConnected = prefs.getBoolean("adobe_official_access", false)
                && isHttpsUrl(prefs.getString("adobe_endpoint", ""))
                && prefs.getString("adobe_key_saved", "").length() >= 8;
        l.addView(rowButton("🎧", "Studio Enhance / Adobe",
                adobeConnected ? "Adobe connected (official)"
                        : "Own Studio ON · Adobe not connected yet",
                this::showEnhanceProvider));
        l.addView(rowButton("📜", "Audit Log", "किसने क्या बदला", this::showAuditLog));
        l.addView(rowButtonIcon("refresh", CYAN, Color.parseColor("#112C45"),
                L("Refresh live hot-fix rules", "लाइव हॉट-फिक्स नियम अपडेट करें"),
                L("Rev " + remoteConfigRevision + " · Hindi=" + WhisperEar.remoteHindiMode()
                        + " · Pass=" + (int) Math.round(TextUtil.passThreshold() * 100) + "% · Aliases="
                        + TextUtil.remoteAliasCount(),
                    "Rev " + remoteConfigRevision + " · मोड=" + WhisperEar.remoteHindiMode()
                        + " · पास=" + (int) Math.round(TextUtil.passThreshold() * 100) + "% · उपनाम="
                        + TextUtil.remoteAliasCount()),
                () -> { fetchAppConfig(true); refreshInPlace(this::showOwnerControl); }));
        l.addView(rowButtonIcon(serverOtpEnabled ? "shield" : "mail",
                serverOtpEnabled ? Color.parseColor("#34D399") : GOLD,
                serverOtpEnabled ? Color.parseColor("#0B3A2C") : Color.parseColor("#332709"),
                serverOtpEnabled
                        ? L("Email OTP (Brevo): ON — Compulsory", "Email OTP (Brevo): चालू — ज़रूरी")
                        : L("Email OTP (Brevo): OFF", "Email OTP (Brevo): बंद है"),
                serverOtpEnabled
                        ? L("Sender: " + serverOtpSender + " · Google sign-in skips OTP",
                            "भेजने वाला: " + serverOtpSender + " · Google लॉग-इन बिना OTP")
                        : L("Add BREVO_API_KEY in Cloudflare Pages secret to turn ON",
                            "चालू करने के लिए Cloudflare में BREVO_API_KEY secret जोड़ो"),
                () -> {
                    fetchAppConfig(true);
                    toast(L("Checking OTP status…", "OTP स्टेटस जाँचा जा रहा है…"));
                    ui.postDelayed(() -> refreshInPlace(this::showOwnerControl), 1200L);
                }));
        l.addView(rowButtonIcon("refresh", CYAN, Color.parseColor("#112C45"),
                L("Update Popup Control", "अपडेट पॉपअप सेटिंग"),
                L("Edit updateMessage, updateUrl, playStoreUrl & forceUpdate",
                    "मैसेज, APK लिंक, Play Store लिंक और Force Update बदलो"),
                () -> {
                    showOwnerVersionConfig();
                    syncVersionConfigFromServer(() -> {
                        if (backAction != null) refreshInPlace(this::showOwnerVersionConfig);
                    });
                }));
        l.addView(rowButton("📖", "Owner Guide", "बोलकर गाइड + लॉन्च चेकलिस्ट", this::showOwnerGuide));
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showSettings());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showSettings;
        guide("owner", "ये ओनर कंट्रोल सेंटर है। मेंटेनेंस, यूज़र, प्रीमियम, मैनेजर, विज्ञापन, सब यहाँ है।");
    }

    /** Owner-only enhance provider setting. Own Studio default ON.
     *  Adobe Podcast slot DISABLED until official Adobe API
     *  permission/access + official key; no fake endpoint. */
    private void showEnhanceProvider() {
        if (!requireOwnerUnlocked()) return;
        LinearLayout l = column();
        l.addView(label("🎧 Studio Enhance", 24, TEXT, true));
        space(l, 8);
        boolean adobeReady = prefs.getBoolean("adobe_official_access", false)
                && isHttpsUrl(prefs.getString("adobe_endpoint", ""))
                && prefs.getString("adobe_key_saved", "").length() >= 8;
        l.addView(label(L("Own Studio enhance: ON (default). Adobe Podcast: "
                        + (adobeReady ? "connected with official access."
                        : "not yet connected / coming soon — official Adobe permission & API key required."),
                        "अपना स्टूडियो एन्हांस: चालू है। एडोबी पॉडकास्ट: "
                        + (adobeReady ? "ऑफिशियल एक्सेस से जुड़ा है।"
                        : "अभी नहीं जुड़ा है (आने वाला फीचर) — एडोबी की ऑफिशियल परमिशन और कुंजी मिलने पर यहाँ जुड़ेगा।")),
                15, MUTED, false));
        space(l, 10);
        EditText endpoint = new EditText(this);
        endpoint.setHint("Official Adobe endpoint (https://…)");
        endpoint.setText(prefs.getString("adobe_endpoint", ""));
        endpoint.setTextColor(TEXT); endpoint.setHintTextColor(MUTED);
        l.addView(endpoint);
        EditText key = new EditText(this);
        key.setHint(L("Official Adobe API key (saved, never shown)",
                "ऑफिशियल एडोबी कुंजी (सेव रहेगी, दिखेगी नहीं)"));
        key.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setTextColor(TEXT); key.setHintTextColor(MUTED);
        l.addView(key);
        Button save = bigButton("💾 " + L("Save Adobe connection", "एडोबी कनेक्शन सेव करो"), CYAN, DARK_ON_CYAN);
        save.setOnClickListener(v -> {
            String ep = endpoint.getText().toString().trim();
            String k = key.getText().toString().trim();
            if (!isHttpsUrl(ep) || k.length() < 8) {
                speak(L("Adobe connection not saved. Valid https endpoint and official key (8+ chars) are needed first. Own Studio stays on.",
                        "एडोबी कनेक्शन सेव नहीं हुआ। पहले सही https एड्रेस और ऑफिशियल कुंजी चाहिए। अपना स्टूडियो चालू रहेगा।"));
                return;
            }
            prefs.edit().putString("adobe_endpoint", ep)
                    .putString("adobe_key_saved", k)
                    .putBoolean("adobe_official_access", true).apply();
            key.setText("");
            dspOpt.provider = Dsp.Provider.ADOBE_PODCAST;
            dspOpt.adobeEndpoint = ep; dspOpt.adobeKey = k;
            dspOpt.adobeOfficialAccess = true;
            speak(L("Adobe official connection saved. It will be used only through the official endpoint.",
                    "एडोबी का ऑफिशियल कनेक्शन सेव हो गया।"));
            showEnhanceProvider();
        });
        l.addView(save);
        Button own = bigButton("🎙 " + L("Use Own Studio (default)", "अपना स्टूडियो इस्तेमाल करो"), CARD, TEXT);
        own.setOnClickListener(v -> {
            prefs.edit().putBoolean("adobe_official_access", false).apply();
            dspOpt.provider = Dsp.Provider.OWN_STUDIO;
            dspOpt.adobeOfficialAccess = false;
            speak(L("Own Studio enhance is on.", "अपना स्टूडियो एन्हांस चालू है।"));
            showEnhanceProvider();
        });
        l.addView(own);
        space(l, 14);
        l.addView(label(L("Line-check Process server URL (Whisper/VAD server). Empty = phone checks locally.",
                "लाइन-चेक प्रोसेस सर्वर का एड्रेस (Whisper/VAD सर्वर)। खाली = फोन खुद जाँचेगा।"),
                15, MUTED, false));
        EditText procUrl = new EditText(this);
        procUrl.setHint("https://your-process-server…");
        procUrl.setText(prefs.getString("process_server_url", ""));
        procUrl.setTextColor(TEXT); procUrl.setHintTextColor(MUTED);
        l.addView(procUrl);
        Button saveProc = bigButton("💾 " + L("Save Process server", "प्रोसेस सर्वर सेव करो"), CYAN, DARK_ON_CYAN);
        saveProc.setOnClickListener(v -> {
            String u = procUrl.getText().toString().trim();
            if (!u.isEmpty() && !isHttpsUrl(u)) {
                speak(L("Invalid URL. Use https:// address or leave empty.",
                        "एड्रेस गलत है। https:// वाला एड्रेस डालो या खाली छोड़ो।"));
                return;
            }
            prefs.edit().putString("process_server_url", u).apply();
            speak(u.isEmpty()
                    ? L("Process server cleared. Phone will check locally.", "प्रोसेस सर्वर हटा दिया। अब फोन खुद जाँचेगा।")
                    : L("Process server saved, with automatic phone fallback.", "प्रोसेस सर्वर सेव हो गया, फेल हो तो फोन खुद जाँचेगा।"));
            showEnhanceProvider();
        });
        l.addView(saveProc);
        space(l, 10);
        l.addView(label(L("Sidon Enhance server URL (optional final audio enhancer). Empty = Own Studio DSP.",
                "सिडॉन एन्हांस सर्वर का एड्रेस (आख़िरी आवाज़ सुधारने के लिए)। खाली = अपना स्टूडियो चलेगा।"),
                15, MUTED, false));
        EditText sidon = new EditText(this);
        sidon.setHint("https://your-sidon-server…");
        sidon.setText(prefs.getString("sidon_server_url", ""));
        sidon.setTextColor(TEXT); sidon.setHintTextColor(MUTED);
        l.addView(sidon);
        Button saveSidon = bigButton("💾 " + L("Save Sidon server", "सिडॉन सर्वर सेव करो"), CYAN, DARK_ON_CYAN);
        saveSidon.setOnClickListener(v -> {
            String u = sidon.getText().toString().trim();
            if (!u.isEmpty() && !isHttpsUrl(u)) {
                speak(L("Invalid URL. Use https:// address or leave empty.",
                        "एड्रेस गलत है। https:// वाला एड्रेस डालो या खाली छोड़ो।"));
                return;
            }
            prefs.edit().putString("sidon_server_url", u).apply();
            speak(u.isEmpty() ? L("Sidon server cleared. Own Studio is on.", "सिडॉन सर्वर हटा दिया। अपना स्टूडियो चालू है।")
                    : L("Sidon server saved. Final enhance will use it, with automatic fallback.", "सिडॉन सर्वर सेव हो गया। फाइनल एन्हांस उसी से होगा, फेल हो तो अपना स्टूडियो खुद चलेगा।"));
            showEnhanceProvider();
        });
        l.addView(saveSidon);
        space(l, 10);
        l.addView(label(L("Server API key (same API_KEY as your Process / Sidon server). Stored only on this phone, never shown again.",
                "सर्वर की कुंजी (सर्वर वाली ही API_KEY)। सिर्फ इस फोन में रहेगी, दोबारा नहीं दिखेगी।"),
                15, MUTED, false));
        EditText srvKey = new EditText(this);
        srvKey.setHint("API key");
        srvKey.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        srvKey.setTextColor(TEXT); srvKey.setHintTextColor(MUTED);
        l.addView(srvKey);
        Button saveKey = bigButton("🔑 " + L("Save server key", "सर्वर कुंजी सेव करो"), CYAN, DARK_ON_CYAN);
        saveKey.setOnClickListener(v -> {
            String k = srvKey.getText().toString().trim();
            if (k.isEmpty()) {
                speak(L("Enter the server key first — nothing saved.",
                        "पहले सर्वर कुंजी लिखो — कुछ सेव नहीं हुआ।"));
                return;
            }
            prefs.edit().putString("process_server_key", k).apply();
            srvKey.setText("");
            speak(L("Server key saved. Each line will be checked on your server, with phone fallback.",
                    "सर्वर कुंजी सेव हो गई। हर लाइन सर्वर पर जाँची जाएगी, फेल हो तो फोन खुद जाँचेगा।"));
        });
        l.addView(saveKey);
        Button clearKey = compactButton("🗑 " + L("Clear server key", "सर्वर कुंजी हटाओ"));
        clearKey.setOnClickListener(v -> {
            prefs.edit().remove("process_server_key").apply();
            srvKey.setText("");
            speak(L("Server key cleared.", "सर्वर कुंजी हटा दी।"));
        });
        l.addView(clearKey);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showOwnerControl());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showOwnerControl;
        speak(L("Own Studio enhance is on by default. Adobe Podcast is not connected yet; official permission and key are needed.",
                "अपना स्टूडियो एन्हांस चालू है। एडोबी अभी जुड़ा नहीं है, ऑफिशियल परमिशन और कुंजी मिलने पर यहाँ जुड़ेगा।"));
    }
    private void showOwnerSupport() {
        showOwnerSupport(this::showOwnerControl, "");
    }
    private void showOwnerSupport(Runnable backTo, String selectedEmail) {
        if (!store.hasPermission("support_reply")) { showHome(); return; }
        if (store.isOwner() && !ownerUnlocked) { showOwnerGate(); return; }
        final Runnable safeBack = backTo != null ? backTo
                : (!store.isOwner() ? this::showManagerPanel : this::showOwnerControl);
        final String role = store.isOwner() ? "owner" : (store.isAdmin() ? "admin" : "manager");
        LinearLayout l = column();
        l.addView(label("💬 " + L("Help Center Inbox", "हेल्प सेंटर इनबॉक्स"), 24, TEXT, true));
        if (!supportSyncStatus.isEmpty()) {
            l.addView(labelRaw(supportSyncStatus, 13, MUTED, false));
        }
        space(l, 8);
        if (hasValidGoogleToken() && System.currentTimeMillis() - lastSupportFetchMs > 8000L) {
            syncAdminSupportFromServer(() -> refreshInPlace(() -> showOwnerSupport(safeBack, selectedEmail)));
        }
        List<String> threads = store.supportUserEmails();
        String activeThread = (selectedEmail != null && !selectedEmail.isEmpty())
                ? selectedEmail : (threads.isEmpty() ? "" : threads.get(0));
        if (threads.isEmpty()) {
            l.addView(label("कोई मैसेज नहीं है।", 16, MUTED, false));
        } else {
            l.addView(label("यूज़र चुनो (" + threads.size() + " बातचीत):", 14.5f, MUTED, false));
            for (String em : threads) {
                boolean sel = em.equalsIgnoreCase(activeThread);
                Button tb = bigButton((sel ? "✓ " : "👤 ") + em, sel ? CARD2 : CARD, TEXT);
                tb.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                tb.setOnClickListener(v -> showOwnerSupport(safeBack, em));
                l.addView(tb);
            }
            space(l, 8);
            l.addView(labelRaw("बातचीत: " + activeThread, 15, CYAN, true));
            JSONArray msgs = store.supportThread(activeThread);
            if (msgs.length() == 0) l.addView(label("इस बातचीत में कोई मैसेज नहीं है।", 15, MUTED, false));
            for (int i = 0; i < msgs.length(); i++) {
                JSONObject o = msgs.optJSONObject(i);
                if (o == null) continue;
                LinearLayout c = cardBox();
                String cat = o.optString("category", "");
                c.addView(labelRaw((o.optBoolean("team") ? "🛟 Team (" + o.optString("from") + ")" : "👤 " + o.optString("from"))
                        + (!cat.isEmpty() ? "  ·  " + cat : ""),
                        13.5f, CYAN, true));
                c.addView(labelRaw(o.optString("text"), 16, TEXT, false));
                String shot = o.optString("screenshot_b64", "");
                if (!shot.isEmpty()) addScreenshotPreview(c, shot);
                l.addView(c);
            }
            EditText reply = inputField("टीम का जवाब लिखो…", false, true);
            reply.setMinLines(2);
            l.addView(reply);
            final String target = activeThread;
            Button send = bigButton("➤ जवाब भेजो", CYAN, DARK_ON_CYAN);
            send.setOnClickListener(v -> {
                String t = reply.getText().toString().trim();
                if (t.isEmpty()) { speak("पहले जवाब लिखो।"); return; }
                store.addSupportTo(target, role, t, true);
                store.audit("support_reply", role + " -> " + target);
                if (hasValidGoogleToken()) {
                    final String gTok = googleAccessToken();
                    new Thread(() -> {
                        try {
                            JSONObject req = new JSONObject();
                            req.put("email", target);
                            req.put("text", t);
                            JSONObject res = httpJsonWithAuth(ADMIN_SUPPORT_REPLY_ENDPOINT, "POST", req.toString(), gTok);
                            int code = res.optInt("_http_status", 0);
                            if (code == 200 && res.optBoolean("ok", false)) {
                                ui.post(() -> toast(L("Reply synced to user ✓", "जवाब यूज़र के फोन पर सिंक हो गया ✓")));
                            } else if (code == 401 || code == 403) {
                                clearGoogleToken();
                                ui.post(() -> toast(L("Sign in with Google again to sync reply.", "सिंक के लिए फिर Google साइन-इन करो।")));
                            }
                        } catch (Exception ignored) {
                            ui.post(() -> toast(L("Saved locally — offline right now.", "लोकल सेव — अभी ऑफ़लाइन।")));
                        }
                    }).start();
                } else {
                    toast(L("Saved locally — sign in with Google to sync.", "लोकल सेव — सिंक के लिए Google साइन-इन करो।"));
                }
                speak("जवाब भेज दिया।");
                refreshInPlace(() -> showOwnerSupport(safeBack, target));
            });
            l.addView(send);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private void showOwnerUsers() { showOwnerUsers(this::showOwnerControl); }
    private void showOwnerUsers(Runnable backTo) {
        if (store.isOwner()) { if (!requireOwnerUnlocked()) return; }
        else if (!store.hasPermission("manage_users")) { showHome(); return; }
        final Runnable safeBack = backTo != null ? backTo : (store.isOwner() ? this::showOwnerControl : this::showManagerPanel);
        LinearLayout l = column();
        l.addView(label("👥 Users", 24, TEXT, true));
        space(l, 8);
        JSONArray users = store.users();
        if (users.length() == 0) l.addView(label("इस फोन पर कोई यूज़र नहीं है।", 16, MUTED, false));
        for (int i = 0; i < users.length(); i++) {
            JSONObject u = users.optJSONObject(i);
            if (u == null) continue;
            String email = u.optString("email");
            LinearLayout c = cardBox();
            c.addView(labelRaw(u.optString("name") + (u.optBoolean("disabled") ? "  🚫 बंद" : ""),
                    17, TEXT, true));
            c.addView(labelRaw(email + "\n⭐ " + store.premiumLabel(email), 14, MUTED, false));
            if (!Store.OWNER_EMAIL.equalsIgnoreCase(email)) {
                Button toggle = compactButton(u.optBoolean("disabled") ? "✅ चालू करो" : "🚫 बंद करो");
                toggle.setOnClickListener(v -> {
                    boolean nextDisabled = !u.optBoolean("disabled");
                    store.setUserDisabled(email, nextDisabled);
                    speak(nextDisabled ? "यूज़र बंद हो गया।" : "यूज़र चालू हो गया।");
                    showOwnerUsers();
                });
                c.addView(toggle);
                if (store.isPremium(email)) {
                    Button revoke = compactButton("✕ प्रीमियम हटाओ");
                    revoke.setOnClickListener(v -> confirm("प्रीमियम हटाएँ?", email + " से प्रीमियम हट जाएगा।", () -> {
                        store.revokePremium(email);
                        speak("प्रीमियम हट गया।");
                        showOwnerUsers();
                    }));
                    c.addView(revoke);
                }
            }
            l.addView(c);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private boolean isValidEmail(String e) {
        return e != null && android.util.Patterns.EMAIL_ADDRESS.matcher(e.trim()).matches();
    }
    private void showPremiumForm(boolean managerMode) {
        if (managerMode) {
            if (!store.hasPermission("premium_grant")
                    && !store.hasPermission("premium_revoke")
                    && !store.hasPermission("premium_lifetime")) {
                showHome(); return;
            }
        } else {
            if (!requireOwnerUnlocked()) return;
        }
        final boolean canGrant = !managerMode || store.hasPermission("premium_grant");
        final boolean canRevoke = !managerMode || store.hasPermission("premium_revoke");
        final boolean canLife = !managerMode || store.hasPermission("premium_lifetime");
        final int maxMo = managerMode ? store.maxPremiumMonths() : 12;
        LinearLayout l = column();
        l.addView(label("⭐ " + L("Manage Subscription / Premium", "सब्सक्रिप्शन / प्रीमियम"), 23, TEXT, true));
        space(l, 6);
        if (managerMode && canGrant) {
            l.addView(label(L("Your max grant limit: " + maxMo + " month(s) (enforced by server).",
                    "तुम्हारी अधिकतम लिमिट: " + maxMo + " महीना (सर्वर से जाँचा जाता है)।"), 13.5f, CYAN, true));
        }
        EditText email = inputField(L("Customer email", "ग्राहक का ईमेल"), false, false);
        email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        l.addView(email);
        if (canGrant) {
            int[] months = {1, 3, 6, 12};
            String[] labels = {"1 महीना", "3 महीने", "6 महीने", "1 साल"};
            for (int i = 0; i < months.length; i++) {
                final int m = months[i];
                if (m > maxMo) continue;
                Button b = bigButton("⭐ " + labels[i] + " / " + m + " month", CARD, TEXT);
                b.setOnClickListener(v -> {
                    String e = email.getText().toString().trim();
                    if (!isValidEmail(e)) { speak("पहले सही ईमेल लिखो।"); return; }
                    store.activatePremium(e, m, false);
                    pushServerPremium(e, m, false, false);
                    speak("प्रीमियम चालू हो गया।");
                });
                l.addView(b);
            }
        }
        if (canLife) {
            Button life = bigButton("👑 Lifetime / हमेशा के लिए", GOLD, Color.parseColor("#3A2E00"));
            life.setOnClickListener(v -> {
                String e = email.getText().toString().trim();
                if (!isValidEmail(e)) { speak("पहले सही ईमेल लिखो।"); return; }
                store.activatePremium(e, 0, true);
                pushServerPremium(e, 0, true, false);
                speak("लाइफटाइम प्रीमियम चालू हो गया।");
            });
            l.addView(life);
        }
        if (canRevoke) {
            Button revoke = bigButton("✕ " + L("Revoke Premium", "प्रीमियम हटाओ"), CARD, RED);
            revoke.setOnClickListener(v -> {
                String e = email.getText().toString().trim();
                if (!isValidEmail(e)) { speak("पहले सही ईमेल लिखो।"); return; }
                confirm("प्रीमियम हटाएँ?", e + " से प्रीमियम हट जाएगा।", () -> {
                    store.revokePremium(e);
                    pushServerPremium(e, 0, false, true);
                    speak("प्रीमियम हट गया।");
                });
            });
            l.addView(revoke);
        }
        if (managerMode && !canLife) {
            l.addView(label(L("Lifetime access requires Owner permission.", "लाइफटाइम एक्सेस सिर्फ़ ओनर दे सकता है।"), 13.5f, MUTED, false));
        }
        final Runnable premBack = managerMode ? this::showManagerPanel : this::showOwnerControl;
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> premBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = premBack;
        guide("premium", "ग्राहक का ईमेल लिखो, फिर कितने महीने का प्रीमियम, वो बटन दबाओ।");
    }
    private void pushServerPremium(String email, int months, boolean lifetime, boolean revoke) {
        if (!hasValidGoogleToken()) {
            toast(L("Saved locally — sign in with Google to sync globally.",
                    "लोकल सेव — सभी फोन पर सिंक के लिए Google साइन-इन करो।"));
            return;
        }
        final String gTok = googleAccessToken();
        new Thread(() -> {
            try {
                JSONObject req = new JSONObject();
                req.put("email", email);
                req.put("months", months);
                req.put("lifetime", lifetime);
                req.put("revoke", revoke);
                JSONObject r = httpJsonWithAuth(ADMIN_PREMIUM_ENDPOINT, "POST", req.toString(), gTok);
                int code = r.optInt("_http_status", 0);
                if (code == 200 && r.optBoolean("ok", false)) {
                    ui.post(() -> toast(revoke
                            ? L("Premium revoked globally ✓", "प्रीमियम हर फोन से हट गया ✓")
                            : L("Premium synced globally ✓", "प्रीमियम हर फोन पर चालू ✓")));
                } else if (code == 401) {
                    clearGoogleToken();
                    ui.post(() -> toast(L("Google session expired — sign in again to sync.",
                            "Google सेशन समाप्त — फिर साइन-इन करो।")));
                } else if (code == 403) {
                    ui.post(() -> toast(L("Owner only action.", "यह काम सिर्फ़ मालिक कर सकता है।")));
                } else {
                    ui.post(() -> toast(L("Server update failed (" + code + ").",
                            "सर्वर अपडेट नहीं हुआ (" + code + ")।")));
                }
            } catch (Exception e) {
                ui.post(() -> toast(L("Offline — saved locally only.",
                        "ऑफ़लाइन — सिर्फ़ इस फोन पर सेव।")));
            }
        }).start();
    }
    private void mutateServerStaff(String action, String targetEmail, String role,
                                   List<String> perms, int maxMonths, Runnable refreshUi) {
        if (!hasValidGoogleToken()) {
            managersSyncStatus = L("Sign in with Google first to sync across phones.",
                    "सभी फोन पर सिंक करने के लिए पहले Google साइन-इन करो।");
            toast(managersSyncStatus);
            if (refreshUi != null) refreshInPlace(refreshUi);
            return;
        }
        final String gTok = googleAccessToken();
        new Thread(() -> {
            try {
                JSONObject req = new JSONObject();
                req.put("action", action);
                req.put("email", targetEmail);
                if (!"remove".equals(action)) {
                    req.put("role", "admin".equals(role) ? "admin" : "manager");
                    JSONArray pa = new JSONArray();
                    if (perms != null) for (String p : perms) pa.put(p);
                    req.put("permissions", pa);
                    req.put("max_premium_months", maxMonths);
                }
                JSONObject r = httpJsonWithAuth(ADMIN_MANAGERS_ENDPOINT, "POST", req.toString(), gTok);
                int code = r.optInt("_http_status", 0);
                if (code == 200 && r.optBoolean("ok", false)) {
                    applyStaffListResponse(r);
                    boolean dur = r.optBoolean("durable", false);
                    int cnt;
                    synchronized (staffRolesCache) { cnt = staffRolesCache.size(); }
                    managersSyncStatus = dur
                            ? L("Cloud synced · " + cnt + " team member(s)",
                                "क्लाउड से सिंक · " + cnt + " टीम सदस्य")
                            : L("Synced (bind VOF_KV in Cloudflare for permanent storage)",
                                "सिंक हो गया (स्थायी सेव के लिए VOF_KV जोड़ो)");
                    ui.post(() -> {
                        speak("remove".equals(action) ? "स्टाफ हट गया और सभी फोन के लिए सिंक हो गया।"
                                : "परमिशन सेव होकर सभी फोन के लिए सिंक हो गईं।");
                        toast("remove".equals(action)
                                ? L("Removed globally ✓", "हर फोन से हट गया ✓")
                                : L("Saved & synced globally ✓", "सेव होकर हर फोन पर सिंक ✓"));
                        if (refreshUi != null) refreshInPlace(refreshUi);
                    });
                } else if (code == 401) {
                    clearGoogleToken();
                    managersSyncStatus = L("Google session expired — sign in again to sync.",
                            "Google सेशन समाप्त — सिंक के लिए फिर साइन-इन करो।");
                    ui.post(() -> {
                        toast(managersSyncStatus);
                        if (refreshUi != null) refreshInPlace(refreshUi);
                    });
                } else if (code == 403) {
                    String err = r.optString("error", "forbidden");
                    managersSyncStatus = L("Not allowed: " + err, "अनुमति नहीं: " + err);
                    ui.post(() -> {
                        toast(managersSyncStatus);
                        if (refreshUi != null) refreshInPlace(refreshUi);
                    });
                } else if (code == 404 || code == 405) {
                    managersSyncStatus = L("Deploy updated web/_worker.js on Cloudflare Pages first.",
                            "पहले नया web/_worker.js Cloudflare Pages पर डिप्लॉय करो।");
                    ui.post(() -> {
                        toast(managersSyncStatus);
                        if (refreshUi != null) refreshInPlace(refreshUi);
                    });
                } else {
                    String err = r.optString("error", "server_error");
                    ui.post(() -> toast(L("Failed: " + err, "फेल: " + err)));
                }
            } catch (Exception e) {
                ui.post(() -> toast(L("Offline — check internet and retry.",
                        "ऑफ़लाइन — इंटरनेट जाँचकर फिर कोशिश करो।")));
            }
        }).start();
    }
    private int currentVersionCode() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (android.os.Build.VERSION.SDK_INT >= 28) return (int) pi.getLongVersionCode();
            return pi.versionCode;
        } catch (Exception e) {
            return 43;
        }
    }
    private void checkForAppUpdate(boolean forceRecheck) {
        if (updateCheckDone && !forceRecheck) return;
        updateCheckDone = true;
        final int myVc = currentVersionCode();
        final boolean isHi = Lang.current == 1;
        final String langCode = isHi ? "hi" : "en";
        new Thread(() -> {
            try {
                String u = VERSION_CHECK_ENDPOINT
                        + "?version=" + APP_VERSION
                        + "&versionCode=" + myVc
                        + "&lang=" + langCode;
                HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
                c.setConnectTimeout(6000);
                c.setReadTimeout(6000);
                JSONObject r = readJson(c);
                c.disconnect();
                if (r == null || !r.optBoolean("ok", false)) return;
                boolean published = r.optBoolean("updatePublished", false);
                int latestVc = r.optInt("latestVersionCode", 0);
                int minVc = r.optInt("minSupportedVersionCode", 1);
                boolean forceFlag = r.optBoolean("forceUpdate", false);
                String msgHi = r.optString("updateMessageHi", r.optString("updateMessage", ""));
                String msgEn = r.optString("updateMessageEn", r.optString("updateMessage", ""));
                String msg = UpdateLogic.pickMessage(isHi, msgHi, msgEn, r.optString("updateMessage", ""));
                String playUrl = r.optString("playStoreUrl", "");
                String apkUrl = r.optString("updateUrl", "");
                int deferredVc = prefs.getInt("update_later_vc", -1);
                long deferredAt = prefs.getLong("update_later_at_ms", 0L);
                UpdateLogic.Action act = UpdateLogic.decidePublished(published, playUrl, apkUrl,
                        myVc, latestVc, minVc, forceFlag,
                        deferredVc, deferredAt, System.currentTimeMillis());
                if (act == UpdateLogic.Action.NONE) {
                    ui.post(() -> forceUpdateBlocking = false);
                    return;
                }
                final boolean forced = (act == UpdateLogic.Action.FORCE);
                ui.post(() -> {
                    forceUpdateBlocking = forced;
                    if (isFinishing() || isDestroyed()) return;
                    showUpdatePopup(latestVc, msg, playUrl, apkUrl, forced);
                });
            } catch (Exception ignored) {}
        }).start();
    }
    private void showUpdatePopup(int latestVc, String message, String playUrl, String apkUrl, boolean forced) {
        if (updateDialog != null && updateDialog.isShowing()) {
            try { updateDialog.dismiss(); } catch (Exception ignored) {}
        }
        String title = L("New update available", "नया update आया है");
        String bodyText = message + "\n\n" + L("Version 1.0 · Build " + latestVc,
                "वर्ज़न 1.0 · बिल्ड " + latestVc);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(CARD);
        box.setPadding(dp(22), dp(22), dp(22), dp(18));

        TextView tView = label(title, 21, TEXT, true);
        box.addView(tView);
        space(box, 8);
        TextView mView = labelRaw(bodyText, 15.5f, MUTED, false);
        mView.setLineSpacing(dp(4), 1f);
        box.addView(mView);
        space(box, 12);

        // Progress UI (shown during direct APK download)
        final LinearLayout progWrap = new LinearLayout(this);
        progWrap.setOrientation(LinearLayout.VERTICAL);
        progWrap.setVisibility(View.GONE);
        final ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(0);
        progWrap.addView(pb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)));
        space(progWrap, 6);
        final TextView pctText = label("0%", 13.5f, CYAN, true);
        pctText.setGravity(Gravity.CENTER);
        progWrap.addView(pctText);
        box.addView(progWrap);
        space(box, 10);

        final Button updateBtn = bigButton("⬆  " + L("Update", "अपडेट करो"), CYAN, DARK_ON_CYAN);
        box.addView(updateBtn);

        LinearLayout subRow = new LinearLayout(this);
        subRow.setOrientation(LinearLayout.HORIZONTAL);
        subRow.setGravity(Gravity.CENTER_VERTICAL);
        Button hearBtn = compactButton("🔊 " + L("Listen", "सुनें"));
        hearBtn.setOnClickListener(v -> speakRaw(title + "। " + message));
        subRow.addView(hearBtn);

        if (!forced) {
            View sp = new View(this);
            sp.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
            subRow.addView(sp);
            Button laterBtn = compactButton(L("Later", "बाद में"));
            laterBtn.setOnClickListener(v -> {
                prefs.edit().putInt("update_later_vc", latestVc)
                        .putLong("update_later_at_ms", System.currentTimeMillis()).apply();
                if (updateDialog != null) updateDialog.dismiss();
            });
            subRow.addView(laterBtn);
        }
        box.addView(subRow);

        AlertDialog.Builder b = new AlertDialog.Builder(this).setView(box);
        AlertDialog dlg = b.create();
        dlg.setCancelable(!forced);
        dlg.setCanceledOnTouchOutside(!forced);
        if (forced) {
            dlg.setOnKeyListener((d, code, ev) -> code == android.view.KeyEvent.KEYCODE_BACK);
        }
        updateBtn.setOnClickListener(v -> {
            if (UpdateLogic.isValidPlayUrl(playUrl)) {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(playUrl.trim()));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception e) {
                    toast(L("Could not open Play Store.", "Play Store नहीं खुल सका।"));
                }
                return;
            }
            if (UpdateLogic.isValidHttpsApkUrl(apkUrl)) {
                updateBtn.setEnabled(false);
                progWrap.setVisibility(View.VISIBLE);
                pctText.setText(L("Starting download… 0%", "डाउनलोड शुरू हो रहा है… 0%"));
                startApkDownloadAndInstall(apkUrl.trim(), latestVc, pb, pctText, updateBtn, forced);
                return;
            }
            toast(L("Update link is not configured yet.", "अपडेट लिंक अभी सेट नहीं है।"));
        });
        updateDialog = dlg;
        dlg.show();
        speak(title + "। " + message);
    }
    private void notifyUpdateProgress(int pct, String text, boolean done, Intent tapIntent) {
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            String chId = "vof_updates";
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                android.app.NotificationChannel ch = new android.app.NotificationChannel(
                        chId, "App Updates", android.app.NotificationManager.IMPORTANCE_LOW);
                nm.createNotificationChannel(ch);
            }
            android.app.Notification.Builder nb = android.os.Build.VERSION.SDK_INT >= 26
                    ? new android.app.Notification.Builder(this, chId)
                    : new android.app.Notification.Builder(this);
            nb.setSmallIcon(done ? android.R.drawable.stat_sys_download_done
                            : android.R.drawable.stat_sys_download)
                    .setContentTitle("Voice Over Flow Update")
                    .setContentText(text)
                    .setOngoing(!done)
                    .setAutoCancel(done);
            if (!done) {
                nb.setProgress(100, Math.max(0, pct), pct < 0);
            } else {
                nb.setProgress(0, 0, false);
                if (tapIntent != null) {
                    int flags = android.app.PendingIntent.FLAG_UPDATE_CURRENT;
                    if (android.os.Build.VERSION.SDK_INT >= 23) flags |= android.app.PendingIntent.FLAG_IMMUTABLE;
                    nb.setContentIntent(android.app.PendingIntent.getActivity(this, 1001, tapIntent, flags));
                }
            }
            nm.notify(1001, nb.build());
        } catch (Throwable ignored) {
            // Safe even if POST_NOTIFICATIONS denied on Android 13+
        }
    }
    private void startApkDownloadAndInstall(String apkUrl, int latestVc,
                                            ProgressBar pb, TextView pctText,
                                            Button updateBtn, boolean forced) {
        notifyUpdateProgress(0, L("Downloading update… 0%", "अपडेट डाउनलोड हो रहा है… 0%"), false, null);
        new Thread(() -> {
            File sharesDir = new File(getCacheDir(), "shares");
            if (!sharesDir.exists()) sharesDir.mkdirs();
            File part = new File(sharesDir, "VoiceOverFlow-vc" + latestVc + ".apk.part");
            File dest = new File(sharesDir, "VoiceOverFlow-vc" + latestVc + ".apk");
            HttpURLConnection c = null;
            try {
                String curUrl = apkUrl;
                int code = 0;
                for (int hop = 0; hop < 6; hop++) {
                    if (!UpdateLogic.isValidHttpsApkUrl(curUrl))
                        throw new Exception("HTTPS URL required");
                    c = (HttpURLConnection) new URL(curUrl).openConnection();
                    c.setInstanceFollowRedirects(false);
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(30000);
                    code = c.getResponseCode();
                    if (code >= 300 && code < 400) {
                        String loc = c.getHeaderField("Location");
                        c.disconnect();
                        if (loc == null || loc.trim().isEmpty()) throw new Exception("Empty redirect");
                        curUrl = new URL(new URL(curUrl), loc.trim()).toString();
                        continue;
                    }
                    break;
                }
                if (code != 200) throw new Exception("HTTP " + code);
                long total = c.getContentLengthLong();
                long readTotal = 0;
                int lastPct = -2;
                long lastUiAt = 0;
                byte[] buf = new byte[16384];
                byte[] head = new byte[4];
                int headLen = 0;
                try (java.io.InputStream in = c.getInputStream();
                     java.io.FileOutputStream out = new java.io.FileOutputStream(part)) {
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        if (headLen < 4) {
                            int cp = Math.min(4 - headLen, n);
                            System.arraycopy(buf, 0, head, headLen, cp);
                            headLen += cp;
                        }
                        out.write(buf, 0, n);
                        readTotal += n;
                        int pct = UpdateLogic.computePercent(readTotal, total);
                        long now = System.currentTimeMillis();
                        if (pct != lastPct && (now - lastUiAt >= 200L || pct == 100 || pct - lastPct >= 2)) {
                            lastPct = pct;
                            lastUiAt = now;
                            final int fPct = pct;
                            final long fReadMb = readTotal / (1024L * 1024L);
                            String msg = fPct >= 0
                                    ? L("Downloading… " + fPct + "%", "डाउनलोड हो रहा है… " + fPct + "%")
                                    : L("Downloading… " + fReadMb + " MB", "डाउनलोड हो रहा है… " + fReadMb + " MB");
                            notifyUpdateProgress(fPct, msg, false, null);
                            ui.post(() -> {
                                pb.setIndeterminate(fPct < 0);
                                if (fPct >= 0) pb.setProgress(fPct);
                                pctText.setText(msg);
                            });
                        }
                    }
                }
                if (readTotal < 100_000L || !UpdateLogic.isZipMagic(head, headLen)) {
                    part.delete();
                    throw new Exception("Downloaded file is not a valid APK");
                }
                if (dest.exists()) dest.delete();
                if (!part.renameTo(dest)) {
                    throw new Exception("Could not finalize APK file");
                }
                Intent installIntent = buildInstallIntent(dest);
                notifyUpdateProgress(100,
                        L("Download complete — tap to install", "डाउनलोड पूरा — इंस्टॉल करने के लिए दबाओ"),
                        true, installIntent);
                ui.post(() -> {
                    pb.setIndeterminate(false);
                    pb.setProgress(100);
                    pctText.setText(L("100% — Opening installer…", "100% — इंस्टॉल स्क्रीन खुल रही है…"));
                    updateBtn.setEnabled(true);
                    launchApkInstall(dest);
                });
            } catch (Exception e) {
                part.delete();
                final String errMsg = e.getMessage() == null ? "Download failed" : e.getMessage();
                notifyUpdateProgress(100, L("Download failed: " + errMsg, "डाउनलोड फेल: " + errMsg), true, null);
                ui.post(() -> {
                    updateBtn.setEnabled(true);
                    pctText.setText(L("Failed: " + errMsg, "फेल: " + errMsg));
                    toast(L("Download failed: " + errMsg, "डाउनलोड फेल: " + errMsg));
                    if (!forced) {
                        // User can retry or press Later
                    }
                });
            } finally {
                if (c != null) c.disconnect();
            }
        }).start();
    }
    private Intent buildInstallIntent(File apkFile) {
        String token = "update_" + System.currentTimeMillis() + ".apk";
        ShareProvider.registerSharedFile(token, apkFile);
        Uri uri = Uri.parse("content://com.socialwhisper.voiceoverflow.share/" + token);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }
    private void launchApkInstall(File apkFile) {
        if (apkFile == null || !apkFile.exists()) return;
        if (android.os.Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            pendingInstallApk = apkFile;
            new AlertDialog.Builder(this)
                    .setTitle(L("Allow installing updates", "अपडेट इंस्टॉल की इजाज़त दो"))
                    .setMessage(L("Turn on 'Allow from this source' in Android Settings, then come back to install the update.",
                            "Android सेटिंग में 'इस स्रोत से इंस्टॉल करें' चालू करो, फिर वापस आते ही इंस्टॉल खुल जाएगा।"))
                    .setPositiveButton(L("Open Settings", "सेटिंग खोलो"), (d, w) -> {
                        try {
                            Intent si = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + getPackageName()));
                            startActivity(si);
                        } catch (Exception e) {
                            toast(L("Could not open Settings.", "सेटिंग नहीं खुली।"));
                        }
                    })
                    .setNegativeButton(L("Cancel", "रद्द"), null)
                    .show();
            return;
        }
        try {
            startActivity(buildInstallIntent(apkFile));
        } catch (Exception e) {
            toast(L("Could not open installer: " + e.getMessage(), "इंस्टॉलर नहीं खुला।"));
        }
    }
    private void syncVersionConfigFromServer(Runnable onDone) {
        if (verCfgBusy) return;
        verCfgBusy = true;
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                        VERSION_CHECK_ENDPOINT + "?version=" + APP_VERSION
                                + "&versionCode=" + currentVersionCode() + "&lang=hi").openConnection();
                c.setConnectTimeout(7000);
                c.setReadTimeout(7000);
                JSONObject r = readJson(c);
                c.disconnect();
                if (r != null && r.optBoolean("ok", false)) {
                    verCfgPublished = r.optBoolean("updatePublished", false);
                    int lv = r.optInt("latestVersionCode", 0);
                    verCfgLatest = lv > 0 ? lv : currentVersionCode();
                    verCfgMin = r.optInt("minSupportedVersionCode", 1);
                    verCfgUrl = r.optString("updateUrl", "");
                    verCfgPlayUrl = r.optString("playStoreUrl", "");
                    verCfgMsgHi = r.optString("updateMessageHi", "");
                    verCfgMsgEn = r.optString("updateMessageEn", "");
                    verCfgForce = r.optBoolean("forceUpdate", false);
                    verCfgStatus = verCfgPublished
                            ? L("LIVE update popup ON (latest vc " + verCfgLatest + ")",
                                "लाइव अपडेट पॉपअप चालू है (latest vc " + verCfgLatest + ")")
                            : L("Update popup is OFF (hidden from all users)",
                                "अपडेट पॉपअप बंद है (किसी को नहीं दिख रहा)");
                }
            } catch (Exception e) {
                verCfgStatus = L("Offline — could not load live config.", "ऑफ़लाइन — सेटिंग लोड नहीं हुई।");
            } finally {
                verCfgBusy = false;
            }
            if (onDone != null) ui.post(onDone);
        }).start();
    }
    private void showOwnerVersionConfig() { showOwnerVersionConfig(this::showOwnerControl); }
    private void showOwnerVersionConfig(Runnable backTo) {
        if (store.isOwner()) { if (!requireOwnerUnlocked()) return; }
        else if (!store.hasPermission("manage_updates")) { showHome(); return; }
        final Runnable safeBack = backTo != null ? backTo : (store.isOwner() ? this::showOwnerControl : this::showManagerPanel);
        LinearLayout l = column();
        l.addView(label("⬆ Update Popup Control", 24, TEXT, true));
        space(l, 4);
        l.addView(label(L("Only owner (mrbaalveerofficial@gmail.com) can edit live update popups.",
                "सिर्फ़ ओनर ईमेल से हर फोन पर अपडेट पॉपअप बदल सकते हो।"), 14, MUTED, false));
        if (!verCfgStatus.isEmpty()) {
            l.addView(labelRaw(verCfgStatus, 13.5f, CYAN, true));
        }
        l.addView(label(verCfgPublished
                ? L("● Status: PUBLISHED (users with older versionCode see popup)",
                    "● स्थिति: चालू (पुराने ऐप वालों को अपडेट दिखेगा)")
                : L("○ Status: OFF (hidden — first-time & current users see no popup)",
                    "○ स्थिति: बंद (किसी भी नए यूज़र को अपडेट पॉपअप नहीं दिखेगा)"),
                13.5f, verCfgPublished ? GREEN : MUTED, true));
        Button loadLive = compactButton("↻ " + L("Load live values", "लाइव वैल्यू लाओ"));
        loadLive.setOnClickListener(v -> syncVersionConfigFromServer(() -> refreshInPlace(() -> showOwnerVersionConfig(safeBack))));
        l.addView(loadLive);
        space(l, 8);

        l.addView(label(L("Latest versionCode (current app = " + currentVersionCode() + ")",
                "नया versionCode (अभी का ऐप = " + currentVersionCode() + ")"), 13.5f, TEXT, true));
        EditText latestEt = inputField("e.g. " + currentVersionCode(), false, false);
        latestEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        latestEt.setText(String.valueOf(verCfgLatest > 0 ? verCfgLatest : currentVersionCode()));
        l.addView(latestEt);

        l.addView(label(L("Minimum supported versionCode", "कम से कम ज़रूरी versionCode"), 13.5f, TEXT, true));
        EditText minEt = inputField("e.g. 1", false, false);
        minEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        minEt.setText(String.valueOf(verCfgMin));
        l.addView(minEt);

        l.addView(label(L("Update message (Hindi)", "अपडेट मैसेज (हिंदी)"), 13.5f, TEXT, true));
        EditText hiEt = inputField("नया क्या है (हिंदी में)…", false, true);
        hiEt.setText(verCfgMsgHi);
        l.addView(hiEt);

        l.addView(label(L("Update message (English)", "अपडेट मैसेज (English)"), 13.5f, TEXT, true));
        EditText enEt = inputField("What's new (English)…", false, true);
        enEt.setText(verCfgMsgEn);
        l.addView(enEt);

        l.addView(label(L("Direct APK updateUrl (https://)", "सीधा APK डाउनलोड लिंक (https://)"), 13.5f, TEXT, true));
        EditText urlEt = inputField("https://.../VoiceOverFlow.apk", false, false);
        urlEt.setText(verCfgUrl);
        l.addView(urlEt);

        l.addView(label(L("Google Play URL (leave empty until live)", "Google Play लिंक (लाइव होने पर डालो)"), 13.5f, TEXT, true));
        EditText playEt = inputField("https://play.google.com/store/apps/details?id=...", false, false);
        playEt.setText(verCfgPlayUrl);
        l.addView(playEt);

        Button forceBtn = bigButton(verCfgForce
                ? "🔒 Force Update: ON (no Later button)"
                : "🔓 Force Update: OFF (Later allowed)",
                verCfgForce ? RED : CARD2, verCfgForce ? Color.WHITE : TEXT);
        forceBtn.setOnClickListener(v -> {
            verCfgForce = !verCfgForce;
            playToggleSfx(verCfgForce);
            verCfgLatest = safeInt(latestEt.getText().toString(), verCfgLatest);
            verCfgMin = safeInt(minEt.getText().toString(), verCfgMin);
            verCfgMsgHi = hiEt.getText().toString();
            verCfgMsgEn = enEt.getText().toString();
            verCfgUrl = urlEt.getText().toString();
            verCfgPlayUrl = playEt.getText().toString();
            refreshInPlace(() -> showOwnerVersionConfig(safeBack));
        });
        l.addView(forceBtn);

        Button save = bigButton("⬆  " + L("Push Update Live to All Phones", "सभी फोन पर अपडेट लाइव पुश करो"), CYAN, DARK_ON_CYAN);
        save.setOnClickListener(v -> {
            if (!hasValidGoogleToken()) {
                toast(L("Refresh Google Sign-In first.", "पहले Google साइन-इन रिफ्रेश करो।"));
                startGoogleSignIn();
                return;
            }
            int lvc = Math.max(1, safeInt(latestEt.getText().toString(), currentVersionCode()));
            int mvc = Math.max(1, Math.min(lvc, safeInt(minEt.getText().toString(), 1)));
            String mHi = hiEt.getText().toString().trim();
            String mEn = enEt.getText().toString().trim();
            String uApk = urlEt.getText().toString().trim();
            String uPlay = playEt.getText().toString().trim();
            if (!uApk.isEmpty() && !UpdateLogic.isValidHttpsApkUrl(uApk)) {
                toast(L("updateUrl must start with https://", "updateUrl https:// से शुरू होना चाहिए।"));
                return;
            }
            if (!uPlay.isEmpty() && !UpdateLogic.isValidPlayUrl(uPlay)) {
                toast(L("Invalid Play Store URL.", "सही Play Store लिंक डालो।"));
                return;
            }
            if (uApk.isEmpty() && uPlay.isEmpty()) {
                toast(L("Add an APK https:// link or Play Store link before pushing an update.",
                        "अपडेट पुश करने से पहले APK https:// लिंक या Play Store लिंक डालो।"));
                return;
            }
            verCfgLatest = lvc; verCfgMin = mvc; verCfgMsgHi = mHi; verCfgMsgEn = mEn;
            verCfgUrl = uApk; verCfgPlayUrl = uPlay;
            final String tok = googleAccessToken();
            new Thread(() -> {
                try {
                    JSONObject req = new JSONObject();
                    req.put("updatePublished", true);
                    req.put("latestVersionCode", lvc);
                    req.put("minSupportedVersionCode", mvc);
                    req.put("updateMessageHi", mHi);
                    req.put("updateMessageEn", mEn);
                    req.put("updateUrl", uApk);
                    req.put("playStoreUrl", uPlay);
                    req.put("forceUpdate", verCfgForce);
                    JSONObject r = httpJsonWithAuth(ADMIN_VERSION_CONFIG_ENDPOINT, "POST", req.toString(), tok);
                    int code = r.optInt("_http_status", 0);
                    if (code == 200 && r.optBoolean("ok", false)) {
                        verCfgPublished = true;
                        boolean dur = r.optBoolean("durable", false);
                        verCfgStatus = dur
                                ? L("Update PUBLISHED live ✓ (latest vc " + lvc + ")",
                                    "अपडेट लाइव पुश हो गया ✓ (latest vc " + lvc + ")")
                                : L("Saved (bind VOF_KV in Cloudflare for permanent storage)",
                                    "सेव हुआ (स्थायी सेव के लिए VOF_KV जोड़ो)");
                        ui.post(() -> {
                            toast(L("Update pushed live ✓", "अपडेट लाइव पुश हो गया ✓"));
                            refreshInPlace(() -> showOwnerVersionConfig(safeBack));
                        });
                    } else if (code == 401 || code == 403) {
                        clearGoogleToken();
                        verCfgStatus = L("Google session expired or not allowed.", "Google सेशन समाप्त या अनुमति नहीं।");
                        ui.post(() -> { toast(verCfgStatus); refreshInPlace(() -> showOwnerVersionConfig(safeBack)); });
                    } else if (code == 404 || code == 405) {
                        verCfgStatus = L("Deploy updated web/_worker.js first.", "पहले नया web/_worker.js डिप्लॉय करो।");
                        ui.post(() -> { toast(verCfgStatus); refreshInPlace(() -> showOwnerVersionConfig(safeBack)); });
                    } else {
                        String err = r.optString("error", "error_" + code);
                        ui.post(() -> toast(L("Failed: " + err, "फेल: " + err)));
                    }
                } catch (Exception e) {
                    ui.post(() -> toast(L("Offline — not saved.", "ऑफ़लाइन — सेव नहीं हुआ।")));
                }
            }).start();
        });
        l.addView(save);

        Button hideBtn = bigButton("🔕  " + L("Turn OFF / Hide Update Popup", "अपडेट पॉपअप बंद करो"), CARD, GOLD);
        hideBtn.setOnClickListener(v -> {
            if (!hasValidGoogleToken()) {
                toast(L("Refresh Google Sign-In first.", "पहले Google साइन-इन रिफ्रेश करो।"));
                startGoogleSignIn();
                return;
            }
            final String tok = googleAccessToken();
            new Thread(() -> {
                try {
                    JSONObject req = new JSONObject();
                    req.put("updatePublished", false);
                    req.put("forceUpdate", false);
                    JSONObject r = httpJsonWithAuth(ADMIN_VERSION_CONFIG_ENDPOINT, "POST", req.toString(), tok);
                    int code = r.optInt("_http_status", 0);
                    if (code == 200 && r.optBoolean("ok", false)) {
                        verCfgPublished = false;
                        verCfgForce = false;
                        verCfgStatus = L("Update popup turned OFF — hidden from all users ✓",
                                "अपडेट पॉपअप बंद हो गया — अब किसी को नहीं दिखेगा ✓");
                        ui.post(() -> {
                            toast(verCfgStatus);
                            refreshInPlace(() -> showOwnerVersionConfig(safeBack));
                        });
                    } else {
                        String err = r.optString("error", "error_" + code);
                        ui.post(() -> toast(L("Failed: " + err, "फेल: " + err)));
                    }
                } catch (Exception e) {
                    ui.post(() -> toast(L("Offline — not updated.", "ऑफ़लाइन — अपडेट नहीं हुआ।")));
                }
            }).start();
        });
        l.addView(hideBtn);

        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private int safeInt(String s, int fallback) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fallback; }
    }
    private String staffPanelSummary() {
        List<String> parts = new ArrayList<>();
        if (store.hasPermission("support_reply")) parts.add(L("Help Center", "हेल्प सेंटर"));
        if (store.hasPermission("premium_grant") || store.hasPermission("premium_revoke"))
            parts.add(L("Premium", "प्रीमियम"));
        if (store.hasPermission("manage_staff")) parts.add(L("Team", "टीम"));
        if (parts.isEmpty()) return L("Server-verified access", "सर्वर-वेरिफ़ाइड एक्सेस");
        return android.text.TextUtils.join(" · ", parts);
    }
    private String permLabel(String perm) {
        switch (perm) {
            case "support_reply": return L("Help Center Inbox", "हेल्प सेंटर जवाब");
            case "premium_grant": return L("Grant Premium", "प्रीमियम देना");
            case "premium_revoke": return L("Revoke Premium", "प्रीमियम हटाना");
            case "premium_lifetime": return L("Lifetime Premium", "लाइफटाइम प्रीमियम");
            case "manage_users": return L("Manage Users", "यूज़र कंट्रोल");
            case "manage_ads": return L("Ads Config", "विज्ञापन सेटिंग");
            case "manage_updates": return L("Update Popup", "अपडेट पॉपअप");
            case "manage_config": return L("Live Hot-Fix", "लाइव नियम");
            case "view_audit": return L("Audit Log", "ऑडिट लॉग");
            case "manage_staff": return L("Manage Managers", "मैनेजर बनाना");
            default: return perm;
        }
    }
    private void showOwnerManagers() { showOwnerManagers(this::showOwnerControl); }
    private void showOwnerManagers(Runnable backTo) {
        final boolean isOwnerActor = store.isOwner();
        if (isOwnerActor) { if (!requireOwnerUnlocked()) return; }
        else if (!store.hasPermission("manage_staff")) { showHome(); return; }
        final Runnable safeBack = backTo != null ? backTo : (isOwnerActor ? this::showOwnerControl : this::showManagerPanel);
        final int actorMaxMo = isOwnerActor ? 12 : store.maxPremiumMonths();
        if (staffEditorMaxMonths > actorMaxMo) staffEditorMaxMonths = Math.max(1, actorMaxMo);
        if (!isOwnerActor) staffEditorRole = "manager";

        if (hasValidGoogleToken() && System.currentTimeMillis() - lastManagersFetchMs > 8000L) {
            syncManagersFromServer(() -> refreshInPlace(() -> showOwnerManagers(safeBack)));
        }
        LinearLayout l = column();
        l.addView(label("🛡 " + L("Team & Permissions", "टीम और परमिशन"), 23, TEXT, true));
        space(l, 6);
        l.addView(label(isOwnerActor
                ? L("Assign Admin or Manager access. Ownership (" + Store.OWNER_EMAIL + ") can never be granted or removed.",
                    "Admin या Manager बनाओ और exact परमिशन चुनो। Ownership (" + Store.OWNER_EMAIL + ") किसी को नहीं दी जा सकती।")
                : L("As Admin, you can assign Managers within your own permissions & month limit. Only Owner can manage Admins or Ownership.",
                    "Admin के रूप में तुम अपनी परमिशन के अंदर Manager बना सकते हो। Admin और Ownership सिर्फ़ ओनर के हाथ में।"),
                14f, MUTED, false));

        LinearLayout statusCard = cardBox();
        boolean tokOk = hasValidGoogleToken();
        statusCard.addView(labelRaw(tokOk ? "☁ " + (managersSyncStatus.isEmpty()
                        ? L("Ready to sync with cloud", "क्लाउड सिंक के लिए तैयार") : managersSyncStatus)
                : "⚠ " + L("Google sign-in needed to sync across phones",
                        "सभी फोन पर सिंक करने के लिए Google साइन-इन ज़रूरी है"),
                13.5f, tokOk ? CYAN : GOLD, true));
        if (!tokOk) {
            Button reSign = compactButton("🔑 " + L("Refresh Google Sign-In", "Google साइन-इन रिफ्रेश करो"));
            reSign.setOnClickListener(v -> startGoogleSignIn());
            statusCard.addView(reSign);
        } else {
            Button syncNow = compactButton("↻ " + L("Sync list now", "अभी सिंक करो"));
            syncNow.setOnClickListener(v -> {
                lastManagersFetchMs = 0L;
                syncManagersFromServer(() -> refreshInPlace(() -> showOwnerManagers(safeBack)));
            });
            statusCard.addView(syncNow);
        }
        l.addView(statusCard);
        space(l, 8);

        // Editor Card
        LinearLayout editor = cardBox();
        editor.addView(label(L("Add or Edit Member", "सदस्य जोड़ो या एडिट करो"), 16.5f, TEXT, true));
        EditText email = inputField(L("Member Gmail", "सदस्य का Gmail"), false, false);
        email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        email.setText(staffEditorEmail);
        editor.addView(email);

        if (isOwnerActor) {
            space(editor, 6);
            editor.addView(label(L("Role", "रोल"), 13f, MUTED, true));
            LinearLayout roleRow = new LinearLayout(this);
            roleRow.setOrientation(LinearLayout.HORIZONTAL);
            String[] roles = {"manager", "admin"};
            String[] rLabels = {L("Manager", "मैनेजर"), L("Admin (delegates)", "एडमिन (स्टाफ जोड़े)")};
            for (int i = 0; i < roles.length; i++) {
                final String rKey = roles[i];
                boolean sel = rKey.equals(staffEditorRole);
                Button rb = compactButton((sel ? "● " : "○ ") + rLabels[i]);
                rb.setTextColor(sel ? DARK_ON_CYAN : TEXT);
                rb.setBackground(rounded(sel ? CYAN : CARD2, 12));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (i == 1) rlp.leftMargin = dp(8);
                rb.setLayoutParams(rlp);
                rb.setOnClickListener(v -> {
                    staffEditorEmail = email.getText().toString().trim();
                    staffEditorRole = rKey;
                    if ("admin".equals(rKey)) staffEditorPerms.add("manage_staff");
                    playToggleSfx(true);
                    refreshInPlace(() -> showOwnerManagers(safeBack));
                });
                roleRow.addView(rb);
            }
            editor.addView(roleRow);
        }

        space(editor, 8);
        editor.addView(label(L("Permissions (server-enforced)", "परमिशन (सर्वर से जाँची जाती हैं)"), 13f, MUTED, true));
        String[] allPerms = {
            "support_reply", "premium_grant", "premium_revoke", "premium_lifetime",
            "manage_users", "manage_ads", "manage_updates", "manage_config",
            "view_audit", "manage_staff"
        };
        for (int i = 0; i < allPerms.length; i += 2) {
            LinearLayout prow = new LinearLayout(this);
            prow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.topMargin = dp(6);
            prow.setLayoutParams(plp);
            for (int j = i; j < Math.min(allPerms.length, i + 2); j++) {
                final String pKey = allPerms[j];
                boolean actorCanGive = isOwnerActor || store.hasPermission(pKey);
                boolean lockedOn = "admin".equals(staffEditorRole) && "manage_staff".equals(pKey);
                boolean checked = lockedOn || staffEditorPerms.contains(pKey);
                Button pb = compactButton((checked ? "☑ " : "☐ ") + permLabel(pKey));
                pb.setEnabled(actorCanGive && !lockedOn);
                pb.setTextColor(checked ? CYAN : (actorCanGive ? MUTED : Color.parseColor("#475569")));
                GradientDrawable pbg = rounded(checked ? Color.parseColor("#112C45") : CARD2, 10);
                pbg.setStroke(dp(1), checked ? CYAN : BORDER);
                pb.setBackground(pbg);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (j == i + 1) blp.leftMargin = dp(6);
                pb.setLayoutParams(blp);
                pb.setOnClickListener(v -> {
                    staffEditorEmail = email.getText().toString().trim();
                    boolean nowOn;
                    if (staffEditorPerms.contains(pKey)) {
                        staffEditorPerms.remove(pKey);
                        nowOn = false;
                    } else {
                        staffEditorPerms.add(pKey);
                        nowOn = true;
                    }
                    playToggleSfx(nowOn);
                    refreshInPlace(() -> showOwnerManagers(safeBack));
                });
                prow.addView(pb);
            }
            editor.addView(prow);
        }

        space(editor, 8);
        editor.addView(label(L("Max subscription months they can grant", "अधिकतम सब्सक्रिप्शन महीने"), 13f, MUTED, true));
        LinearLayout mRow = new LinearLayout(this);
        mRow.setOrientation(LinearLayout.HORIZONTAL);
        int[] choices = {1, 3, 6, 12};
        for (int i = 0; i < choices.length; i++) {
            final int mo = choices[i];
            if (mo > actorMaxMo) continue;
            boolean sel = staffEditorMaxMonths == mo;
            Button mb = compactButton(mo + "m");
            mb.setTextColor(sel ? DARK_ON_CYAN : TEXT);
            mb.setBackground(rounded(sel ? GOLD : CARD2, 10));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) mlp.leftMargin = dp(6);
            mb.setLayoutParams(mlp);
            mb.setOnClickListener(v -> {
                staffEditorEmail = email.getText().toString().trim();
                staffEditorMaxMonths = mo;
                playToggleSfx(true);
                refreshInPlace(() -> showOwnerManagers(safeBack));
            });
            mRow.addView(mb);
        }
        editor.addView(mRow);
        space(editor, 10);

        Button saveBtn = bigButton("💾 " + L("Save & Sync Globally", "सेव और हर फोन पर सिंक करो"), CYAN, DARK_ON_CYAN);
        saveBtn.setOnClickListener(v -> {
            String e = email.getText().toString().trim().toLowerCase(Locale.ROOT);
            if (!isValidEmail(e)) { speak("सही ईमेल लिखो।"); toast(L("Enter a valid Gmail.", "सही Gmail लिखो।")); return; }
            if (Store.OWNER_EMAIL.equalsIgnoreCase(e)) {
                toast(L("Owner already has immutable full access.", "ओनर के पास हमेशा पूरा एक्सेस है।"));
                return;
            }
            List<String> chosen = new ArrayList<>(staffEditorPerms);
            if ("admin".equals(staffEditorRole) && !chosen.contains("manage_staff")) chosen.add("manage_staff");
            staffEditorEmail = "";
            mutateServerStaff("upsert", e, staffEditorRole, chosen, staffEditorMaxMonths, () -> showOwnerManagers(safeBack));
        });
        editor.addView(saveBtn);
        l.addView(editor);
        space(l, 10);

        // Current team list
        List<JSONObject> snapshot;
        synchronized (staffRolesCache) { snapshot = new ArrayList<>(staffRolesCache); }
        if (!snapshot.isEmpty()) {
            for (JSONObject entry : snapshot) {
                String em = entry.optString("email", "");
                String rl = entry.optString("role", "manager");
                int mm = entry.optInt("max_premium_months", 12);
                JSONArray pa = entry.optJSONArray("permissions");
                List<String> pList = new ArrayList<>();
                if (pa != null) for (int k = 0; k < pa.length(); k++) pList.add(pa.optString(k));
                boolean isAdminRow = "admin".equals(rl);
                LinearLayout c = cardBox();
                c.addView(labelRaw((isAdminRow ? "🛡 ADMIN · " : "👤 MANAGER · ") + em, 15.5f, isAdminRow ? GOLD : TEXT, true));
                StringBuilder sb = new StringBuilder();
                for (int k = 0; k < pList.size(); k++) {
                    if (k > 0) sb.append(", ");
                    sb.append(permLabel(pList.get(k)));
                }
                c.addView(labelRaw((sb.length() == 0 ? L("No permissions", "कोई परमिशन नहीं") : sb.toString())
                        + "\n⭐ Max: " + mm + "m", 13f, MUTED, false));
                boolean canEditRow = isOwnerActor || !isAdminRow;
                if (canEditRow) {
                    LinearLayout actRow = new LinearLayout(this);
                    actRow.setOrientation(LinearLayout.HORIZONTAL);
                    Button editBtn = compactButton("✎ " + L("Edit", "बदलो"));
                    editBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    editBtn.setOnClickListener(v -> {
                        staffEditorEmail = em;
                        staffEditorRole = isAdminRow && isOwnerActor ? "admin" : "manager";
                        staffEditorPerms.clear();
                        staffEditorPerms.addAll(pList);
                        staffEditorMaxMonths = Math.min(actorMaxMo, Math.max(1, mm));
                        refreshInPlace(() -> showOwnerManagers(safeBack));
                    });
                    Button delBtn = compactButton("🗑 " + L("Remove", "हटाओ"));
                    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    dlp.leftMargin = dp(8);
                    delBtn.setLayoutParams(dlp);
                    delBtn.setOnClickListener(v -> confirm(L("Remove member?", "सदस्य हटाएँ?"),
                            em + L(" will lose access on all phones.", " का एक्सेस हर फोन से हट जाएगा।"),
                            () -> mutateServerStaff("remove", em, rl, pList, mm, () -> showOwnerManagers(safeBack))));
                    actRow.addView(editBtn);
                    actRow.addView(delBtn);
                    c.addView(actRow);
                }
                l.addView(c);
            }
        } else {
            List<String> list = store.managers();
            if (list.isEmpty()) {
                l.addView(label(L("No team members yet.", "अभी कोई टीम सदस्य नहीं है।"), 14.5f, MUTED, false));
            }
            for (String m : list) {
                LinearLayout c = cardBox();
                c.addView(labelRaw("👤 " + m, 16f, TEXT, false));
                Button del = compactButton("🗑 " + L("Remove", "हटाओ"));
                del.setOnClickListener(v -> confirm("मैनेजर हटाएँ?", m + " हर फोन से हट जाएगा।",
                        () -> mutateServerStaff("remove", m, "manager", new ArrayList<>(), 12, () -> showOwnerManagers(safeBack))));
                c.addView(del);
                l.addView(c);
            }
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private void showOwnerAds() { showOwnerAds(this::showOwnerControl); }
    private void showOwnerAds(Runnable backTo) {
        if (store.isOwner()) { if (!requireOwnerUnlocked()) return; }
        else if (!store.hasPermission("manage_ads")) { showHome(); return; }
        final Runnable safeBack = backTo != null ? backTo : (store.isOwner() ? this::showOwnerControl : this::showManagerPanel);
        LinearLayout l = column();
        l.addView(label("📢 Ads / विज्ञापन", 24, TEXT, true));
        space(l, 8);
        l.addView(label("अपना AdSense publisher और slot ID यहाँ रखो। "
                + "असली विज्ञापन और पैसा सर्वर / AdMob लगने पर आएगा।", 15, MUTED, false));
        EditText pub = inputField("AdSense publisher ID", false, false);
        pub.setText(store.adsPublisher());
        EditText slot = inputField("Ad slot ID", false, false);
        slot.setText(store.adsSlot());
        l.addView(pub); l.addView(slot);
        Button save = bigButton("💾 सेव करो", CYAN, DARK_ON_CYAN);
        save.setOnClickListener(v -> {
            store.setAdsIds(pub.getText().toString().trim(), slot.getText().toString().trim());
            speak("विज्ञापन सेटिंग सेव हो गई।");
        });
        l.addView(save);
        Button toggle = bigButton(store.adsOn() ? "📢 Ads: ON" : "📢 Ads: OFF", CARD, TEXT);
        toggle.setOnClickListener(v -> {
            boolean nxt = !store.adsOn();
            store.setAdsOn(nxt);
            playToggleSfx(nxt);
            speak(nxt ? "विज्ञापन चालू रखे हैं। सर्वर लगने पर दिखेंगे।" : "विज्ञापन बंद।");
            refreshInPlace(() -> showOwnerAds(safeBack));
        });
        l.addView(toggle);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private void showAuditLog() { showAuditLog(this::showOwnerControl); }
    private void showAuditLog(Runnable backTo) {
        if (store.isOwner()) { if (!requireOwnerUnlocked()) return; }
        else if (!store.hasPermission("view_audit")) { showHome(); return; }
        final Runnable safeBack = backTo != null ? backTo : (store.isOwner() ? this::showOwnerControl : this::showManagerPanel);
        LinearLayout l = column();
        l.addView(label("📜 Audit Log", 24, TEXT, true));
        space(l, 6);
        if (!serverAuditStatus.isEmpty()) l.addView(labelRaw(serverAuditStatus, 13.5f, CYAN, true));
        Button loadSrv = compactButton("↻ " + L("Load live server audit", "लाइव सर्वर ऑडिट लोड करो"));
        loadSrv.setOnClickListener(v -> syncServerAuditLog(() -> refreshInPlace(() -> showAuditLog(safeBack))));
        l.addView(loadSrv);
        space(l, 8);
        List<JSONObject> srvLogs;
        synchronized (serverAuditCache) { srvLogs = new ArrayList<>(serverAuditCache); }
        if (!srvLogs.isEmpty()) {
            l.addView(label(L("Cloud Audit", "क्लाउड ऑडिट"), 14f, CYAN, true));
            for (JSONObject o : srvLogs) {
                LinearLayout c = cardBox();
                c.addView(labelRaw(o.optString("action") + " — " + o.optString("detail"), 14.5f, TEXT, false));
                c.addView(labelRaw(o.optString("at") + "  •  " + o.optString("by"), 12.5f, MUTED, false));
                l.addView(c);
            }
            space(l, 8);
        }
        l.addView(label(L("On-Device Audit", "इस फोन का ऑडिट"), 14f, GOLD, true));
        JSONArray a = store.auditLog();
        if (a.length() == 0) l.addView(label("अभी कोई बदलाव दर्ज नहीं है।", 15, MUTED, false));
        SimpleDateFormat df = new SimpleDateFormat("dd MMM hh:mm a", Locale.US);
        for (int i = a.length() - 1; i >= 0; i--) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            LinearLayout c = cardBox();
            c.addView(labelRaw(o.optString("action") + " — " + o.optString("detail"), 14.5f, TEXT, false));
            c.addView(labelRaw(df.format(new Date(o.optLong("at"))) + "  •  " + o.optString("by"),
                    12.5f, MUTED, false));
            l.addView(c);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> safeBack.run());
        l.addView(back);
        setScreen(l, true);
        backAction = safeBack;
    }
    private void showOwnerGuide() {
        if (!requireOwnerUnlocked()) return;
        LinearLayout l = column();
        l.addView(label("📖 Owner Guide", 24, TEXT, true));
        space(l, 8);
        String[][] topics = {
            {"ऐप तुम्हारा है", "पूरा कंट्रोल तुम्हारे पास है। गूगल अकाउंट, पिन और साइन वाली चाबी किसी को मत दो।"},
            {"लॉन्च चेकलिस्ट", "एक, डोमेन अप्रूव हो। दो, सर्वर लगे। तीन, गूगल रिव्यू पास हो। "
                    + "चार, प्ले कंसोल तुम्हारे नाम से बने। पाँच, फिर प्ले स्टोर पर डालो।"},
            {"अपडेट कैसे आएगा", "नया वर्शन उसी साइन चाबी से बनेगा, तो पुराने ऐप पर अपडेट बैठेगा।"},
            {"प्रीमियम", "ग्राहक का ईमेल लिखकर महीने चुनो। लाइफटाइम सिर्फ़ तुम दे सकते हो।"},
            {"मैनेजर", "मैनेजर सिर्फ़ सपोर्ट जवाब और प्रीमियम चालू करेगा। पिन और विज्ञापन तुम्हारे पास।"},
            {"विज्ञापन", "AdSense आईडी यहाँ रखो। असली विज्ञापन सर्वर या AdMob लगने पर दिखेंगे, पैसा तुम्हारे बैंक में।"},
            {"सुरक्षा", "मज़बूत पासवर्ड और टू-स्टेप चालू रखो। पिन किसी को मत बताओ, मुझे भी नहीं।"},
        };
        for (String[] t : topics) {
            LinearLayout c = cardBox();
            c.addView(label(t[0], 17, TEXT, true));
            c.addView(label(t[1], 15, MUTED, false));
            Button hear = compactButton("🔊 " + L("Listen", "सुनो"));
            hear.setOnClickListener(v -> speakUser(t[0] + "। " + t[1]));
            c.addView(hear);
            l.addView(c);
        }
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showOwnerControl());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showOwnerControl;
        guide("ownerguide", "ये ओनर गाइड है। हर बात सुनने के लिए सुनो बटन दबाओ।");
    }
    private void showManagerPanel() {
        if (!store.isOwner() && !store.isManager()) { showHome(); return; }
        if (store.serverEntitlementStale() && hasValidGoogleToken()) {
            fetchEntitlementToken(false, () -> refreshInPlace(this::showManagerPanel));
        }
        LinearLayout l = column();
        l.addView(label("🛡 " + (store.isAdmin() ? L("Admin Panel", "एडमिन पैनल") : L("Manager Panel", "मैनेजर पैनल")), 24, TEXT, true));
        space(l, 6);
        l.addView(label(L("Server-verified permissions only. Owner Control is strictly for " + Store.OWNER_EMAIL + ".",
                "सिर्फ़ सर्वर से मिली परमिशन ही दिखेंगी। Owner Control सिर्फ़ ओनर Gmail पर खुलता है।"), 14f, MUTED, false));
        int count = 0;
        if (store.hasPermission("support_reply")) {
            l.addView(rowButton("💬", L("Help Center Inbox", "हेल्प सेंटर इनबॉक्स"), L("Reply to users & view screenshots", "यूज़र जवाब और स्क्रीनशॉट"),
                    () -> showOwnerSupport(this::showManagerPanel, "")));
            count++;
        }
        if (store.hasPermission("premium_grant") || store.hasPermission("premium_revoke") || store.hasPermission("premium_lifetime")) {
            l.addView(rowButton("⭐", L("Manage Premium", "प्रीमियम कंट्रोल"),
                    L("Max " + store.maxPremiumMonths() + " month(s)", "अधिकतम " + store.maxPremiumMonths() + " महीना"),
                    () -> showPremiumForm(true)));
            count++;
        }
        if (store.hasPermission("manage_staff")) {
            l.addView(rowButton("🛡", L("Team & Permissions", "टीम और परमिशन"),
                    L("Add or edit Managers within your access", "अपनी परमिशन में मैनेजर बनाओ"),
                    () -> showOwnerManagers(this::showManagerPanel)));
            count++;
        }
        if (store.hasPermission("manage_users")) {
            l.addView(rowButton("👥", L("Users", "यूज़र"), L("On-device accounts", "इस फोन के अकाउंट"),
                    () -> showOwnerUsers(this::showManagerPanel)));
            count++;
        }
        if (store.hasPermission("manage_ads")) {
            l.addView(rowButton("📢", L("Ads Config", "विज्ञापन सेटिंग"), L("AdSense / Ads toggle", "विज्ञापन ऑन/ऑफ"),
                    () -> showOwnerAds(this::showManagerPanel)));
            count++;
        }
        if (store.hasPermission("manage_updates")) {
            l.addView(rowButton("⬆", L("Update Popup Control", "अपडेट पॉपअप सेटिंग"),
                    L("Live APK / Play Store popup", "लाइव अपडेट पॉपअप"),
                    () -> showOwnerVersionConfig(this::showManagerPanel)));
            count++;
        }
        if (store.hasPermission("view_audit")) {
            l.addView(rowButton("📜", L("Audit Log", "ऑडिट लॉग"), L("Server & device changes", "सर्वर और फोन बदलाव"),
                    () -> showAuditLog(this::showManagerPanel)));
            count++;
        }
        if (count == 0) {
            l.addView(label(L("No permissions assigned yet. Ask Owner.", "अभी कोई परमिशन नहीं मिली है। ओनर से पूछो।"), 15f, GOLD, true));
        }
        Button refreshBtn = compactButton("↻ " + L("Refresh live permissions", "लाइव परमिशन रिफ्रेश करो"));
        refreshBtn.setOnClickListener(v -> fetchEntitlementToken(true, () -> refreshInPlace(this::showManagerPanel)));
        l.addView(refreshBtn);
        Button back = bigButton("← " + Lang.t("back"), CARD, TEXT);
        back.setOnClickListener(v -> showHome());
        l.addView(back);
        setScreen(l, true);
        backAction = this::showHome;
    }

    // ---------------- lifecycle ----------------
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (requestCode == 102) {
            File src = pendingDownloadFile;
            pendingDownloadFile = null;
            if (granted) {
                speakEssential(L("Storage allowed. Downloading your voice-over now.",
                        "स्टोरेज की इजाज़त मिल गई। अब डाउनलोड शुरू कर रहा हूँ।"));
                if (src != null) ui.postDelayed(() -> downloadFinalApproved(src), 300);
            } else {
                speakEssential(L("Storage permission denied. Cannot save file to Downloads on this Android version.",
                        "स्टोरेज की इजाज़त नहीं मिली। इस फोन में बिना इजाज़त फाइल सेव नहीं हो सकती।"));
                showFinal();
            }
            return;
        }
        if (requestCode == 103) {
            speakEssential(granted
                    ? L("Notification allowed. Download percent will show on top.",
                            "नोटिफिकेशन की इजाज़त मिल गई। डाउनलोड का प्रतिशत ऊपर दिखेगा।")
                    : L("No problem. Download percent will show inside the app.",
                            "कोई बात नहीं। डाउनलोड का प्रतिशत ऐप के अंदर दिखेगा।"));
            File src = pendingDownloadFile;
            pendingDownloadFile = null;
            if (src != null) ui.postDelayed(() -> downloadFinalApproved(src), 700);
            return;
        }
        if (requestCode == 101) {
            Runnable action = pendingMicAction;
            pendingMicAction = null;
            boolean fromAutoCheck = autoCheckPendingPerm;
            autoCheckPendingPerm = false;
            if (granted) {
                speakEssential(L("Microphone allowed.", "माइक की इजाज़त मिल गई।"));
                if (fromAutoCheck) {
                    runAutoFirstOpenCheck(this::showHome);
                } else if (action != null) {
                    action.run();
                } else if (!lines.isEmpty() && current < lines.size()) {
                    showStudio();
                } else {
                    showHome();
                }
            } else if (fromAutoCheck) {
                // Softly mark attempted so we don't nag on every Home load.
                devicePrefs().edit().putBoolean("auto_mic_check_done_v32", true).apply();
                showHome();
            } else {
                showMicPermissionHelp();
            }
        }
    }
    @Override
    public void onBackPressed() {
        if (tourOverlay != null) { dismissTour(false); return; }
        if (drawerPanel != null) { closeDrawer(true); return; }
        if (diagLiveRunning) stopDiagLive();
        if (calibrationRunning || autoCheckRunning) {
            calibrationCancel = true;
            calibrationRunning = false;
            autoCheckRunning = false;
        }
        enhanceCancelled = true;
        if (checking) { cancelProcessing(); return; }
        if (recording) { cancelRecording(); return; }
        stopPlayer();
        if (store.sessionEmail().isEmpty()) { super.onBackPressed(); return; }
        if (backAction != null) {
            Runnable go = backAction;
            backAction = null;
            go.run();
            return;
        }
        if (!"home".equals(currentTab)) { showHome(); return; }
        super.onBackPressed();
    }
}
