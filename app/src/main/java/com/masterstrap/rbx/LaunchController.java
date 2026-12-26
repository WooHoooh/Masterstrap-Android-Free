package com.masterstrap.rbx;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;

import com.masterstrap.rbx.Enums.RobloxAppType;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Saves flags, deploys them when a privileged backend is available, and launches Roblox.
 *
 * <p>On Android, Roblox reads local client settings from /data/local/tmp/ClientAppSettings.json
 * (the same path used by other open-source Android FFlag tools). Writing there needs the shell
 * UID, so the app uses Shizuku or root when the user has granted it. Without either, the flags
 * stay saved in the app and Roblox starts normally - the UI says so explicitly.</p>
 */
public final class LaunchController {

    public static final String FLAGS_TMP_PATH = "/data/local/tmp/ClientAppSettings.json";

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "masterstrap-launch");
        thread.setDaemon(true);
        return thread;
    });

    private LaunchController() {
    }

    public static final class PrepareResult {
        public final boolean installed;
        public final String packageName;
        public final boolean flagsEnabled;
        public final boolean injected;
        public final String info;
        public final String warning;

        PrepareResult(boolean installed, String packageName, boolean flagsEnabled,
                      boolean injected, String info, String warning) {
            this.installed = installed;
            this.packageName = packageName;
            this.flagsEnabled = flagsEnabled;
            this.injected = injected;
            this.info = info;
            this.warning = warning;
        }
    }

    public interface Listener {
        void onPrepared(PrepareResult result);
    }

    public static boolean isInstalled(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException error) {
            return false;
        }
    }

    public static String installedVersion(Context context, String packageName) {
        try {
            return context.getPackageManager().getPackageInfo(packageName, 0).versionName;
        } catch (PackageManager.NameNotFoundException error) {
            return null;
        }
    }

    /** Runs flag deployment on a worker thread and posts the result back on the main thread. */
    public static void prepare(Context context, Listener listener) {
        final Context app = context.getApplicationContext();
        final Handler handler = new Handler(Looper.getMainLooper());
        EXECUTOR.execute(() -> {
            PrepareResult result = prepareBlocking(app);
            handler.post(() -> listener.onPrepared(result));
        });
    }

    static PrepareResult prepareBlocking(Context app) {
        MasterstrapSettings settings = App.getMasterstrapSettings();
        RobloxAppType type = RobloxAppType.fromStored(settings.getPreferredRobloxApp());
        String pkg = type.getPackageName();
        boolean installed = isInstalled(app, pkg);
        FlagStore store = FlagStore.get();
        store.save();
        boolean flagsEnabled = settings.isUseFastFlags() && !store.isEmpty();
        boolean injected = false;
        String info = "";
        String warning = null;
        String installedInfo = app.getString(R.string.launcher_not_installed);
        if (!installed) {
            String message = app.getString(R.string.launch_not_installed_message, pkg);
            return new PrepareResult(false, pkg, flagsEnabled, false, installedInfo, message);
        }
        if (settings.isUseFastFlags() && store.isEmpty()) {
            info = app.getString(R.string.launch_no_flags_info);
        } else if (!settings.isUseFastFlags()) {
            info = app.getString(R.string.launch_saved_only_info);
        }
        if (flagsEnabled) {
            ShellExecutor executor = ShellExecutor.get(app);
            ShellExecutor.Result result = executor.writeFile(
                    FLAGS_TMP_PATH, store.toJson(), "0644");
            if (result.ok) {
                injected = true;
                info = app.getString(R.string.launch_injected_info);
                // Force-stop so the next start reads the fresh client settings.
                executor.run("am force-stop " + pkg + " 2>/dev/null || true", 10000);
            } else {
                String detail = result.output.trim();
                if (detail.isEmpty()) {
                    detail = "unknown error";
                }
                warning = "FastFlags were saved inside Masterstrap Free, but writing " + FLAGS_TMP_PATH + " failed.\n\n"
                        + "Roblox will start without custom flags.\n\n"
                        + "Check that Shizuku is running and allowed for Masterstrap Free, or use root, then try Save and launch again. "
                        + "You can also export ClientAppSettings.json from the FastFlag Editor.\n\n"
                        + "Details: " + detail;
                info = app.getString(R.string.launch_saved_only_info);
            }
        }
        return new PrepareResult(true, pkg, flagsEnabled, injected, info, warning);
    }

    /** Starts the chosen Roblox app. Must be called on the main thread. */
    public static boolean launchNow(Activity activity, String packageName) {
        try {
            Intent intent = activity.getPackageManager().getLaunchIntentForPackage(packageName);
            if (intent == null) {
                return false;
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            activity.startActivity(intent);
            return true;
        } catch (Exception error) {
            App.getLogger().writeException("LaunchController.launchNow", error);
            return false;
        }
    }

    public static Intent storeIntent(Context context, String packageName) {
        Intent intent = new Intent(Intent.ACTION_VIEW,
                android.net.Uri.parse("market://details?id=" + packageName));
        if (intent.resolveActivity(context.getPackageManager()) == null) {
            intent = new Intent(Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://play.google.com/store/apps/details?id=" + packageName));
        }
        return intent;
    }
}
