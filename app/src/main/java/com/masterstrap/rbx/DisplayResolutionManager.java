package com.masterstrap.rbx;

import android.app.Activity;
import android.content.Context;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Window;
import android.view.WindowManager;
import android.view.WindowMetrics;

import androidx.annotation.RequiresApi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Display resolution operations backed by documented Android APIs:
 *
 * <ul>
 *     <li>{@link Display#getMode()} / {@link Display#getSupportedModes()} to detect the real
 *     display mode and the modes the device exposes.</li>
 *     <li>{@link WindowManager.LayoutParams#preferredDisplayModeId} to request a supported
 *     mode for the app window (no special permission, API 23+).</li>
 *     <li>Android's official {@code wm size} shell command (through Shizuku/root) for a
 *     system-wide custom resolution. Normal apps cannot call it directly; that is an Android
 *     restriction, not a missing feature.</li>
 * </ul>
 */
public final class DisplayResolutionManager {

    private static final Pattern PHYSICAL = Pattern.compile("Physical size:\\s*(\\d+)x(\\d+)");
    private static final Pattern OVERRIDE = Pattern.compile("Override size:\\s*(\\d+)x(\\d+)");

    private DisplayResolutionManager() {
    }

    public static final class ModeInfo {
        public final int modeId;
        public final int width;
        public final int height;
        public final float refreshRate;

        public ModeInfo(int modeId, int width, int height, float refreshRate) {
            this.modeId = modeId;
            this.width = width;
            this.height = height;
            this.refreshRate = refreshRate;
        }

        public String label() {
            return width + " × " + height + " @ " + Math.round(refreshRate) + " Hz";
        }

        public String key() {
            return width + "x" + height + "@" + Math.round(refreshRate * 10f);
        }
    }

    public static final class DisplayInfo {
        public final int modeId;
        public final int physicalWidth;
        public final int physicalHeight;
        public final float refreshRate;
        public final int logicalWidth;
        public final int logicalHeight;
        public final int densityDpi;
        public final int preferredModeId;
        public final List<ModeInfo> modes;

        DisplayInfo(int modeId, int physicalWidth, int physicalHeight, float refreshRate,
                    int logicalWidth, int logicalHeight, int densityDpi, int preferredModeId,
                    List<ModeInfo> modes) {
            this.modeId = modeId;
            this.physicalWidth = physicalWidth;
            this.physicalHeight = physicalHeight;
            this.refreshRate = refreshRate;
            this.logicalWidth = logicalWidth;
            this.logicalHeight = logicalHeight;
            this.densityDpi = densityDpi;
            this.preferredModeId = preferredModeId;
            this.modes = modes;
        }
    }

    public static final class WmSize {
        public final int physicalWidth;
        public final int physicalHeight;
        public final int overrideWidth;
        public final int overrideHeight;

        public WmSize(int physicalWidth, int physicalHeight, int overrideWidth, int overrideHeight) {
            this.physicalWidth = physicalWidth;
            this.physicalHeight = physicalHeight;
            this.overrideWidth = overrideWidth;
            this.overrideHeight = overrideHeight;
        }

        public boolean hasOverride() {
            return overrideWidth > 0 && overrideHeight > 0;
        }

        public boolean hasPhysical() {
            return physicalWidth > 0 && physicalHeight > 0;
        }

        public String overrideText() {
            return hasOverride() ? overrideWidth + "x" + overrideHeight : "";
        }
    }

    // ---- Detection ----

    private static Display defaultDisplay(Context context) {
        DisplayManager manager = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
        return manager == null ? null : manager.getDisplay(Display.DEFAULT_DISPLAY);
    }

    public static List<ModeInfo> getSupportedModes(Context context) {
        List<ModeInfo> result = new ArrayList<>();
        Display display = defaultDisplay(context);
        if (display != null) {
            try {
                Display.Mode[] modes = display.getSupportedModes();
                Map<String, ModeInfo> unique = new LinkedHashMap<>();
                if (modes != null) {
                    for (Display.Mode mode : modes) {
                        ModeInfo info = new ModeInfo(mode.getModeId(), mode.getPhysicalWidth(),
                                mode.getPhysicalHeight(), mode.getRefreshRate());
                        if (info.width > 0 && info.height > 0) {
                            unique.putIfAbsent(info.key(), info);
                        }
                    }
                }
                if (unique.isEmpty()) {
                    Display.Mode mode = display.getMode();
                    unique.put("current", new ModeInfo(mode.getModeId(), mode.getPhysicalWidth(),
                            mode.getPhysicalHeight(), mode.getRefreshRate()));
                }
                result.addAll(unique.values());
                Collections.sort(result, (a, b) -> {
                    long areaA = (long) a.width * a.height;
                    long areaB = (long) b.width * b.height;
                    int cmp = Long.compare(areaA, areaB);
                    if (cmp != 0) {
                        return cmp;
                    }
                    return Float.compare(a.refreshRate, b.refreshRate);
                });
            } catch (Exception error) {
                App.getLogger().writeException("DisplayResolutionManager.getSupportedModes", error);
            }
        }
        return result;
    }

    public static DisplayInfo getDisplayInfo(Context context) {
        Context app = context.getApplicationContext();
        Display display = defaultDisplay(app);
        List<ModeInfo> modes = getSupportedModes(app);
        int densityDpi = app.getResources().getDisplayMetrics().densityDpi;
        int preferred = App.getMasterstrapSettings().getPreferredDisplayModeId();
        if (display == null || modes.isEmpty()) {
            int w = app.getResources().getDisplayMetrics().widthPixels;
            int h = app.getResources().getDisplayMetrics().heightPixels;
            return new DisplayInfo(0, w, h, 0f, w, h, densityDpi, preferred, modes);
        }
        Display.Mode mode = display.getMode();
        int logicalWidth = mode.getPhysicalWidth();
        int logicalHeight = mode.getPhysicalHeight();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                int[] bounds = getMaximumBounds(app);
                if (bounds[0] > 0 && bounds[1] > 0) {
                    logicalWidth = bounds[0];
                    logicalHeight = bounds[1];
                }
            } else {
                DisplayMetrics real = new DisplayMetrics();
                display.getRealMetrics(real);
                logicalWidth = real.widthPixels;
                logicalHeight = real.heightPixels;
            }
        } catch (Exception error) {
            App.getLogger().writeException("DisplayResolutionManager.getDisplayInfo", error);
        }
        return new DisplayInfo(mode.getModeId(), mode.getPhysicalWidth(), mode.getPhysicalHeight(),
                mode.getRefreshRate(), logicalWidth, logicalHeight, densityDpi, preferred, modes);
    }

    @RequiresApi(api = Build.VERSION_CODES.R)
    private static int[] getMaximumBounds(Context context) {
        WindowManager windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (windowManager == null) {
            return new int[]{0, 0};
        }
        WindowMetrics metrics = windowManager.getMaximumWindowMetrics();
        Rect bounds = metrics.getBounds();
        return new int[]{bounds.width(), bounds.height()};
    }

    public static ModeInfo findMode(List<ModeInfo> modes, int modeId) {
        for (ModeInfo mode : modes) {
            if (mode.modeId == modeId) {
                return mode;
            }
        }
        return null;
    }

    // ---- Per-window display mode (documented API, no privileges) ----

    /**
     * Requests a supported display mode for this activity's window.
     * Android treats resolution/refresh as a preference and may ignore it.
     */
    public static void applyMode(Activity activity, int modeId, boolean persist) {
        Window window = activity.getWindow();
        WindowManager.LayoutParams params = window.getAttributes();
        params.preferredDisplayModeId = Math.max(0, modeId);
        window.setAttributes(params);
        if (persist) {
            App.getMasterstrapSettings().setPreferredDisplayModeId(Math.max(0, modeId));
        }
    }

    public static void clearMode(Activity activity) {
        applyMode(activity, 0, true);
    }

    /** Applies the persisted display mode in every activity. */
    public static void applySavedMode(Activity activity) {
        int modeId = App.getMasterstrapSettings().getPreferredDisplayModeId();
        if (modeId <= 0) {
            return;
        }
        List<ModeInfo> modes = getSupportedModes(activity);
        if (findMode(modes, modeId) == null) {
            App.getMasterstrapSettings().setPreferredDisplayModeId(0);
            return;
        }
        Window window = activity.getWindow();
        WindowManager.LayoutParams params = window.getAttributes();
        params.preferredDisplayModeId = modeId;
        window.setAttributes(params);
    }

    // ---- System-wide wm size (Shizuku or root) ----

    public static WmSize parseWmSize(String output) {
        int pw = 0;
        int ph = 0;
        int ow = 0;
        int oh = 0;
        if (output != null) {
            Matcher physical = PHYSICAL.matcher(output);
            if (physical.find()) {
                try {
                    pw = Integer.parseInt(physical.group(1));
                    ph = Integer.parseInt(physical.group(2));
                } catch (NumberFormatException ignored) {
                    pw = 0;
                    ph = 0;
                }
            }
            Matcher override = OVERRIDE.matcher(output);
            if (override.find()) {
                try {
                    ow = Integer.parseInt(override.group(1));
                    oh = Integer.parseInt(override.group(2));
                } catch (NumberFormatException ignored) {
                    ow = 0;
                    oh = 0;
                }
            }
        }
        return new WmSize(pw, ph, ow, oh);
    }

    public static WmSize queryWmSize(ShellExecutor executor) {
        ShellExecutor.Result result = executor.run("wm size", 15000);
        WmSize parsed = parseWmSize(result.output);
        if (!parsed.hasPhysical() && !result.ok) {
            return new WmSize(0, 0, 0, 0);
        }
        return parsed;
    }

    public static ShellExecutor.Result applyWmSize(ShellExecutor executor, int width, int height) {
        return executor.run("wm size " + width + "x" + height, 20000);
    }

    public static ShellExecutor.Result resetWmSize(ShellExecutor executor) {
        return executor.run("wm size reset", 20000);
    }

    public static ShellExecutor.Result restoreWmSize(ShellExecutor executor, WmSize previous) {
        if (previous != null && previous.hasOverride()) {
            return applyWmSize(executor, previous.overrideWidth, previous.overrideHeight);
        }
        return resetWmSize(executor);
    }

    public static String describeWmSize(WmSize size) {
        if (size == null || !size.hasPhysical()) {
            return "unknown";
        }
        String physical = size.physicalWidth + " × " + size.physicalHeight;
        if (size.hasOverride()) {
            return physical + " (override: " + size.overrideWidth + " × " + size.overrideHeight + ")";
        }
        return physical;
    }

    public static String formatRefresh(float refreshRate) {
        if (refreshRate <= 0f) {
            return "unknown";
        }
        return String.format(Locale.US, "%.0f Hz", refreshRate);
    }
}
