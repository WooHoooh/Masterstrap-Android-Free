package com.masterstrap.rbx.UI.Elements.Settings.Pages;

import android.content.Context;
import android.widget.LinearLayout;

import com.masterstrap.rbx.BaseActivity;
import com.masterstrap.rbx.Extensions.CustomUIComponents;
import com.masterstrap.rbx.R;
import com.masterstrap.rbx.UI.ViewModels.Settings.AppearanceViewModel;

/** Appearance preferences: theme and orientation. Both apply immediately. */
public class AppearanceFragment extends SettingsPageFragment {

    @Override
    protected int descriptionRes() {
        return R.string.page_appearance_description;
    }

    @Override
    protected void buildPage(LinearLayout content) {
        Context context = requireContext();
        Class<AppearanceViewModel> vm = AppearanceViewModel.class;

        CustomUIComponents.addSection(context, content, getString(R.string.cat_appearance));
        CustomUIComponents.addDropdown(context, content,
                getString(R.string.appearance_theme_title),
                getString(R.string.appearance_theme_desc),
                new String[]{getString(R.string.appearance_theme_dark), getString(R.string.appearance_theme_light)},
                new String[]{"dark", "light"},
                pair(vm, "get_app_theme", "set_app_theme", String.class));

        CustomUIComponents.ToggleResult portrait = CustomUIComponents.addToggle(context, content,
                getString(R.string.appearance_portrait_title),
                getString(R.string.appearance_portrait_desc),
                pair(vm, "is_force_portrait", "set_force_portrait", boolean.class));
        portrait.onToggle = enabled -> {
            if (getActivity() instanceof BaseActivity) {
                ((BaseActivity) getActivity()).applyOrientationNow();
            }
        };
        CustomUIComponents.addInfo(context, content,
                "Theme changes are applied immediately to every screen. If portrait mode is enabled, the activity rotates to portrait right away.");
    }
}
