package com.socialwhisper.voiceoverflow;

import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35, manifest=Config.NONE, qualifiers="w320dp-h640dp-mdpi")
public class NavigationTest {
    MainActivity app;
    Object run(String method, Object... args) throws Exception {
        for (Method m : MainActivity.class.getDeclaredMethods()) {
            if (m.getName().equals(method) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(app, args);
            }
        }
        throw new NoSuchMethodException(method);
    }
    void set(String key, Object value) throws Exception {
        Field f = MainActivity.class.getDeclaredField(key);
        f.setAccessible(true);
        f.set(app, value);
    }
    @Before public void fixture() throws Exception {
        // Attach without starting real network, update, TTS or model initialization.
        app = Robolectric.buildActivity(MainActivity.class).get();
        Store store = new Store(app);
        store.signInGoogle("Creator", "creator@example.test", "");
        set("store", store);
        app.getSharedPreferences("vof_device", 0).edit()
            .putBoolean("auto_mic_check_done_v32",true)
            .putBoolean("tours_skipped_all_v33",true).commit();
        run("loadAccountPrefs");
    }
    View find(View v, String label) {
        if (v.getVisibility() != View.VISIBLE) return null;
        if (v instanceof Button && ((Button)v).getText().toString().equals(label)) return v;
        if (v instanceof TextView && ((TextView)v).getText().toString().contains(label)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup)v;
            for (int i=0;i<g.getChildCount();i++) {
                View result = find(g.getChildAt(i), label);
                if (result != null) return result;
            }
        }
        return null;
    }
    View require(String label) {
        View v = find(app.findViewById(android.R.id.content), label);
        assertNotNull(label,v);
        return v;
    }
    void click(String label) {
        View v = require(label);
        while(!v.isClickable() && v.getParent() instanceof View) v=(View)v.getParent();
        assertTrue(label, v.performClick());
    }
    @Test public void tools() throws Exception {
        run("showHome");
        click(Lang.t("tools"));
        click(Lang.t("duration"));
        app.onBackPressed();
        require(Lang.t("practice"));
        app.onBackPressed();
        require(Lang.t("add_script"));
    }
    Object get(String key) throws Exception {
        Field field = MainActivity.class.getDeclaredField(key);
        field.setAccessible(true);
        return field.get(app);
    }
    @Test public void scriptSetup() throws Exception {
        String draft = "आज की कहानी शुरू करते हैं";
        run("showAddScript",draft);
        click("Full");
        require("Lock full script");
        assertNull(find(app.findViewById(android.R.id.content),Lang.t("choose_lines")));
        click("Short");
        click("+");
        require("11 words");
        click(Lang.t("choose_lines"));
        app.onBackPressed();
        require(draft);
        click(Lang.t("mistake_scan"));
        app.onBackPressed();
        require(draft);
        click(Lang.t("snippets"));
        app.onBackPressed();
        require(draft);
    }
    @Test public void settings() throws Exception {
        for (String section : new String[]{"Mic & Recording","Voice, Text & Language","Tutorial & Help"}) {
            run("showSettings");
            click(section);
            app.onBackPressed();
            require("Mic & Recording");
            app.onBackPressed();
            require("Voice Over Flow");
        }
        run("showOwnerControl");
        require(Lang.t("add_script"));
    }
    @Test public void toolPages() throws Exception {
        for (String page : new String[]{"Practice","RoomCheck","Projects","Progress","HardWords"}) {
            run("show"+page);
            app.onBackPressed();
            require(Lang.t("duration"));
        }
    }
    @Test public void signedOutBack() throws Exception {
        ((Store)get("store")).signOut();
        run("showOtpVerifyScreen","creator@example.test","",60);
        app.onBackPressed();
        assertFalse(app.isFinishing());
        require("Voice Over Flow");
    }
    java.io.File wav(String name) throws Exception {
        java.io.File file = new java.io.File((java.io.File)run("takesDir"),name + ".wav");
        AudioUtil.writeWav(file,new byte[32000]);
        return file;
    }
    @SuppressWarnings("unchecked")
    java.util.List<java.io.File> studio(boolean full) throws Exception {
        ((org.robolectric.shadows.ShadowApplication)org.robolectric.shadow.api.Shadow.extract(app.getApplication())).grantPermissions(android.Manifest.permission.RECORD_AUDIO);
        java.util.List<java.io.File> files = (java.util.List<java.io.File>)get("fullTakes");
        set("numberedSession",full);
        set("lines",full ? java.util.Arrays.asList("एक दो तीन चार") : java.util.Arrays.asList("एक दो","तीन चार"));
        java.io.File first=wav("a"), second=wav("b");
        if(full) { files.add(first); files.add(second); }
        set("takes",full ? new java.io.File[]{second} : new java.io.File[]{first, second});
        set("current",full ? 0 : 1);
        set("lockedTakes",new boolean[2]);
        set("firstTry",new boolean[2]);
        set("failCounts",new int[2]);
        run("showStudio");
        return files;
    }
    @Test public void numbered() throws Exception {
        java.util.List<java.io.File> files = studio(true);
        require("Take #2");
        require("Hear transition");
        assertTrue(clickExactButton(app.findViewById(android.R.id.content), "Retake"));
        assertEquals(0,get("fullRetakeIndex"));
        click("Cancel Retake");
        assertEquals(-1,get("fullRetakeIndex"));
        java.io.File original = files.get(0);
        run("rememberFullEdit",0,null);
        files.remove(0);
        run("showStudio");
        click("Undo delete");
        assertEquals(original,files.get(0));
        java.io.File replacement = wav("replacement");
        run("rememberFullEdit",0,replacement);
        files.set(0,replacement);
        run("showStudio");
        click("Undo retake");
        assertEquals(original,files.get(0));
        assertEquals(2,files.size());
        assertFalse(replacement.exists());
        require("Produce Voice Over");
    }
    @Test public void review() throws Exception {
        studio(false);
        set("pendingTakeLine",1);
        set("pendingTakeFile",wav("candidate"));
        run("showTakeOptions","PASS","");
        require("Preview");
        require("Hear transition");
        assertEquals(View.VISIBLE,((View)get("micButton")).getVisibility());
        click("Retake");
        assertNull(get("pendingTakeFile"));
        run("showMyLines");
        app.onBackPressed();
        require("Hold");
        run("showFinal");
        assertFalse(require("Enhance").isEnabled());
        assertFalse(require("Noise Reduction").isEnabled());
        require("Coming Soon");
        click(Lang.t("report"));
        app.onBackPressed();
        require(Lang.t("download"));
        app.onBackPressed();
        require(Lang.t("add_script"));
    }
    boolean clickExactButton(View v, String label) {
        if (v.getVisibility() != View.VISIBLE) return false;
        if (v instanceof Button && ((Button)v).getText().toString().equals(label)) return v.performClick();
        if (v instanceof ViewGroup) {
            ViewGroup g=(ViewGroup)v;
            for (int i=0;i<g.getChildCount();i++) if (clickExactButton(g.getChildAt(i),label)) return true;
        }
        return false;
    }
    @Test public void publicLinks() throws Exception {
        ((Store)get("store")).signOut();
        run("showAuth");
        click(Lang.t("privacy"));
        require(Lang.t("hear"));
        app.onBackPressed();
        click(Lang.NAMES[Lang.current]);
        require(Lang.NAMES[1]);
        app.onBackPressed();
        require("Voice Over Flow");
    }
    @Test public void drawerAndHelp() throws Exception {
        run("showHome");
        run("showDrawer");
        assertNotNull(get("drawerPanel"));
        app.onBackPressed();
        assertNull(get("drawerPanel"));
        run("showSupport");
        require("Coming soon");
        click("Recording & Mic");
        android.app.AlertDialog dialog = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(dialog.isShowing());
        dialog.dismiss();
        app.onBackPressed();
        require(Lang.t("add_script"));
    }
    @Test public void hindiControls() throws Exception {
        Lang.current=1;
        studio(false);
        click("टैप");
        assertEquals(false, run("holdMode"));
        click("होल्ड");
        assertEquals(true, run("holdMode"));
        run("showTakeOptions","FAIL","");
        require("फिर भी रखो");
        require("सुनो");
    }
    @Test public void aboutLinks() throws Exception {
        run("showAbout");
        require("socialwhispercontact@gmail.com");
        String[] urls = {"https://facebook.com/SocialWhisperOfficial",
                "https://www.youtube.com/@SocialWhisper_Official",
                "https://www.instagram.com/social__whisper"};
        int index = 0;
        org.robolectric.shadows.ShadowActivity shadow = org.robolectric.shadow.api.Shadow.extract(app);
        for (String name : new String[]{"Facebook","YouTube","Instagram"}) {
            java.util.ArrayList<View> tiles = new java.util.ArrayList<>();
            app.findViewById(android.R.id.content).findViewsWithText(tiles, name, View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
            assertFalse(name, tiles.isEmpty());
            assertTrue(tiles.get(0).performClick());
            android.content.Intent launch = shadow.getNextStartedActivity();
            assertEquals(android.content.Intent.ACTION_VIEW,launch.getAction());
            assertEquals(urls[index++],launch.getDataString());
        }
        run("sendSupportEmail","General","",null);
        android.content.Intent chooser = shadow.getNextStartedActivity();
        android.content.Intent mail = chooser.getParcelableExtra(android.content.Intent.EXTRA_INTENT);
        assertTrue(mail.getDataString().startsWith("mailto:socialwhispercontact@gmail.com?"));
    }
    @Test public void onlineApproval() throws Exception {
        android.app.Activity screen = Robolectric.buildActivity(android.app.Activity.class).setup().get();
        android.net.ConnectivityManager cm = (android.net.ConnectivityManager)screen.getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
        org.robolectric.shadows.ShadowConnectivityManager shadow = org.robolectric.shadow.api.Shadow.extract(cm);
        android.net.Network n = cm.getActiveNetwork();
        assertNotNull(n);
        android.net.NetworkCapabilities caps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance();
        org.robolectric.shadows.ShadowNetworkCapabilities sc = org.robolectric.shadow.api.Shadow.extract(caps);
        sc.addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET);
        shadow.setNetworkCapabilities(n,caps);
        int[] events = new int[3];
        java.util.concurrent.atomic.AtomicBoolean server = new java.util.concurrent.atomic.AtomicBoolean();
        OnlineAccess gate = new OnlineAccess(screen, new OnlineAccess.Listener() {
            public void approved() { events[0]++; }
            public void interrupted() { events[1]++; }
            public void announceError() { events[2]++; }
        }, network -> server.get());
        gate.start();
        assertFalse(gate.allowed());
        assertTrue(gate.errorVisible());
        assertEquals(1,events[2]);
        sc.addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        assertFalse(gate.allowed());
        for (int i=0;i<100 && !gate.errorVisible();i++) {
            Thread.sleep(10);
            org.robolectric.shadows.ShadowLooper.getShadowMainLooper().idle();
        }
        assertTrue(gate.errorVisible());
        gate.stop();
        server.set(true);
        gate.start();
        for (int i=0;i<100 && !gate.allowed();i++) {
            Thread.sleep(10);
            org.robolectric.shadows.ShadowLooper.getShadowMainLooper().idle();
        }
        assertTrue(gate.allowed());
        assertEquals(1,events[0]);
        sc.removeCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        assertFalse(gate.allowed());
        assertEquals(1,events[1]);
        gate.stop();
    }
    @Test public void untimedAndStay() throws Exception {
        ((android.content.SharedPreferences)get("prefs")).edit().putBoolean("countdown",true).commit();
        studio(false);
        assertNull(find(app.findViewById(android.R.id.content),"words/min"));
        for (int i=0;i<2;i++) {
            app.onBackPressed();
            android.app.AlertDialog dialog = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
            assertTrue(dialog.isShowing());
            dialog.getButton(android.content.DialogInterface.BUTTON_NEGATIVE).performClick();
            dialog.dismiss();
            assertFalse(app.isFinishing());
        }
    }
    void checkSize(String label) {
        View root = app.findViewById(android.R.id.content);
        root.measure(View.MeasureSpec.makeMeasureSpec(320,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(640,View.MeasureSpec.EXACTLY));
        root.layout(0,0,320,640);
        View v = require(label);
        while (!v.isClickable() && v.getParent() instanceof View) v=(View)v.getParent();
        assertTrue(label + " width " + v.getWidth(), v.getWidth() >= 48);
        assertTrue(label + " height " + v.getHeight(), v.getHeight() >= 48);
        android.graphics.Rect bounds = new android.graphics.Rect();
        v.getDrawingRect(bounds);
        ((ViewGroup)root).offsetDescendantRectToMyCoords(v,bounds);
        assertTrue(label+" "+bounds,bounds.left>=0 && bounds.right<=320);
    }
    @Test public void narrowLayout() throws Exception {
        run("showHome");
        checkSize(Lang.t("add_script"));
        run("showSupport");
        checkSize("Send Email");
        run("showAddScript","एक दो तीन चार");
        checkSize("Normal");
        checkSize("+");
        studio(false);
        run("showTakeOptions","PASS","");
        checkSize("Preview");
        checkSize("Keep & finish");
        checkSize("Retake");
        assertTrue(((View)get("micButton")).getWidth()>=96);
    }
    @Test public void tabNavigation() throws Exception {
        run("showHome");
        click(Lang.t("previous"));
        assertEquals("previous",get("currentTab"));
        click(Lang.t("dictionary"));
        assertEquals("dictionary",get("currentTab"));
        click(Lang.t("snippets"));
        assertEquals("snippets",get("currentTab"));
        click("Help");
        assertEquals("support",get("currentTab"));
        app.onBackPressed();
        require(Lang.t("add_script"));
    }
    @Test public void transitionPlayback() throws Exception {
        java.util.List<java.io.File> files = studio(true);
        for (java.io.File f: files) {
            org.robolectric.shadows.ShadowMediaPlayer.addMediaInfo(
                org.robolectric.shadows.util.DataSource.toDataSource(f.getAbsolutePath()),
                new org.robolectric.shadows.ShadowMediaPlayer.MediaInfo(5000, 1));
        }
        click("Hear transition");
        require("Stop preview");
        android.media.MediaPlayer first = (android.media.MediaPlayer)get("player");
        assertNotNull(first);
        org.robolectric.shadows.ShadowLooper main = org.robolectric.shadows.ShadowLooper.getShadowMainLooper();
        main.idleFor(java.time.Duration.ofMillis(3200));
        assertNotNull(get("player"));
        assertNotSame(first,get("player"));
        main.idleFor(java.time.Duration.ofMillis(3100));
        assertNull(get("player"));
        click("Hear transition");
        click("Stop preview");
        assertNull(get("player"));
        for (java.io.File f: files) assertEquals(32044,f.length());
    }
    @Test public void deleteAndUndo() throws Exception {
        java.util.List<java.io.File> files=studio(true);
        java.io.File first=files.get(0);
        View root=app.findViewById(android.R.id.content);
        java.util.ArrayList<View> matches=new java.util.ArrayList<>();
        root.findViewsWithText(matches, "Delete take 1", View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        assertFalse(matches.isEmpty());
        assertTrue(matches.get(0).performClick());
        android.app.AlertDialog dialog=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
        org.robolectric.shadows.ShadowLooper.getShadowMainLooper().idle();
        assertEquals(1,files.size());
        click("Undo delete");
        assertEquals(2,files.size());
        assertEquals(first,files.get(0));
    }
}
