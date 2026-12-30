package dev.krq.heyboxbars;

import android.app.Activity;
import android.graphics.Color;
import android.view.*;
import android.util.Log;
import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import static android.view.WindowManager.LayoutParams.*;

public final class Entry implements IXposedHookLoadPackage {
    private static final String PKG = "com.max.xiaoheihe";
    private static final String POST = PKG + ".module.bbs.post.ui.activitys.";
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!PKG.equals(p.packageName) || !PKG.equals(p.processName)) return;
        XC_MethodHook hook = new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam param) {
                if (param.args.length > 0 && Boolean.FALSE.equals(param.args[0])) return;
                Activity a = (Activity)param.thisObject;
                String name = a.getClass().getName();
                boolean home = name.equals(PKG + ".MainActivity");
                boolean search = name.equals("com.max.hbsearch.SearchNewActivity");
                boolean post = name.startsWith(POST) && name.contains("PostPageActivity");
                if (!home && !search && !post) return;
                View decor = a.getWindow().getDecorView();
                decor.post(() -> {
                    if (a.isFinishing() || a.isDestroyed() || a.isInPictureInPictureMode()) return;
                    try { update(a.getWindow(), decor, home); }
                    catch (Throwable t) { Log.w("HeyBoxBars", "Window update failed", t); }
                });
            }
        };
        XposedHelpers.findAndHookMethod(Activity.class, "onResume", hook);
        XposedHelpers.findAndHookMethod(Activity.class, "onWindowFocusChanged", boolean.class, hook);
    }

    private static void update(Window w, View d, boolean home) {
        WindowInsetsController bars = w.getInsetsController();
        if (bars == null) return;
        int ui = d.getSystemUiVisibility();
        boolean light = ((ui & View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) != 0)
            || ((bars.getSystemBarsAppearance() & WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS) != 0);
        if (home) {
            WindowManager.LayoutParams lp = w.getAttributes();
            if ((lp.flags & FLAG_FULLSCREEN) != 0 || lp.layoutInDisplayCutoutMode != LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES) {
                lp.flags &= ~FLAG_FULLSCREEN;
                lp.layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                w.setAttributes(lp);
            }
            int next = (ui & ~(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_IMMERSIVE)) | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
            if (ui != next) d.setSystemUiVisibility(next);
            w.setStatusBarColor(Color.TRANSPARENT);
            bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_DEFAULT);
            bars.show(WindowInsets.Type.statusBars());
        } else {
            w.setNavigationBarContrastEnforced(false);
            int bg = light ? Color.WHITE : Color.rgb(24,24,24);
            w.setNavigationBarColor(bg);
            w.setNavigationBarDividerColor(Color.TRANSPARENT);
            int mask = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            bars.setSystemBarsAppearance(light ? mask : 0, mask);
        }
        Log.i("HeyBoxBars", (home ? "home" : "navigation") + " light=" + light);
    }
}
