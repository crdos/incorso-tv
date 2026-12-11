package gr.incorso.tv;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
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
        openIncorso();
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
