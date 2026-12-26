package com.masterstrap.rbx;

import android.app.Activity;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Shared "Save and launch" UI flow used by the home screen and the settings screen. */
public final class LaunchUi {

    private LaunchUi() {
    }

    public static void prepareAndLaunch(Activity activity) {
        final AlertDialog progress = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.main_preparing_title)
                .setMessage(R.string.main_preparing_message)
                .setCancelable(false)
                .show();
        LaunchController.prepare(activity, result -> {
            if (activity.isFinishing()) {
                return;
            }
            try {
                progress.dismiss();
            } catch (Exception ignored) {
            }
            if (!result.installed) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(R.string.launch_not_installed_title)
                        .setMessage(result.warning != null ? result.warning
                                : activity.getString(R.string.launch_not_installed_message, result.packageName))
                        .setPositiveButton(R.string.launch_open_store, (dialog, which) -> {
                            try {
                                activity.startActivity(LaunchController.storeIntent(activity, result.packageName));
                            } catch (Exception error) {
                                App.getLogger().writeException("LaunchUi.openStore", error);
                            }
                        })
                        .setNegativeButton(R.string.common_cancel, null)
                        .show();
                return;
            }
            if (result.warning != null) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(R.string.launch_not_injected_title)
                        .setMessage(result.warning)
                        .setPositiveButton(R.string.launch_anyway, (dialog, which) -> launch(activity, result))
                        .setNegativeButton(R.string.common_cancel, null)
                        .show();
            } else {
                launch(activity, result);
            }
        });
    }

    private static void launch(Activity activity, LaunchController.PrepareResult result) {
        boolean started = LaunchController.launchNow(activity, result.packageName);
        if (!started) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.launch_not_installed_title)
                    .setMessage(activity.getString(R.string.launch_launch_failed, result.packageName))
                    .setPositiveButton(R.string.common_ok, null)
                    .show();
            return;
        }
        if (result.info != null && !result.info.isEmpty()) {
            Toast.makeText(activity, result.info, Toast.LENGTH_LONG).show();
        }
    }
}
