package com.masterstrap.rbx.UI.Elements.Settings.Pages;

import android.content.Context;
import android.widget.LinearLayout;

import com.masterstrap.rbx.Enums.RobloxAppType;
import com.masterstrap.rbx.Extensions.CustomUIComponents;
import com.masterstrap.rbx.LaunchController;
import com.masterstrap.rbx.R;
import com.masterstrap.rbx.UI.ViewModels.Settings.BehaviourViewModel;

/** Launcher preferences: Roblox app variant, frame-rate limit and install status. */
public class BehaviourFragment extends SettingsPageFragment {

    @Override
    protected int descriptionRes() {
        return R.string.page_launcher_description;
    }

    @Override
    protected void buildPage(LinearLayout content) {
        Context context = requireContext();
        Class<BehaviourViewModel> vm = BehaviourViewModel.class;

        CustomUIComponents.addSection(context, content, getString(R.string.cat_launcher));
        CustomUIComponents.addDropdown(context, content,
                getString(R.string.launcher_preferred_title),
                getString(R.string.launcher_preferred_desc),
                new String[]{"Global", "VNG (Vietnam)"},
                new String[]{"GLOBAL", "VNG"},
                pair(vm, "get_preferred_roblox_app", "set_preferred_roblox_app", String.class));

        CustomUIComponents.addSection(context, content, getString(R.string.fastflag_section_performance));
        CustomUIComponents.addTextbox(context, content,
                getString(R.string.launcher_fps_title),
                getString(R.string.launcher_fps_desc),
                getString(R.string.launcher_fps_hint),
                "number",
                pair(vm, "get_framerate_limit", "set_framerate_limit", String.class));
        CustomUIComponents.addInfo(context, content,
                "The frame-rate limit is written into the active FastFlags (DFIntTaskSchedulerTargetFps and related flags). "
                        + "It takes effect in Roblox when FastFlags are applied through Shizuku or root, and Roblox's allowlist may ignore local flags on newer builds.");

        CustomUIComponents.addSection(context, content, getString(R.string.launcher_install_title));
        StringBuilder sb = new StringBuilder();
        for (RobloxAppType type : RobloxAppType.values()) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            String version = LaunchController.installedVersion(context, type.getPackageName());
            if (version != null) {
                sb.append(context.getString(R.string.launcher_installed_fmt,
                        type.getDisplayName() + " (" + type.getPackageName() + ")", version));
            } else {
                sb.append(type.getDisplayName()).append(" (").append(type.getPackageName()).append("): ")
                        .append(context.getString(R.string.launcher_not_installed));
            }
        }
        CustomUIComponents.addInfo(context, content, sb.toString());
    }
}
