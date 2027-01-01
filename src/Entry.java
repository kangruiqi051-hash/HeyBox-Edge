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
        installFeed(p.classLoader);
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
    // 1.3.408 (1167). Check the data model before touching obfuscated fields.
    private static final class FeedFilter extends XC_MethodHook {
        final Class<?> item, link;
        final java.lang.reflect.Field report, video, hasVideo, url, label, idea, pm, cm,
            nested, nestedVideo, nestedHasVideo, nestedUrl, style, type;
        FeedFilter(ClassLoader cl) throws ReflectiveOperationException {
            item = cl.loadClass("v90.u9");
            link = cl.loadClass("v90.qa");
            report = field(item, "y", cl.loadClass("v90.w7"));
            video = field(item, "E", cl.loadClass("v90.pc"));
            hasVideo = field(item, "O", Boolean.class);
            url = field(item, "X", String.class);
            label = field(item, "d1", String.class);
            idea = field(item, "a1", String.class);
            pm = field(item, "l", java.util.List.class);
            cm = field(item, "m", java.util.List.class);
            style = field(item, "s", Long.class);
            type = field(item, "q", Long.class);
            nested = field(item, "P0", link);
            nestedVideo = field(link, "C", video.getType());
            nestedHasVideo = field(link, "r", Boolean.class);
            nestedUrl = field(link, "D", String.class);
        }
        static java.lang.reflect.Field field(Class<?> owner, String name, Class<?> expected)
                throws ReflectiveOperationException {
            java.lang.reflect.Field f = owner.getDeclaredField(name);
            if (f.getType() != expected) throw new NoSuchFieldException(name);
            f.setAccessible(true);
            return f;
        }
        static boolean populated(Object value) {
            if (value instanceof java.util.List) return !((java.util.List<?>)value).isEmpty();
            return value instanceof String && !((String)value).trim().isEmpty() && !"0".equals(value);
        }
        boolean promotion(Object row) throws IllegalAccessException {
            Object tag = label.get(row);
            return report.get(row) != null || populated(pm.get(row)) || populated(cm.get(row))
                || populated(idea.get(row)) || "推广".equals(tag) || "广告".equals(tag);
        }
        boolean movie(Object row) throws IllegalAccessException {
            if (video.get(row) != null || Boolean.TRUE.equals(hasVideo.get(row)) || populated(url.get(row))
                || (Long.valueOf(102).equals(type.get(row)) && Long.valueOf(102).equals(style.get(row)))) return true;
            Object child = nested.get(row);
            return child != null && (nestedVideo.get(child) != null
                || Boolean.TRUE.equals(nestedHasVideo.get(child)) || populated(nestedUrl.get(child)));
        }
        @Override protected void beforeHookedMethod(MethodHookParam param) {
            int index = param.args[0] instanceof Integer ? 1 : 0;
            if (!(param.args[index] instanceof java.util.List)) return;
            java.util.List<?> input = (java.util.List<?>)param.args[index];
            int ads = 0, videos = 0;
            java.util.ArrayList<Object> kept = new java.util.ArrayList<>(input.size());
            try {
                for (Object row : input) {
                    if (item.isInstance(row)) {
                        if (promotion(row)) { ads++; continue; }
                        if (movie(row)) { videos++; continue; }
                    }
                    kept.add(row);
                }
                if (ads + videos > 0) param.args[index] = kept;
                Log.i("HeyBoxBars", "feed " + param.method.getDeclaringClass().getName()
                    + " kept=" + kept.size() + " ads=" + ads + " videos=" + videos);
            } catch (Exception ignored) { /* Keep the original page on model mismatch. */ }
        }
    }
    private static void installFeed(ClassLoader cl) {
        try {
            FeedFilter filter = new FeedFilter(cl);
            for (String page : new String[]{"k10.e", "x00.w0", "x00.a0"}) {
                try {
                    Class<?> model = cl.loadClass(page);
                    for (java.lang.reflect.Constructor<?> ctor : model.getDeclaredConstructors()) {
                        Class<?>[] args = ctor.getParameterTypes();
                        if (args.length >= 2 && (args[0] == java.util.List.class ||
                                (args[0] == int.class && args[1] == java.util.List.class)))
                            XposedBridge.hookMethod(ctor, filter);
                    }
                } catch (Throwable ignored) { /* Other feeds remain independent. */ }
            }
        } catch (Throwable ignored) { Log.i("HeyBoxBars", "Unsupported feed model"); }
    }
}
