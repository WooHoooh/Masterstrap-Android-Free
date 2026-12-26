package com.masterstrap.rbx.UI.Elements.Settings.Pages;

import android.content.Context;
import android.widget.LinearLayout;

import com.masterstrap.rbx.Extensions.CustomUIComponents;
import com.masterstrap.rbx.FlagPresets;
import com.masterstrap.rbx.R;
import com.masterstrap.rbx.SettingsActivity;
import com.masterstrap.rbx.UI.ViewModels.Settings.LocalPreferencesViewModel;

/** FastFlag landing page: editor entry, management switch and real flag presets. */
public class FastFlagFragment extends SettingsPageFragment {

    @Override
    protected int descriptionRes() {
        return R.string.fastflag_description;
    }

    @Override
    protected void buildPage(LinearLayout content) {
        Context context = requireContext();
        Class<LocalPreferencesViewModel> vm = LocalPreferencesViewModel.class;

        CustomUIComponents.addButton(context, content,
                getString(R.string.fastflag_editor_button_title),
                getString(R.string.fastflag_editor_button_desc),
                v -> {
                    if (getActivity() instanceof SettingsActivity) {
                        ((SettingsActivity) getActivity()).movePage("editor");
                    }
                });

        CustomUIComponents.addToggle(context, content,
                getString(R.string.fastflag_manage_title),
                getString(R.string.fastflag_manage_description),
                pair(vm, "isUseFastFlags", "setUseFastFlags", boolean.class));

        CustomUIComponents.addSection(context, content, getString(R.string.fastflag_section_graphics));
        CustomUIComponents.addDropdown(context, content,
                getString(R.string.fastflag_msaa_title), getString(R.string.fastflag_msaa_desc),
                FlagPresets.MSAA_TAGS,
                pair(vm, "getPresetMsaaQuality", "setPresetMsaaQuality", String.class));
        CustomUIComponents.addDropdown(context, content,
                getString(R.string.fastflag_frm_title), getString(R.string.fastflag_frm_desc),
                FlagPresets.FRM_TAGS,
                pair(vm, "getPresetFrmQuality", "setPresetFrmQuality", String.class));
        CustomUIComponents.addDropdown(context, content,
                getString(R.string.fastflag_rendering_mode_title), getString(R.string.fastflag_rendering_mode_desc),
                FlagPresets.RENDER_TAGS,
                pair(vm, "getPresetRenderingMode", "setPresetRenderingMode", String.class));
        CustomUIComponents.addDropdown(context, content,
                getString(R.string.fastflag_dynamic_resolution_title), getString(R.string.fastflag_dynamic_resolution_desc),
                FlagPresets.DYN_TAGS,
                pair(vm, "getPresetDynamicResolution", "setPresetDynamicResolution", String.class));
        CustomUIComponents.addDropdown(context, content,
                getString(R.string.fastflag_texture_quality_title), getString(R.string.fastflag_texture_quality_desc),
                FlagPresets.TEX_TAGS,
                pair(vm, "getPresetTextureQuality", "setPresetTextureQuality", String.class));

        CustomUIComponents.addSection(context, content, getString(R.string.fastflag_section_performance));
        addToggle(context, vm, content, "isPresetFpsBoost", "setPresetFpsBoost",
                R.string.fastflag_fps_boost_title, R.string.fastflag_fps_boost_desc);
        addToggle(context, vm, content, "isPresetLowPolyMeshes", "setPresetLowPolyMeshes",
                R.string.fastflag_low_poly_title, R.string.fastflag_low_poly_desc);
        addToggle(context, vm, content, "isPresetLowTextureMode", "setPresetLowTextureMode",
                R.string.fastflag_low_texture_title, R.string.fastflag_low_texture_desc);
        addToggle(context, vm, content, "isPresetAndroidMeshCache", "setPresetAndroidMeshCache",
                R.string.fastflag_android_mesh_cache_title, R.string.fastflag_android_mesh_cache_desc);
        addToggle(context, vm, content, "isPresetMeshPreloading", "setPresetMeshPreloading",
                R.string.fastflag_mesh_preloading_title, R.string.fastflag_mesh_preloading_desc);
        addToggle(context, vm, content, "isPresetOptimizeParts", "setPresetOptimizeParts",
                R.string.fastflag_optimize_parts_title, R.string.fastflag_optimize_parts_desc);

        CustomUIComponents.addSection(context, content, getString(R.string.fastflag_section_visuals));
        addToggle(context, vm, content, "isPresetDisableShadows", "setPresetDisableShadows",
                R.string.fastflag_disable_shadows_title, R.string.fastflag_disable_shadows_desc);
        addToggle(context, vm, content, "isPresetDisablePostFx", "setPresetDisablePostFx",
                R.string.fastflag_disable_postfx_title, R.string.fastflag_disable_postfx_desc);
        addToggle(context, vm, content, "isPresetDisableGrass", "setPresetDisableGrass",
                R.string.fastflag_disable_grass_title, R.string.fastflag_disable_grass_desc);
        addToggle(context, vm, content, "isPresetGraySky", "setPresetGraySky",
                R.string.fastflag_gray_sky_title, R.string.fastflag_gray_sky_desc);
        addToggle(context, vm, content, "isPresetDisplayFps", "setPresetDisplayFps",
                R.string.fastflag_display_fps_title, R.string.fastflag_display_fps_desc);

        CustomUIComponents.addSection(context, content, getString(R.string.fastflag_section_interface));
        addToggle(context, vm, content, "isPresetDisableGuiBlur", "setPresetDisableGuiBlur",
                R.string.fastflag_disable_gui_blur_title, R.string.fastflag_disable_gui_blur_desc);
        addToggle(context, vm, content, "isPresetDisableDpiScale", "setPresetDisableDpiScale",
                R.string.fastflag_disable_dpi_scale_title, R.string.fastflag_disable_dpi_scale_desc);
        addToggle(context, vm, content, "isPresetUnlimitedZoom", "setPresetUnlimitedZoom",
                R.string.fastflag_unlimited_zoom_title, R.string.fastflag_unlimited_zoom_desc);

        CustomUIComponents.addInfo(context, content, getString(R.string.fastflag_allowlist_note));
    }

    private void addToggle(Context context, Class<LocalPreferencesViewModel> vm, LinearLayout content,
                           String getter, String setter, int titleRes, int descRes) {
        CustomUIComponents.addToggle(context, content, getString(titleRes), getString(descRes),
                pair(vm, getter, setter, boolean.class));
    }
}
