package com.socialwhisper.voiceoverflow;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;

/** A foreground approval belongs to one validated default network. */
final class OnlineAccess {
    interface Probe { boolean check(Network network) throws Exception; }
    interface Listener {
        void approved();
        void interrupted();
        void announceError();
    }
    static final String ERROR = "इंटरनेट या सर्वर से संपर्क नहीं हो रहा है। इंटरनेट चालू करके दोबारा कोशिश करो।";
    private final Activity activity;
    private final ConnectivityManager manager;
    private final Listener listener;
    private final Probe probe;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable poll = this::refresh;
    private boolean started, registered, checking, announced;
    private int generation;
    private Network current, approved;
    private AlertDialog barrier;
    private final ConnectivityManager.NetworkCallback changes = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network network) { main.post(OnlineAccess.this::changed); }
        @Override public void onLost(Network network) { main.post(OnlineAccess.this::changed); }
        @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
            main.post(OnlineAccess.this::changed);
        }
    };

    OnlineAccess(Activity activity, Listener listener, Probe probe) {
        this.activity = activity;
        this.listener = listener;
        this.probe = probe;
        manager = (ConnectivityManager)activity.getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    static boolean health(Network network) throws Exception {
        URL url = new URL("https://voiceoverflow.pages.dev/api/health");
        HttpURLConnection c = (HttpURLConnection)network.openConnection(url);
        try {
            c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(4000);
            c.setReadTimeout(4500);
            if (c.getResponseCode() != 200) return false;
            try (InputStream stream = c.getInputStream(); Scanner body = new Scanner(stream, "UTF-8")) {
                JSONObject status = new JSONObject(body.useDelimiter("\\A").next());
                return status.optBoolean("ok") && "voice-over-flow".equals(status.optString("service"));
            }
        } finally { c.disconnect(); }
    }

    private Network validated() {
        try {
            Network n = manager.getActiveNetwork();
            NetworkCapabilities caps = n == null ? null : manager.getNetworkCapabilities(n);
            return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ? n : null;
        } catch (RuntimeException unavailable) { return null; }
    }

    void start() {
        if (started) return;
        started = true;
        try { manager.registerDefaultNetworkCallback(changes); registered = true; }
        catch (RuntimeException unavailable) { registered = false; }
        refresh();
    }

    void stop() {
        started = false;
        generation++;
        current = approved = null;
        checking = announced = false;
        if (registered) {
            try { manager.unregisterNetworkCallback(changes); } catch (RuntimeException ignored) {}
            registered = false;
        }
        main.removeCallbacksAndMessages(null);
        dismiss();
    }

    boolean allowed() {
        if (!started) return false;
        changed();
        return approved != null;
    }
    boolean errorVisible() { return started && approved == null && !checking; }
    private void changed() {
        if (started && !java.util.Objects.equals(current, validated())) refresh();
    }
    private void refresh() {
        if (!started || activity.isFinishing() || activity.isDestroyed()) return;
        Network network = validated();
        if (checking && network != null && network.equals(current)) return;
        main.removeCallbacks(poll);
        final int request = ++generation;
        current = network;
        checking = network != null;
        if (network == null || !network.equals(approved)) block();
        if (!checking) { schedule(); return; }
        new Thread(() -> {
            boolean success;
            try { success = probe.check(network); } catch (Exception failure) { success = false; }
            final boolean ok = success;
            main.post(() -> {
                if (!started || request != generation || activity.isFinishing() || activity.isDestroyed()) return;
                checking = false;
                if (!network.equals(validated())) { refresh(); return; }
                if (ok) {
                    boolean resume = approved == null;
                    approved = network;
                    announced = false;
                    dismiss();
                    if (resume) listener.approved();
                } else block();
                schedule();
            });
        }, "foreground-approval").start();
    }
    private void schedule() {
        if (!started) return;
        main.removeCallbacks(poll);
        main.postDelayed(poll, approved != null && registered ? 60000L : 10000L);
    }
    private void dismiss() {
        if (barrier != null) { barrier.dismiss(); barrier = null; }
    }
    private void block() {
        boolean interrupt = approved != null;
        approved = null;
        if (interrupt) listener.interrupted();
        if (barrier == null) {
            barrier = new AlertDialog.Builder(activity)
                    .setTitle("Voice Over Flow")
                    .setMessage("")
                    .setCancelable(false)
                    .setPositiveButton("फिर कोशिश करो · Retry", null)
                    .setNegativeButton("बंद करें · Exit", null).create();
            barrier.show();
            barrier.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> refresh());
            barrier.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> activity.moveTaskToBack(true));
        }
        barrier.setMessage(checking ? "इंटरनेट जाँच रहे हैं…\nChecking connection…"
                : ERROR + "\n\nInternet and server approval required. Reconnect and retry.");
        barrier.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!checking);
        if (!checking && !announced) { announced = true; listener.announceError(); }
    }
}
