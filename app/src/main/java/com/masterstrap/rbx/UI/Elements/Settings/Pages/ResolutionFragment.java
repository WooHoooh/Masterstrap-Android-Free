package com.masterstrap.rbx.UI.Elements.Settings.Pages;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.masterstrap.rbx.App;
import com.masterstrap.rbx.DisplayResolutionManager;
import com.masterstrap.rbx.DisplayResolutionManager.DisplayInfo;
import com.masterstrap.rbx.DisplayResolutionManager.ModeInfo;
import com.masterstrap.rbx.DisplayResolutionManager.WmSize;
import com.masterstrap.rbx.FlagPresets;
import com.masterstrap.rbx.MasterstrapSettings;
import com.masterstrap.rbx.NativeAbi;
import com.masterstrap.rbx.R;
import com.masterstrap.rbx.ResolutionAdvisor;
import com.masterstrap.rbx.ShellExecutor;
import com.masterstrap.rbx.UI.ViewModels.GlobalViewModel;
import com.masterstrap.rbx.UI.ViewModels.Settings.LocalPreferencesViewModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.Shizuku;

/**
 * Screen resolution page. Implements the three honest resolution layers:
 * 1) per-window display modes (documented API, no privileges),
 * 2) system-wide custom resolution with wm size through Shizuku/root and a 10 second
 *    keep/revert confirmation,
 * 3) Roblox render resolution through the real DFIntDebugDynamicRenderKiloPixels FastFlag.
 */
public class ResolutionFragment extends Fragment {

