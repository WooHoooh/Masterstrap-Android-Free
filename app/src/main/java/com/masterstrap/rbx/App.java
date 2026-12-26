package com.masterstrap.rbx;

import android.app.Application;
import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Application entry point for Masterstrap Free.
 * An independent, fully free fork of the Masterstrap Android UI source.
 */
public class App extends Application {

    public static final String PROJECT_REPO_URL = "https://github.com/WooHoooh/Masterstrap-Android-Free";
    public static final String PROJECT_UPSTREAM_URL = "https://github.com/Masterstrap/Masterstrap-Android";
    public static final String SHIZUKU_URL = "https://shizuku.rikka.app/";

    private static Context appContext;
    private static MasterstrapSettings settings;
    private static AppLogger logger;

    @Override
    public void onCreate() {
        super.onCreate();
        appContext = getApplicationContext();
        settings = new MasterstrapSettings(this);
        logger = new AppLogger(this);
        FlagStore.init(this);
        applyTheme();
    }

    public static Context getAppContext() {
        return appContext;
    }

    public static MasterstrapSettings getMasterstrapSettings() {
        if (settings == null) {
            settings = new MasterstrapSettings(appContext);
        }
        return settings;
    }

    public static AppLogger getLogger() {
        if (logger == null && appContext != null) {
            logger = new AppLogger(appContext);
        }
        return logger;
    }

    public static boolean isDarkTheme() {
        return getMasterstrapSettings().isDarkTheme();
    }

    /** Applies the saved colour theme to every AppCompat activity. */
    public static void applyTheme() {
        AppCompatDelegate.setDefaultNightMode(
                isDarkTheme() ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }

    public static String getTextLocale(Context context, int resId) {
        return context.getString(resId);
    }
}
