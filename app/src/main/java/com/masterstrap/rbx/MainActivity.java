package com.masterstrap.rbx;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.masterstrap.rbx.DisplayResolutionManager.DisplayInfo;
import com.masterstrap.rbx.UI.ViewModels.GlobalViewModel;

/** Home screen: launch Roblox, open configuration pages, and show live device status. */
public class MainActivity extends BaseActivity {

    private TextView resolutionSummary;
    private TextView backendStatus;
    private TextView versionText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!NativeAbi.isArm64OnlyBuild()) {
            showUnsupportedDevice();
            return;
        }
        setContentView(R.layout.activity_main);

        resolutionSummary = findViewById(R.id.textview_resolution_summary);
        backendStatus = findViewById(R.id.textview_backend_status);
        versionText = findViewById(R.id.textview_version);

        findViewById(R.id.button_launch_roblox).setOnClickListener(v -> LaunchUi.prepareAndLaunch(this));
        findViewById(R.id.button_configure).setOnClickListener(v -> openSettings("fastflag"));
        findViewById(R.id.button_resolution).setOnClickListener(v -> openSettings("resolution"));
        findViewById(R.id.button_games).setOnClickListener(v -> openSettings("games"));
        findViewById(R.id.button_project).setOnClickListener(v ->
                GlobalViewModel.openWebpage(this, App.PROJECT_REPO_URL));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (resolutionSummary != null && !isFinishing()) {
            refreshStatus();
        }
    }

    private void openSettings(String page) {
        Intent intent = new Intent(this, SettingsActivity.class);
        intent.putExtra(SettingsActivity.EXTRA_PAGE, page);
        startActivity(intent);
    }

    private void refreshStatus() {
        DisplayInfo info = DisplayResolutionManager.getDisplayInfo(this);
        String resolution = ResolutionAdvisor.describe(info.logicalWidth, info.logicalHeight)
                + " · " + DisplayResolutionManager.formatRefresh(info.refreshRate)
                + " · " + info.densityDpi + " dpi";
        resolutionSummary.setText(resolution);

        ShellExecutor.Backend backend = ShellExecutor.peekBackend();
        String backendLine;
        if (backend == ShellExecutor.Backend.SHIZUKU) {
            backendLine = getString(R.string.main_backend_shizuku);
        } else if (backend == ShellExecutor.Backend.ROOT) {
            backendLine = getString(R.string.main_backend_root);
        } else if (ShellExecutor.shizukuRunning()) {
            backendLine = "Shizuku is running — allow access on the Resolution page.";
        } else {
            backendLine = getString(R.string.main_backend_none);
        }
        backendStatus.setText(getString(R.string.main_status_line, resolution, backendLine,
                BuildConfig.VERSION_NAME, "build " + BuildConfig.VERSION_CODE));
        versionText.setText("Active flags: " + FlagStore.get().size()
                + " · ABI: " + NativeAbi.describeAbis()
                + " · package " + BuildConfig.APPLICATION_ID);
    }

    private void showUnsupportedDevice() {
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.main_unsupported_title)
                .setMessage(getString(R.string.main_unsupported_message, NativeAbi.describeAbis()))
                .setCancelable(false)
                .setPositiveButton(R.string.common_ok, (d, which) -> finish())
                .create();
        dialog.setOnDismissListener(d -> {
            if (!isFinishing()) {
                finish();
            }
        });
        dialog.show();
    }
}