    private static final int REQUEST_SHIZUKU = 4001;
    private static final int CONFIRM_SECONDS = 10;

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "masterstrap-resolution");
        thread.setDaemon(true);
        return thread;
    });
    private final Handler main = new Handler(Looper.getMainLooper());

    private MasterstrapSettings settings;

    private TextView displayInfo;
    private TextView modeStatus;
    private TextView privilegeStatus;
    private TextView sizeStatus;
    private TextView robloxStatus;
    private TextView privilegeAction;
    private Spinner modesSpinner;
    private Spinner presetsSpinner;
    private Spinner robloxSpinner;
    private EditText widthInput;
    private EditText heightInput;

    private final List<ModeInfo> modes = new ArrayList<>();
    private final List<String> modeLabels = new ArrayList<>();
    private DisplayInfo lastInfo;
    private WmSize lastWm;
    private boolean busy;

    private AlertDialog keepDialog;
    private Runnable keepTicker;
    private int keepSeconds;
    private boolean keepHandled;
    private WmSize pendingPrevious;
    private int pendingWidth;
    private int pendingHeight;

    private final Shizuku.OnRequestPermissionResultListener permissionListener = (requestCode, grantResult) -> {
        if (requestCode == REQUEST_SHIZUKU && isAdded()) {
            refreshAll();
        }
    };

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        ShellExecutor.addPermissionListener(permissionListener);
    }

    @Override
    public void onDetach() {
        ShellExecutor.removePermissionListener(permissionListener);
        super.onDetach();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_resolution, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        settings = App.getMasterstrapSettings();

        ((TextView) view.findViewById(R.id.textview_description)).setText(R.string.resolution_description);
        displayInfo = view.findViewById(R.id.textview_display_info);
        modeStatus = view.findViewById(R.id.textview_mode_status);
        privilegeStatus = view.findViewById(R.id.textview_privilege_status);
        sizeStatus = view.findViewById(R.id.textview_size_status);
        robloxStatus = view.findViewById(R.id.textview_roblox_res_status);
        privilegeAction = view.findViewById(R.id.button_privilege_action);
        modesSpinner = view.findViewById(R.id.spinner_modes);
        presetsSpinner = view.findViewById(R.id.spinner_presets);
        robloxSpinner = view.findViewById(R.id.spinner_roblox_res);
        widthInput = view.findViewById(R.id.edittext_width);
        heightInput = view.findViewById(R.id.edittext_height);

        modesSpinner.setAdapter(spinnerAdapter(modeLabels));
        modesSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                // Applying happens only when the user taps "Apply mode".
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        presetsSpinner.setAdapter(spinnerAdapter(Arrays.asList(getResources().getStringArray(R.array.resolution_presets))));
        presetsSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                if (lastInfo != null) {
                    fillPreset(position);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        robloxSpinner.setAdapter(spinnerAdapter(Arrays.asList(FlagPresets.DYN_TAGS)));
        robloxSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                // The flag is written only when the user taps the save button.
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        view.findViewById(R.id.button_apply_mode).setOnClickListener(v -> applySelectedMode());
        view.findViewById(R.id.button_reset_mode).setOnClickListener(v -> resetMode());
        view.findViewById(R.id.button_apply_size).setOnClickListener(v -> applyCustomSize());
        view.findViewById(R.id.button_restore_size).setOnClickListener(v -> restorePreviousSize());
        view.findViewById(R.id.button_apply_roblox_res).setOnClickListener(v -> saveRobloxResolution());
        privilegeAction.setOnClickListener(v -> onPrivilegeAction());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (displayInfo != null) {
            refreshAll();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        main.removeCallbacksAndMessages(null);
        if (keepDialog != null && keepDialog.isShowing()) {
            boolean pending = !keepHandled;
            keepHandled = true;
            try {
                keepDialog.dismiss();
            } catch (Exception ignored) {
            }
            keepDialog = null;
            if (pending) {
                final WmSize previous = pendingPrevious;
                final Context app = requireContext().getApplicationContext();
                new Thread(() -> {
                    try {
                        ShellExecutor exec = ShellExecutor.get(app);
                        if (exec.detectBackend() != ShellExecutor.Backend.NONE) {
                            DisplayResolutionManager.restoreWmSize(exec, previous);
                        }
                    } catch (Exception ignored) {
                    }
                }, "masterstrap-resolution-revert").start();
            }
        }
        executor.shutdownNow();
    }

    private ArrayAdapter<String> spinnerAdapter(List<String> labels) {
        Context context = requireContext();
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(context, android.R.layout.simple_spinner_item, labels) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.textPrimary));
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                tv.setPadding(dp(2), dp(8), dp(2), dp(8));
                return tv;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(position, convertView, parent);
                tv.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.textPrimary));
                tv.setBackgroundColor(androidx.core.content.ContextCompat.getColor(context, R.color.surfaceCard));
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                tv.setPadding(dp(12), dp(10), dp(12), dp(10));
                return tv;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }

    // ---- Refresh ----

    private void refreshAll() {
        if (displayInfo == null || !isAdded()) {
            return;
        }
        final Context context = requireContext();
        final DisplayInfo info = DisplayResolutionManager.getDisplayInfo(context);
        lastInfo = info;
        populateModes(info);
        updateModeSummary(info);
        updateRobloxUi();
        updatePrivilegeUi();
        updateDisplayInfo(info, lastWm);

        ShellExecutor.Backend backend = ShellExecutor.peekBackend();
        if (backend != ShellExecutor.Backend.NONE) {
            final Context app = context.getApplicationContext();
            executor.execute(() -> {
                ShellExecutor exec = ShellExecutor.get(app);
                WmSize wm = exec.detectBackend() == ShellExecutor.Backend.NONE
                        ? null : DisplayResolutionManager.queryWmSize(exec);
                main.post(() -> {
                    if (!isAdded() || displayInfo == null) {
                        return;
                    }
                    lastWm = wm;
                    updateDisplayInfo(info, wm);
                    onWmSizeQueried(wm);
                });
            });
        } else {
            lastWm = null;
            updateDisplayInfo(info, null);
            updateSizeStatusNoBackend();
            prefillSizeInputs(info);
        }
    }

    private void populateModes(DisplayInfo info) {
        modes.clear();
        modes.addAll(info.modes);
        modeLabels.clear();
        for (ModeInfo mode : modes) {
            modeLabels.add(mode.label());
        }
        modesSpinner.setAdapter(spinnerAdapter(modeLabels));
        int select = 0;
        for (int i = 0; i < modes.size(); i++) {
            if (info.preferredModeId > 0 && modes.get(i).modeId == info.preferredModeId) {
                select = i;
                break;
            }
            if (modes.get(i).modeId == info.modeId) {
                select = i;
            }
        }
        if (!modes.isEmpty()) {
            modesSpinner.setSelection(select, false);
        }
    }

    private void updateDisplayInfo(DisplayInfo info, WmSize wm) {
        String requested = "system default";
        if (info.preferredModeId > 0) {
            ModeInfo preferred = DisplayResolutionManager.findMode(info.modes, info.preferredModeId);
            requested = preferred != null ? preferred.label() : ("mode " + info.preferredModeId);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Physical mode: ").append(ResolutionAdvisor.describe(info.physicalWidth, info.physicalHeight))
                .append(" @ ").append(DisplayResolutionManager.formatRefresh(info.refreshRate)).append('\n');
        sb.append("Android window resolution: ").append(ResolutionAdvisor.describe(info.logicalWidth, info.logicalHeight)).append('\n');
        if (wm == null) {
            sb.append("System wm size: ").append(getString(R.string.resolution_unknown_override)).append('\n');
        } else if (!wm.hasPhysical()) {
            sb.append("System wm size: unknown (wm size returned no data)\n");
        } else {
            sb.append("System wm size: ").append(ResolutionAdvisor.describe(wm.physicalWidth, wm.physicalHeight));
            if (wm.hasOverride()) {
                sb.append(" · override ").append(ResolutionAdvisor.describe(wm.overrideWidth, wm.overrideHeight));
            } else {
                sb.append(" · no override");
            }
            sb.append('\n');
        }
        sb.append("Density: ").append(info.densityDpi).append(" dpi\n");
        sb.append("ABI: ").append(NativeAbi.describeAbis()).append('\n');
        sb.append("Supported display modes: ").append(info.modes.size()).append('\n');
        sb.append("Window mode request: ").append(requested);
        displayInfo.setText(sb.toString());
    }

    private void updateModeSummary(DisplayInfo info) {
        ModeInfo current = DisplayResolutionManager.findMode(info.modes, info.modeId);
        String currentLabel = current != null ? current.label()
                : ResolutionAdvisor.describe(info.physicalWidth, info.physicalHeight);
        StringBuilder sb = new StringBuilder(getString(R.string.resolution_mode_now_using, currentLabel));
        if (info.preferredModeId > 0 && info.preferredModeId != info.modeId) {
            ModeInfo preferred = DisplayResolutionManager.findMode(info.modes, info.preferredModeId);
            String wanted = preferred != null ? preferred.label() : ("mode " + info.preferredModeId);
            sb.append('\n').append(getString(R.string.resolution_mode_requested, wanted));
        }
        modeStatus.setText(sb.toString());
    }

    private void updateRobloxUi() {
        LocalPreferencesViewModel vm = new LocalPreferencesViewModel();
        String tag = vm.getPresetDynamicResolution();
        int index = 0;
        for (int i = 0; i < FlagPresets.DYN_TAGS.length; i++) {
            if (FlagPresets.DYN_TAGS[i].equals(tag)) {
                index = i;
                break;
            }
        }
        robloxSpinner.setSelection(index, false);
        updateRobloxStatus(tag, false);
    }

    private void updateRobloxStatus(String tag, boolean justSaved) {
        int index = 0;
        for (int i = 0; i < FlagPresets.DYN_TAGS.length; i++) {
            if (FlagPresets.DYN_TAGS[i].equals(tag)) {
                index = i;
                break;
            }
        }
        Object value = FlagPresets.DYN_VALUES[index];
        String text;
        if (value == null) {
            text = getString(R.string.resolution_roblox_status_auto);
        } else {
            String label = FlagPresets.DYN_TAGS[index];
            text = getString(R.string.resolution_roblox_status_fmt, String.valueOf(value), label);
        }
        if (justSaved) {
            text = getString(R.string.resolution_roblox_saved) + "\n" + text;
        }
        robloxStatus.setText(text);
    }

    private void updatePrivilegeUi() {
        if (!isAdded() || privilegeStatus == null) {
            return;
        }
        Context context = requireContext();
        boolean installed = ShellExecutor.isShizukuInstalled(context);
        boolean running = ShellExecutor.shizukuRunning();
        boolean granted = ShellExecutor.shizukuGranted();
        boolean root = ShellExecutor.isRootKnownAvailable();
        if (granted) {
            privilegeStatus.setText(R.string.resolution_privilege_ready_shizuku);
            privilegeAction.setText(R.string.resolution_shizuku_ready);
        } else if (running) {
            privilegeStatus.setText(R.string.resolution_privilege_shizuku_no_permission);
            privilegeAction.setText(R.string.resolution_shizuku_request);
        } else if (installed) {
            privilegeStatus.setText(R.string.resolution_privilege_shizuku_not_running);
            privilegeAction.setText(R.string.resolution_shizuku_open_app);
        } else if (root) {
            privilegeStatus.setText(R.string.resolution_privilege_ready_root);
            privilegeAction.setText(R.string.main_backend_root);
        } else {
            privilegeStatus.setText(getString(R.string.resolution_privilege_none) + "\n" + getString(R.string.resolution_root_hint));
            privilegeAction.setText(R.string.resolution_shizuku_open_setup);
        }
    }

    private void prefillSizeInputs(DisplayInfo info) {
        if (!TextUtils.isEmpty(widthInput.getText()) || !TextUtils.isEmpty(heightInput.getText())) {
            return;
        }
        int w = settings.getCustomWidth();
        int h = settings.getCustomHeight();
        if (w > 0 && h > 0) {
            widthInput.setText(String.valueOf(w));
            heightInput.setText(String.valueOf(h));
        } else if (info.physicalWidth > 0 && info.physicalHeight > 0) {
            widthInput.setText(String.valueOf(info.physicalWidth));
            heightInput.setText(String.valueOf(info.physicalHeight));
        }
    }

    private void updateSizeStatusNoBackend() {
        String active = settings.getActiveCustomResolution();
        if (!active.isEmpty()) {
            sizeStatus.setText(getString(R.string.resolution_saved_custom_no_backend, active));
        } else {
            sizeStatus.setText(R.string.resolution_no_backend_status);
        }
    }

    private void onWmSizeQueried(WmSize wm) {
        String active = settings.getActiveCustomResolution();
        if (wm != null && wm.hasPhysical()) {
            if (wm.hasOverride()) {
                sizeStatus.setText("Active system override: " + ResolutionAdvisor.describe(wm.overrideWidth, wm.overrideHeight)
                        + " (physical " + ResolutionAdvisor.describe(wm.physicalWidth, wm.physicalHeight) + ").");
                if (active.isEmpty()) {
                    // An override exists that this app did not record: offer to reset it via Restore.
                    settings.setActiveCustomResolution(wm.overrideText());
                    settings.setBaselineOverride("");
                }
            } else {
                sizeStatus.setText(R.string.resolution_no_override_active);
                if (!active.isEmpty()) {
                    settings.setActiveCustomResolution("");
                    settings.setBaselineOverride("");
                }
            }
        }
        prefillSizeInputs(lastInfo);
    }

    private void fillPreset(int position) {
        if (lastInfo == null) {
            return;
        }
        int baseW = lastInfo.physicalWidth > 0 ? lastInfo.physicalWidth : lastInfo.logicalWidth;
        int baseH = lastInfo.physicalHeight > 0 ? lastInfo.physicalHeight : lastInfo.logicalHeight;
        if (baseW <= 0 || baseH <= 0) {
            return;
        }
        int w;
        int h;
        if (position == 0) {
            w = baseW;
            h = baseH;
        } else if (position == 1) {
            w = even(Math.round(baseW * 0.75f));
            h = even(Math.round(baseH * 0.75f));
        } else if (position == 2) {
            w = even(baseW / 2);
            h = even(baseH / 2);
        } else {
            return;
        }
        widthInput.setText(String.valueOf(w));
        heightInput.setText(String.valueOf(h));
    }

    private static int even(int value) {
        int even = Math.max(2, value - (value % 2));
        return even;
    }

    // ---- Per-window display mode ----

    private void applySelectedMode() {
        if (modes.isEmpty()) {
            modeStatus.setText("No display modes reported by Android.");
            return;
        }
        int position = modesSpinner.getSelectedItemPosition();
        if (position < 0 || position >= modes.size()) {
            position = 0;
        }
        final ModeInfo mode = modes.get(position);
        DisplayResolutionManager.applyMode(requireActivity(), mode.modeId, true);
        modeStatus.setText(getString(R.string.resolution_mode_requested, mode.label()));
        main.postDelayed(() -> {
            if (!isAdded() || modeStatus == null) {
                return;
            }
            DisplayInfo now = DisplayResolutionManager.getDisplayInfo(requireContext());
            lastInfo = now;
            ModeInfo current = DisplayResolutionManager.findMode(now.modes, now.modeId);
            boolean applied = (current != null && current.modeId == mode.modeId)
                    || (now.physicalWidth == mode.width && now.physicalHeight == mode.height);
            String appliedLabel = current != null ? current.label()
                    : ResolutionAdvisor.describe(now.physicalWidth, now.physicalHeight);
            updateDisplayInfo(now, lastWm);
            if (applied) {
                modeStatus.setText(getString(R.string.resolution_mode_now_using, appliedLabel));
            } else {
                modeStatus.setText(getString(R.string.resolution_mode_kept, mode.label(), appliedLabel));
            }
        }, 800);
    }

    private void resetMode() {
        DisplayResolutionManager.clearMode(requireActivity());
        modeStatus.setText(R.string.resolution_mode_reset);
        main.postDelayed(() -> {
            if (isAdded()) {
                refreshAll();
            }
        }, 600);
    }

    // ---- Privilege action ----

    private void onPrivilegeAction() {
        if (ShellExecutor.shizukuGranted()) {
            Toast.makeText(requireContext(), R.string.resolution_shizuku_ready, Toast.LENGTH_SHORT).show();
            refreshAll();
            return;
        }
        if (ShellExecutor.shizukuRunning()) {
            ShellExecutor.requestShizukuPermission(REQUEST_SHIZUKU);
            return;
        }
        Context context = requireContext();
        if (ShellExecutor.isShizukuInstalled(context)) {
            Intent launch = context.getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
            if (launch != null) {
                try {
                    startActivity(launch);
                } catch (Exception error) {
                    GlobalViewModel.openWebpage(context, App.SHIZUKU_URL);
                }
            } else {
                GlobalViewModel.openWebpage(context, App.SHIZUKU_URL);
            }
        } else {
            GlobalViewModel.openWebpage(context, App.SHIZUKU_URL);
        }
        main.postDelayed(() -> {
            if (isAdded()) {
                refreshAll();
            }
        }, 800);
    }

    // ---- Roblox render resolution ----

    private void saveRobloxResolution() {
        int position = robloxSpinner.getSelectedItemPosition();
        if (position < 0 || position >= FlagPresets.DYN_TAGS.length) {
            position = 0;
        }
        String tag = FlagPresets.DYN_TAGS[position];
        new LocalPreferencesViewModel().setPresetDynamicResolution(tag);
        updateRobloxStatus(tag, true);
        Toast.makeText(requireContext(), R.string.resolution_roblox_saved, Toast.LENGTH_SHORT).show();
    }

    // ---- Custom system resolution ----

    private void applyCustomSize() {
        if (busy || !isAdded()) {
            return;
        }
        if (lastInfo == null) {
            lastInfo = DisplayResolutionManager.getDisplayInfo(requireContext());
        }
        int nativeW = lastInfo.physicalWidth > 0 ? lastInfo.physicalWidth : lastInfo.logicalWidth;
        int nativeH = lastInfo.physicalHeight > 0 ? lastInfo.physicalHeight : lastInfo.logicalHeight;
        final ResolutionAdvisor.Check check = ResolutionAdvisor.check(
                widthInput.getText().toString(), heightInput.getText().toString(), nativeW, nativeH);
        if (!check.ok) {
            sizeStatus.setText(check.error);
            Toast.makeText(requireContext(), check.error, Toast.LENGTH_LONG).show();
            return;
        }
        if (check.aspectWarning) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.resolution_aspect_title)
                    .setMessage(getString(R.string.resolution_aspect_message, check.warning,
                            ResolutionAdvisor.describe(nativeW, nativeH)))
                    .setPositiveButton(R.string.resolution_continue,
                            (dialog, which) -> startApplySize(check.width, check.height))
                    .setNegativeButton(R.string.common_cancel, null)
                    .show();
        } else {
            startApplySize(check.width, check.height);
        }
    }

    private void startApplySize(final int width, final int height) {
        busy = true;
        sizeStatus.setText(R.string.resolution_checking_backend);
        final Context app = requireContext().getApplicationContext();
        executor.execute(() -> {
            ShellExecutor exec = ShellExecutor.get(app);
            ShellExecutor.Backend backend = exec.detectBackend();
            if (backend == ShellExecutor.Backend.NONE) {
                main.post(() -> {
                    if (!isAdded()) {
                        return;
                    }
                    busy = false;
                    updatePrivilegeUi();
                    updateSizeStatusNoBackend();
                    showNoPrivilegeDialog();
                });
                return;
            }
            final WmSize before = DisplayResolutionManager.queryWmSize(exec);
            final ShellExecutor.Result result = DisplayResolutionManager.applyWmSize(exec, width, height);
            try {
                Thread.sleep(900);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            final WmSize after = DisplayResolutionManager.queryWmSize(exec);
            final boolean verified = after.hasOverride()
                    && after.overrideWidth == width && after.overrideHeight == height;
            if (!verified) {
                // Put the display back to the state it had before this attempt.
                if (before != null && before.hasPhysical()) {
                    DisplayResolutionManager.restoreWmSize(exec, before);
                }
                final String detail = result.output.trim();
                main.post(() -> {
                    if (!isAdded()) {
                        return;
                    }
                    busy = false;
                    String reason = detail.isEmpty()
                            ? "wm size did not change the display" : detail;
                    sizeStatus.setText(getString(R.string.resolution_apply_failed, reason));
                    refreshAfterChange();
                });
                return;
            }
            main.post(() -> {
                if (!isAdded()) {
                    return;
                }
                busy = false;
                onApplySucceeded(width, height, before, after);
            });
        });
    }

    private void showNoPrivilegeDialog() {
        if (!isAdded()) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.resolution_no_privilege_title)
                .setMessage(R.string.resolution_no_privilege_message)
                .setPositiveButton(R.string.common_ok, null)
                .show();
    }

    private void onApplySucceeded(int width, int height, WmSize before, WmSize after) {
        pendingPrevious = before;
        pendingWidth = width;
        pendingHeight = height;
        keepHandled = false;
        if (settings.getActiveCustomResolution().isEmpty()) {
            settings.setBaselineOverride(before != null ? before.overrideText() : "");
        }
        settings.setCustomResolution(width, height);
        sizeStatus.setText(getString(R.string.resolution_applying, width + " × " + height));
        lastWm = after;
        DisplayInfo info = DisplayResolutionManager.getDisplayInfo(requireContext());
        lastInfo = info;
        updateDisplayInfo(info, after);
        showKeepDialog(width, height);
    }

    private void showKeepDialog(final int width, final int height) {
        final String sizeText = width + " × " + height;
        keepSeconds = CONFIRM_SECONDS;
        keepDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.resolution_confirm_title)
                .setMessage(getString(R.string.resolution_confirm_message, sizeText, keepSeconds))
                .setCancelable(false)
                .setPositiveButton(R.string.resolution_keep, (dialog, which) -> confirmKeep())
                .setNegativeButton(R.string.resolution_revert, (dialog, which) -> revertPending())
                .create();
        keepDialog.setCanceledOnTouchOutside(false);
        keepDialog.show();
        keepTicker = new Runnable() {
            @Override
            public void run() {
                if (keepDialog == null || !keepDialog.isShowing() || keepHandled) {
                    return;
                }
                keepSeconds--;
                if (keepSeconds <= 0) {
                    revertPending();
                    return;
                }
                keepDialog.setMessage(getString(R.string.resolution_confirm_message, sizeText, keepSeconds));
                main.postDelayed(this, 1000);
            }
        };
        main.postDelayed(keepTicker, 1000);
    }

    private void cancelKeepTicker() {
        if (keepTicker != null) {
            main.removeCallbacks(keepTicker);
            keepTicker = null;
        }
    }

    private void confirmKeep() {
        if (keepHandled) {
            return;
        }
        keepHandled = true;
        cancelKeepTicker();
        if (keepDialog != null) {
            try {
                keepDialog.dismiss();
            } catch (Exception ignored) {
            }
            keepDialog = null;
        }
        String size = pendingWidth + "x" + pendingHeight;
        settings.setActiveCustomResolution(size);
        settings.setCustomResolution(pendingWidth, pendingHeight);
        sizeStatus.setText(getString(R.string.resolution_kept_status, pendingWidth + " × " + pendingHeight));
        Toast.makeText(requireContext(), R.string.resolution_kept_toast, Toast.LENGTH_SHORT).show();
    }

    private void revertPending() {
        if (keepHandled) {
            return;
        }
        keepHandled = true;
        cancelKeepTicker();
        if (keepDialog != null) {
            try {
                keepDialog.dismiss();
            } catch (Exception ignored) {
            }
            keepDialog = null;
        }
        if (!isAdded()) {
            return;
        }
        restoreAsync(pendingPrevious, true);
    }

    private void refreshAfterChange() {
        if (!isAdded() || displayInfo == null) {
            return;
        }
        DisplayInfo info = DisplayResolutionManager.getDisplayInfo(requireContext());
        lastInfo = info;
        updateDisplayInfo(info, lastWm);
        updateModeSummary(info);
    }

    private void restoreAsync(final WmSize target, final boolean allowWithoutBackend) {
        if (busy) {
            return;
        }
        busy = true;
        sizeStatus.setText(R.string.resolution_reverting);
        final Context app = requireContext().getApplicationContext();
        executor.execute(() -> {
            ShellExecutor exec = ShellExecutor.get(app);
            if (exec.detectBackend() == ShellExecutor.Backend.NONE) {
                main.post(() -> {
                    if (!isAdded()) {
                        return;
                    }
                    busy = false;
                    if (allowWithoutBackend) {
                        showNoPrivilegeDialog();
                    }
                    updatePrivilegeUi();
                    updateSizeStatusNoBackend();
                });
                return;
            }
            final ShellExecutor.Result result = DisplayResolutionManager.restoreWmSize(exec, target);
            try {
                Thread.sleep(700);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            final WmSize after = DisplayResolutionManager.queryWmSize(exec);
            final boolean ok;
            if (target != null && target.hasOverride()) {
                ok = after.hasOverride() && after.overrideWidth == target.overrideWidth
                        && after.overrideHeight == target.overrideHeight;
            } else {
                ok = !after.hasPhysical() || !after.hasOverride();
            }
            main.post(() -> {
                if (!isAdded()) {
                    return;
                }
                busy = false;
                if (ok) {
                    settings.setActiveCustomResolution("");
                    settings.setBaselineOverride("");
                    Toast.makeText(requireContext(), R.string.resolution_reverted_toast, Toast.LENGTH_SHORT).show();
                } else {
                    String detail = result.output.trim();
                    if (detail.isEmpty()) {
                        detail = "wm size reset did not remove the override";
                    }
                    sizeStatus.setText(getString(R.string.resolution_restore_failed, detail));
                }
                refreshAll();
            });
        });
    }

    private void restorePreviousSize() {
        if (busy || !isAdded()) {
            return;
        }
        busy = true;
        sizeStatus.setText(R.string.resolution_checking_backend);
        final Context app = requireContext().getApplicationContext();
        executor.execute(() -> {
            ShellExecutor exec = ShellExecutor.get(app);
            if (exec.detectBackend() == ShellExecutor.Backend.NONE) {
                main.post(() -> {
                    if (!isAdded()) {
                        return;
                    }
                    busy = false;
                    updatePrivilegeUi();
                    updateSizeStatusNoBackend();
                    showNoPrivilegeDialog();
                });
                return;
            }
            final WmSize current = DisplayResolutionManager.queryWmSize(exec);
            if (current == null || !current.hasPhysical() || !current.hasOverride()) {
                main.post(() -> {
                    if (!isAdded()) {
                        return;
                    }
                    busy = false;
                    settings.setActiveCustomResolution("");
                    settings.setBaselineOverride("");
                    sizeStatus.setText(R.string.resolution_no_override_active);
                    refreshAll();
                });
                return;
            }
            final WmSize target = baselineTarget(settings.getBaselineOverride(), current);
            final ShellExecutor.Result result = DisplayResolutionManager.restoreWmSize(exec, target);
            try {
                Thread.sleep(700);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            final WmSize after = DisplayResolutionManager.queryWmSize(exec);
            final boolean ok;
            if (target.hasOverride()) {
                ok = after.hasOverride() && after.overrideWidth == target.overrideWidth
                        && after.overrideHeight == target.overrideHeight;
            } else {
                ok = !after.hasPhysical() || !after.hasOverride();
            }
            main.post(() -> {
                if (!isAdded()) {
                    return;
                }
                busy = false;
                if (ok) {
                    settings.setActiveCustomResolution("");
                    settings.setBaselineOverride("");
                    Toast.makeText(requireContext(), R.string.resolution_reverted_toast, Toast.LENGTH_SHORT).show();
                } else {
                    String detail = result.output.trim();
                    if (detail.isEmpty()) {
                        detail = "the override is still active";
                    }
                    sizeStatus.setText(getString(R.string.resolution_restore_failed, detail));
                }
                refreshAll();
            });
        });
    }

    /** Parses a stored "WxH" baseline override. Empty or invalid means "no override" (reset). */
    static WmSize baselineTarget(String baseline, WmSize currentPhysical) {
        int pw = currentPhysical != null ? currentPhysical.physicalWidth : 0;
        int ph = currentPhysical != null ? currentPhysical.physicalHeight : 0;
        if (baseline != null) {
            String text = baseline.trim().toLowerCase(java.util.Locale.US);
            int x = text.indexOf('x');
            if (x > 0) {
                try {
                    int w = Integer.parseInt(text.substring(0, x).trim());
                    int h = Integer.parseInt(text.substring(x + 1).trim());
                    if (w > 0 && h > 0) {
                        return new WmSize(pw, ph, w, h);
                    }
                } catch (NumberFormatException ignored) {
                    // Fall through to reset.
                }
            }
        }
        return new WmSize(pw, ph, 0, 0);
    }
}
