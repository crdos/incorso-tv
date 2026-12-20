package gr.incorso.tv;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * INCORSO TV: full-screen welcome page (GitHub Pages) with buttons that open
 * the TV apps. The page talks to Android through the "Incorso" bridge.
 */
public class MainActivity extends Activity {

    private static final String BASE = "https://crdos.github.io/incorso-tv/";
    private WebView web;
    private final Handler h = new Handler(Looper.getMainLooper());
    private volatile String appsJson = null;
    private long lastLoad = 0;
    private volatile boolean pkgChanged = false;
    private long backDown = 0;
    private boolean backLong = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        // keep the screen on while the INCORSO page is in front (no screensaver); Android drops this when another app opens
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        setContentView(web);
        web.setBackgroundColor(0xFF000000);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setTextZoom(100);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        web.addJavascriptInterface(new Bridge(), "Incorso");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) h.postDelayed(MainActivity.this::loadPage, 20000);
            }
        });
        web.setFocusable(true);
        web.requestFocus(View.FOCUS_DOWN);
        // speed: the app banners are prepared in the background while the page loads
        new Thread(() -> { try { String j = buildApps(); if (appsJson == null) appsJson = j; } catch (Exception ignored) { } }).start();
        // an app installed or removed: rebuild the list on the next return
        try {
            android.content.IntentFilter f = new android.content.IntentFilter();
            f.addAction(Intent.ACTION_PACKAGE_ADDED); f.addAction(Intent.ACTION_PACKAGE_REMOVED); f.addAction(Intent.ACTION_PACKAGE_REPLACED);
            f.addDataScheme("package");
            android.content.BroadcastReceiver rc = new android.content.BroadcastReceiver() {
                @Override public void onReceive(android.content.Context c, Intent i) { pkgChanged = true; appsJson = null; }
            };
            if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(rc, f, android.content.Context.RECEIVER_EXPORTED);
            else registerReceiver(rc, f);
        } catch (Exception ignored) { }
    }

    private boolean online() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            android.net.NetworkInfo n = cm == null ? null : cm.getActiveNetworkInfo();
            return n != null && n.isConnected();
        } catch (Exception e) { return true; }
    }

    private String room() {
        SharedPreferences p = getSharedPreferences("tv", MODE_PRIVATE);
        return p.getString("room", "202");
    }

    private void loadPage() {
        lastLoad = android.os.SystemClock.elapsedRealtime();
        // no internet: show the last saved copy of the page instead of an error
        web.getSettings().setCacheMode(online() ? WebSettings.LOAD_DEFAULT : WebSettings.LOAD_CACHE_ELSE_NETWORK);
        web.loadUrl(BASE + "?room=" + room() + "&tv=1&t=" + (System.currentTimeMillis() / 600000));
    }

    private long shownAt = 0;

    @Override
    protected void onPause() {
        // usage log: how long the INCORSO screen was in front (seconds), sent by the page's tvlog()
        if (web != null && shownAt > 0) {
            long sec = (android.os.SystemClock.elapsedRealtime() - shownAt) / 1000;
            if (sec >= 5) web.evaluateJavascript("window.tvlog&&tvlog('screen'," + sec + ")", null);
        }
        shownAt = 0;
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        shownAt = android.os.SystemClock.elapsedRealtime();
        if (web != null) {
            long now = android.os.SystemClock.elapsedRealtime();
            // speed: back from Netflix / Live TV within 10 minutes = no full reload, just a quick refresh
            if (lastLoad == 0 || pkgChanged || now - lastLoad > 600000) { pkgChanged = false; loadPage(); }
            else web.evaluateJavascript("window.tvResume&&tvResume()", null);
        }
        hideBars();
    }

    private void hideBars() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.tvBack&&tvBack()", null);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            // Hold Back for 3 seconds = open the TV's Accessibility settings (way out for the owner)
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) backDown = e.getEventTime();
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() > 0 && !backLong
                    && e.getEventTime() - backDown > 3000) {
                backLong = true;
                boolean now = !getSharedPreferences("tv", MODE_PRIVATE).getBoolean("paused", false);
                new Bridge().setPaused(now);
            }
            if (e.getAction() == KeyEvent.ACTION_UP) {
                if (!backLong) onBackPressed();
                backLong = false;
            }
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    private static String toPng(Drawable d) {
        if (d == null) return null;
        int w = d.getIntrinsicWidth(), hh = d.getIntrinsicHeight();
        if (w <= 0 || hh <= 0) { w = 320; hh = 180; }
        if (w > 640) { hh = hh * 640 / w; w = 640; }
        Bitmap bm = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        d.setBounds(0, 0, w, hh);
        d.draw(c);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        bm.compress(Bitmap.CompressFormat.PNG, 100, o);
        return "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
    }

    private String buildApps() {
        PackageManager pm = getPackageManager();
        JSONArray arr = new JSONArray();
        Set<String> seen = new HashSet<>();
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
        for (ResolveInfo ri : list) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                Drawable banner = ri.activityInfo.loadBanner(pm);
                if (banner == null) banner = pm.getApplicationBanner(ai);
                Drawable img = banner != null ? banner : pm.getApplicationIcon(ai);
                JSONObject j = new JSONObject();
                j.put("pkg", pkg);
                j.put("label", String.valueOf(ri.loadLabel(pm)));
                j.put("banner", banner != null);
                j.put("img", toPng(img));
                arr.put(j);
            } catch (Exception ignored) { }
        }
        return arr.toString();
    }

    private void open(Intent i) {
        getSharedPreferences("tv", MODE_PRIVATE).edit().putLong("launchAt", android.os.SystemClock.elapsedRealtime()).apply();
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    private long dlId = -1;

    private void startUpdate(String url) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
                open(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName())));
                Toast.makeText(this, "Allow INCORSO TV to install updates, then press Update again", Toast.LENGTH_LONG).show();
                return;
            }
            final android.app.DownloadManager dm = (android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            java.io.File old = new java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS), "incorso-tv.apk");
            if (old.exists()) old.delete();
            android.app.DownloadManager.Request r = new android.app.DownloadManager.Request(Uri.parse(url));
            r.setTitle("INCORSO TV update");
            r.setMimeType("application/vnd.android.package-archive");
            r.setDestinationInExternalFilesDir(this, android.os.Environment.DIRECTORY_DOWNLOADS, "incorso-tv.apk");
            dlId = dm.enqueue(r);
            android.content.BroadcastReceiver rcv = new android.content.BroadcastReceiver() {
                @Override
                public void onReceive(android.content.Context ctx, Intent in) {
                    long id = in.getLongExtra(android.app.DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                    if (id != dlId) return;
                    try { unregisterReceiver(this); } catch (Exception ignored) { }
                    Uri u = dm.getUriForDownloadedFile(id);
                    if (u == null) { Toast.makeText(MainActivity.this, "Update download failed", Toast.LENGTH_LONG).show(); return; }
                    Intent inst = new Intent(Intent.ACTION_VIEW);
                    inst.setDataAndType(u, "application/vnd.android.package-archive");
                    inst.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(inst);
                }
            };
            android.content.IntentFilter f = new android.content.IntentFilter(android.app.DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(rcv, f, android.content.Context.RECEIVER_EXPORTED);
            else registerReceiver(rcv, f);
        } catch (Exception e) {
            Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // Play build: the Update button opens INCORSO TV in the Play Store
    private void openStorePage() {
        String id = getPackageName();
        try { open(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + id))); }
        catch (Exception e) {
            try { open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + id))); }
            catch (Exception ignored) { Toast.makeText(this, "Open Google Play → INCORSO TV → Update", Toast.LENGTH_LONG).show(); }
        }
    }

    public class Bridge {
        @JavascriptInterface
        public String apps() {
            if (appsJson == null) appsJson = buildApps();
            return appsJson;
        }

        @JavascriptInterface
        public void launch(String pkg) {
            h.post(() -> {
                PackageManager pm = getPackageManager();
                Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
                if (i == null) i = pm.getLaunchIntentForPackage(pkg);
                if (i != null) open(i);
                else Toast.makeText(MainActivity.this, "App not found", Toast.LENGTH_SHORT).show();
            });
        }

        @JavascriptInterface
        public void liveTv() {
            h.post(() -> {
                PackageManager pm = getPackageManager();
                SharedPreferences sp = getSharedPreferences("tv", MODE_PRIVATE);
                String saved = sp.getString("livetv", "");
                String in = sp.getString("liveinput", "");
                if (!in.isEmpty()) {
                    try {
                        Uri u = sp.getBoolean("liveinputpass", false)
                                ? android.media.tv.TvContract.buildChannelUriForPassthroughInput(in)
                                : android.media.tv.TvContract.buildChannelsUriForInput(in);
                        Intent i = new Intent(Intent.ACTION_VIEW, u);
                        if (!saved.isEmpty()) {
                            Intent t = new Intent(i).setPackage(saved);
                            if (t.resolveActivity(pm) != null) i = t;
                        }
                        if (i.resolveActivity(pm) != null) { open(i); return; }
                    } catch (Exception ignored) { }
                }
                String[] pkgs = {saved, "com.tcl.tv", "com.tcl.tvinput", "com.mediatek.wwtv.tvcenter",
                        "com.google.android.tv", "com.droidlogic.tvinput"};
                for (String p : pkgs) {
                    if (p == null || p.isEmpty()) continue;
                    Intent i = pm.getLeanbackLaunchIntentForPackage(p);
                    if (i == null) i = pm.getLaunchIntentForPackage(p);
                    if (i != null) { open(i); return; }
                }
                web.evaluateJavascript("window.tvNoLive&&tvNoLive()", null);
            });
        }

        @JavascriptInterface
        public String inputs() {
            JSONArray a = new JSONArray();
            try {
                android.media.tv.TvInputManager m = (android.media.tv.TvInputManager) getSystemService(TV_INPUT_SERVICE);
                if (m != null) for (android.media.tv.TvInputInfo t : m.getTvInputList()) {
                    JSONObject o = new JSONObject();
                    o.put("id", t.getId());
                    CharSequence l = null;
                    try { l = t.loadLabel(MainActivity.this); } catch (Exception ignored) { }
                    o.put("label", l == null ? t.getId() : l.toString());
                    o.put("type", t.getType());
                    o.put("pass", t.isPassthroughInput());
                    a.put(o);
                }
            } catch (Exception ignored) { }
            return a.toString();
        }

        @JavascriptInterface
        public void setLiveInput(String id, boolean pass) {
            getSharedPreferences("tv", MODE_PRIVATE).edit().putString("liveinput", id).putBoolean("liveinputpass", pass).apply();
        }

        @JavascriptInterface
        public String liveInput() {
            return getSharedPreferences("tv", MODE_PRIVATE).getString("liveinput", "");
        }

        @JavascriptInterface
        public void setLiveTv(String pkg) {
            getSharedPreferences("tv", MODE_PRIVATE).edit().putString("livetv", pkg).apply();
        }

        @JavascriptInterface
        public String liveTvPkg() {
            return getSharedPreferences("tv", MODE_PRIVATE).getString("livetv", "");
        }

        @JavascriptInterface
        public void setRoom(String r) {
            getSharedPreferences("tv", MODE_PRIVATE).edit().putString("room", r).apply();
            h.post(MainActivity.this::loadPage);
        }

        @JavascriptInterface
        public String room() { return MainActivity.this.room(); }

        @JavascriptInterface
        public void setKey(String k) {
            getSharedPreferences("tv", MODE_PRIVATE).edit().putString("pin", k).apply();
        }

        @JavascriptInterface
        public String key() {
            return getSharedPreferences("tv", MODE_PRIVATE).getString("pin", "");
        }

        @JavascriptInterface
        public void openSettings(String which) {
            h.post(() -> {
                if ("access".equals(which) && BuildConfig.STORE && !getSharedPreferences("tv", MODE_PRIVATE).getBoolean("accessOk", false)) {
                    new android.app.AlertDialog.Builder(MainActivity.this)
                        .setTitle("INCORSO TV uses the Accessibility service")
                        .setMessage("INCORSO TV uses the Accessibility service only to notice when the remote's Home button is pressed, "
                            + "so it can bring guests back to the hotel's welcome screen.\n\n"
                            + "It does not read what is on the screen, does not collect or share any personal data, "
                            + "and does not act on other apps.\n\n"
                            + "Press Agree to open the Accessibility settings and turn INCORSO TV on.")
                        .setPositiveButton("Agree", (d, w) -> {
                            getSharedPreferences("tv", MODE_PRIVATE).edit().putBoolean("accessOk", true).apply();
                            openSettings(which);
                        })
                        .setNegativeButton("Not now", null)
                        .show();
                    return;
                }
                if ("access".equals(which)) {
                    PackageManager pm = getPackageManager();
                    // Android 11+: straight to the INCORSO TV switch
                    if (android.os.Build.VERSION.SDK_INT >= 30) {
                        Intent d = new Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS");
                        d.putExtra(Intent.EXTRA_COMPONENT_NAME, new android.content.ComponentName(MainActivity.this, HomeService.class).flattenToString());
                        try { open(d); return; } catch (Exception ignored) { }   // 1.7: try it even if it does not resolve
                    }
                    Toast.makeText(MainActivity.this, "Accessibility → INCORSO TV → On", Toast.LENGTH_LONG).show();
                }
                getSharedPreferences("tv", MODE_PRIVATE).edit().putLong("graceUntil", android.os.SystemClock.elapsedRealtime() + 15 * 60000).apply();
                PackageManager pm2 = getPackageManager();
                java.util.List<Intent> tries = new java.util.ArrayList<>();
                if ("access".equals(which)) {
                    tries.add(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    tries.add(new Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.accessibility.AccessibilityActivity"));
                    tries.add(new Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.system.AccessibilityActivity"));
                    tries.add(new Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.MainSettings"));
                }
                tries.add(new Intent(android.provider.Settings.ACTION_SETTINGS));
                tries.add(new Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.MainSettings"));
                // 1.7: try each one even if it does not "resolve" (some TV settings apps hide from resolveActivity);
                // note what happened, and show it if nothing opened, so the owner can send a photo
                StringBuilder why = new StringBuilder();
                for (Intent t : tries) {
                    String name = t.getAction() != null ? t.getAction().replace("android.settings.", "") : String.valueOf(t.getComponent() != null ? t.getComponent().getShortClassName() : "?");
                    try { open(t); return; }
                    catch (Exception ex) { why.append(name).append(": ").append(ex.getClass().getSimpleName()).append("\n"); }
                }
                Toast.makeText(MainActivity.this, "Settings did not open:\n" + why, Toast.LENGTH_LONG).show();
                String a = android.provider.Settings.ACTION_SETTINGS;
                try { open(new Intent(a)); }
                catch (Exception e) { try { open(new Intent(android.provider.Settings.ACTION_SETTINGS)); } catch (Exception ignored) { } }
            });
        }

        @JavascriptInterface
        public void update(String url) {
            if (BuildConfig.STORE) { h.post(MainActivity.this::openStorePage); return; } // Play build: update through Google Play
            h.post(() -> startUpdate(url));
        }

        @JavascriptInterface
        public boolean paused() { return getSharedPreferences("tv", MODE_PRIVATE).getBoolean("paused", false); }

        @JavascriptInterface
        public void setPaused(boolean p) {
            getSharedPreferences("tv", MODE_PRIVATE).edit().putBoolean("paused", p).apply();
            h.post(() -> {
                Toast.makeText(MainActivity.this, p ? "INCORSO Home: OFF · Home goes to the Google TV menu" : "INCORSO Home: ON", Toast.LENGTH_LONG).show();
                if (p) {
                    // go to the TV's own home screen
                    Intent hm = new Intent(Intent.ACTION_MAIN); hm.addCategory(Intent.CATEGORY_HOME);
                    for (ResolveInfo r : getPackageManager().queryIntentActivities(hm, 0)) {
                        if (getPackageName().equals(r.activityInfo.packageName)) continue;
                        Intent g = new Intent(Intent.ACTION_MAIN); g.addCategory(Intent.CATEGORY_HOME);
                        g.setClassName(r.activityInfo.packageName, r.activityInfo.name);
                        try { open(g); return; } catch (Exception ignored) { }
                    }
                }
            });
        }

        @JavascriptInterface
        public boolean accessOn() {
            try {
                String s = android.provider.Settings.Secure.getString(getContentResolver(), android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
                return s != null && s.contains(getPackageName() + "/");
            } catch (Exception e) { return false; }
        }

        @JavascriptInterface
        public String version() { try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return "1.6"; } }

        @JavascriptInterface
        public boolean store() { return BuildConfig.STORE; }
    }
}
