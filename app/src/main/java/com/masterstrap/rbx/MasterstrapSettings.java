package com.masterstrap.rbx;

import android.content.Context;
import android.content.SharedPreferences;

/** Typed wrapper around the app's SharedPreferences. All settings are free and local. */
public final class MasterstrapSettings {

    private static final String PREFS = "masterstrap_settings";

    private static final String KEY_THEME = "app_theme";
    private static final String KEY_PORTRAIT = "force_portrait";
    private static final String KEY_USE_FFLAGS = "use_fastflags";
    private static final String KEY_ROBLOX_APP = "preferred_roblox_app";
    private static final String KEY_FPS_LIMIT = "framerate_limit";
    private static final String KEY_DISPLAY_MODE = "preferred_display_mode_id";
    private static final String KEY_CUSTOM_W = "custom_resolution_width";
    private static final String KEY_CUSTOM_H = "custom_resolution_height";
    private static final String KEY_ACTIVE_CUSTOM = "active_custom_resolution";
    private static final String KEY_BASELINE_OVERRIDE = "baseline_wm_override";

    private final SharedPreferences prefs;

    public MasterstrapSettings(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---- Theme ----

    public String getAppThemeInApp() {
        return prefs.getString(KEY_THEME, "dark");
    }

    public void setAppThemeInApp(String theme) {
        prefs.edit().putString(KEY_THEME, "light".equals(theme) ? "light" : "dark").apply();
    }

    public boolean isDarkTheme() {
        return !"light".equals(getAppThemeInApp());
    }

    // ---- Orientation ----

    public boolean isForcePotraitMode() {
        return prefs.getBoolean(KEY_PORTRAIT, false);
    }

    public void setForcePotraitMode(boolean value) {
        prefs.edit().putBoolean(KEY_PORTRAIT, value).apply();
    }

    // ---- FastFlags ----

    public boolean isUseFastFlags() {
        return prefs.getBoolean(KEY_USE_FFLAGS, true);
    }

    public void setUseFastFlags(boolean value) {
        prefs.edit().putBoolean(KEY_USE_FFLAGS, value).apply();
    }

    // ---- Launcher ----

    public String getPreferredRobloxApp() {
        return prefs.getString(KEY_ROBLOX_APP, "GLOBAL");
    }

    public void setPreferredRobloxApp(String value) {
        prefs.edit().putString(KEY_ROBLOX_APP, "VNG".equals(value) ? "VNG" : "GLOBAL").apply();
    }

    public String getFramerateLimit() {
        return prefs.getString(KEY_FPS_LIMIT, "");
    }

    public void setFramerateLimit(String value) {
        prefs.edit().putString(KEY_FPS_LIMIT, value == null ? "" : value).apply();
    }

    // ---- Display resolution ----

    public int getPreferredDisplayModeId() {
        return prefs.getInt(KEY_DISPLAY_MODE, 0);
    }

    public void setPreferredDisplayModeId(int modeId) {
        prefs.edit().putInt(KEY_DISPLAY_MODE, Math.max(0, modeId)).apply();
    }

    public int getCustomWidth() {
        return prefs.getInt(KEY_CUSTOM_W, 0);
    }

    public int getCustomHeight() {
        return prefs.getInt(KEY_CUSTOM_H, 0);
    }

    public void setCustomResolution(int width, int height) {
        prefs.edit()
                .putInt(KEY_CUSTOM_W, Math.max(0, width))
                .putInt(KEY_CUSTOM_H, Math.max(0, height))
                .apply();
    }

    /** The custom system resolution that Masterstrap Free last kept, or "" when none is active. */
    public String getActiveCustomResolution() {
        return prefs.getString(KEY_ACTIVE_CUSTOM, "");
    }

    public void setActiveCustomResolution(String value) {
        prefs.edit().putString(KEY_ACTIVE_CUSTOM, value == null ? "" : value).apply();
    }

    /** The wm size override that existed before Masterstrap Free changed it ("" means none / reset). */
    public String getBaselineOverride() {
        return prefs.getString(KEY_BASELINE_OVERRIDE, "");
    }

    public void setBaselineOverride(String value) {
        prefs.edit().putString(KEY_BASELINE_OVERRIDE, value == null ? "" : value).apply();
    }
}
