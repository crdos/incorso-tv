package gr.incorso.tv;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Brings the INCORSO welcome screen back whenever the TV shows its own
 * Google TV / Android TV home screen (after Home, after power on).
 */
public class HomeService extends AccessibilityService {

    private final Set<String> launchers = new HashSet<>();
    private long last = 0;
    private final Handler ui = new Handler(Looper.getMainLooper());

    // 18/12 · the TV wakes up straight into the last source (e.g. Live TV channels) and the
    // Google TV home never shows, so INCORSO never appeared. Open INCORSO on every screen on.
    private final BroadcastReceiver wake = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (getSharedPreferences("tv", MODE_PRIVATE).getBoolean("paused", false)) return;
            ui.removeCallbacksAndMessages(null);
            ui.postDelayed(() -> { last = 0; openIncorso(); }, 2500);  // let the TV finish waking first
            final long woke = SystemClock.elapsedRealtime();
            ui.postDelayed(() -> {  // again, in case the TV opened its last source late, unless the guest already chose an app from INCORSO
                if (getSharedPreferences("tv", MODE_PRIVATE).getLong("launchAt", 0) > woke) return;
                last = 0; openIncorso();
            }, 7000);
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        launchers.clear();
        String[] known = {"com.google.android.apps.tv.launcherx", "com.google.android.tvlauncher",
                "com.google.android.leanbacklauncher", "com.android.tv.launcher", "com.mitv.tvhome",
                "com.tcl.home", "com.tcl.launcherpro", "com.android.launcher3"};
        for (String k : known) launchers.add(k);
        try {
            Intent h = new Intent(Intent.ACTION_MAIN);
            h.addCategory(Intent.CATEGORY_HOME);
            List<ResolveInfo> l = getPackageManager().queryIntentActivities(h, PackageManager.MATCH_DEFAULT_ONLY);
            for (ResolveInfo r : l) launchers.add(r.activityInfo.packageName);
        } catch (Exception ignored) { }
        launchers.remove(getPackageName());
        try {
            IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
            f.addAction(Intent.ACTION_USER_PRESENT);
            registerReceiver(wake, f);
        } catch (Exception ignored) { }
        openIncorso();
    }

    @Override
    public void onDestroy() {
        try { unregisterReceiver(wake); } catch (Exception ignored) { }
        ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void openIncorso() {
        long now = SystemClock.elapsedRealtime();
        if (now - last < 800) return;
        last = now;
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(i);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence p = e.getPackageName();
        if (p == null || !launchers.contains(p.toString())) return;
        if (getSharedPreferences("tv", MODE_PRIVATE).getBoolean("paused", false)) return; // owner paused it from the hidden menu
        if (SystemClock.elapsedRealtime() < getSharedPreferences("tv", MODE_PRIVATE).getLong("graceUntil", 0)) return; // owner is in Settings (opened from the hidden menu)
        if (p.toString().equals(getSharedPreferences("tv", MODE_PRIVATE).getString("livetv", ""))) return;
        long at = getSharedPreferences("tv", MODE_PRIVATE).getLong("launchAt", 0);
        if (SystemClock.elapsedRealtime() - at < 6000) return; // an app we just opened (e.g. Live TV) is starting
        openIncorso();
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_HOME && !getSharedPreferences("tv", MODE_PRIVATE).getBoolean("paused", false)) {
            if (e.getAction() == KeyEvent.ACTION_UP) { getSharedPreferences("tv", MODE_PRIVATE).edit().putLong("graceUntil", 0).apply(); openIncorso(); }
            return true;
        }
        return false;
    }

    @Override
    public void onInterrupt() { }
}
