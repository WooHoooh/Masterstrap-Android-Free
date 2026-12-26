package com.masterstrap.rbx.UI.ViewModels.Settings;

import com.masterstrap.rbx.App;
import com.masterstrap.rbx.FlagPresets;
import com.masterstrap.rbx.FlagStore;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Backing methods for the FastFlag settings page. Every getter derives its state from the
 * real active flag set, and every setter writes real flags, so the UI never shows a fake state.
 */
public class LocalPreferencesViewModel {

    public LocalPreferencesViewModel() {
    }

    private static FlagStore store() {
        return FlagStore.get();
    }

    private static boolean all(Map<String, Object> flags) {
        return FlagPresets.matchesAll(store(), flags);
    }

    private static void setAll(Map<String, Object> flags, boolean enabled) {
        if (enabled) {
            FlagPresets.apply(store(), flags);
        } else {
            FlagPresets.clear(store(), flags);
        }
    }

    // ---- Master switch ----

    public boolean isUseFastFlags() {
        return App.getMasterstrapSettings().isUseFastFlags();
    }

    public void setUseFastFlags(boolean value) {
        App.getMasterstrapSettings().setUseFastFlags(value);
    }

    // ---- Toggles ----

    public boolean isPresetFpsBoost() {
        return all(FlagPresets.fpsBoost());
    }

    public void setPresetFpsBoost(boolean value) {
        setAll(FlagPresets.fpsBoost(), value);
    }

    public boolean isPresetLowPolyMeshes() {
        return all(FlagPresets.lowPoly());
    }

    public void setPresetLowPolyMeshes(boolean value) {
        setAll(FlagPresets.lowPoly(), value);
    }

    public boolean isPresetLowTextureMode() {
        return all(FlagPresets.lowTexture());
    }

    public void setPresetLowTextureMode(boolean value) {
        setAll(FlagPresets.lowTexture(), value);
    }

    public boolean isPresetAndroidMeshCache() {
        return all(FlagPresets.androidMeshCache());
    }

    public void setPresetAndroidMeshCache(boolean value) {
        setAll(FlagPresets.androidMeshCache(), value);
    }

    public boolean isPresetMeshPreloading() {
        return all(FlagPresets.meshPreloading());
    }

    public void setPresetMeshPreloading(boolean value) {
        setAll(FlagPresets.meshPreloading(), value);
    }

    public boolean isPresetOptimizeParts() {
        return all(FlagPresets.optimizeParts());
    }

    public void setPresetOptimizeParts(boolean value) {
        setAll(FlagPresets.optimizeParts(), value);
    }

    public boolean isPresetDisableShadows() {
        return all(FlagPresets.disableShadows());
    }

    public void setPresetDisableShadows(boolean value) {
        setAll(FlagPresets.disableShadows(), value);
    }

    public boolean isPresetDisablePostFx() {
        return all(FlagPresets.disablePostFx());
    }

    public void setPresetDisablePostFx(boolean value) {
        setAll(FlagPresets.disablePostFx(), value);
    }

    public boolean isPresetDisableGrass() {
        return all(FlagPresets.disableGrass());
    }

    public void setPresetDisableGrass(boolean value) {
        setAll(FlagPresets.disableGrass(), value);
    }

    public boolean isPresetGraySky() {
        return all(FlagPresets.graySky());
    }

    public void setPresetGraySky(boolean value) {
        setAll(FlagPresets.graySky(), value);
    }

    public boolean isPresetDisplayFps() {
        return all(FlagPresets.displayFps());
    }

    public void setPresetDisplayFps(boolean value) {
        setAll(FlagPresets.displayFps(), value);
    }

    public boolean isPresetDisableGuiBlur() {
        return all(FlagPresets.disableGuiBlur());
    }

    public void setPresetDisableGuiBlur(boolean value) {
        setAll(FlagPresets.disableGuiBlur(), value);
    }

    public boolean isPresetDisableDpiScale() {
        return all(FlagPresets.disableDpiScale());
    }

    public void setPresetDisableDpiScale(boolean value) {
        setAll(FlagPresets.disableDpiScale(), value);
    }

    public boolean isPresetUnlimitedZoom() {
        return all(FlagPresets.unlimitedZoom());
    }

    public void setPresetUnlimitedZoom(boolean value) {
        setAll(FlagPresets.unlimitedZoom(), value);
    }

    // ---- Dropdowns ----

    public String getPresetMsaaQuality() {
        return FlagPresets.matchTag(store(), FlagPresets.MSAA, FlagPresets.MSAA_TAGS, FlagPresets.MSAA_VALUES);
    }

    public void setPresetMsaaQuality(String value) {
        FlagPresets.applyTag(store(), FlagPresets.MSAA, FlagPresets.MSAA_TAGS, FlagPresets.MSAA_VALUES, value);
    }

    public String getPresetFrmQuality() {
        return FlagPresets.matchTag(store(), FlagPresets.FRM, FlagPresets.FRM_TAGS, FlagPresets.FRM_VALUES);
    }

    public void setPresetFrmQuality(String value) {
        FlagPresets.applyTag(store(), FlagPresets.FRM, FlagPresets.FRM_TAGS, FlagPresets.FRM_VALUES, value);
    }

    public String getPresetRenderingMode() {
        return FlagPresets.matchTag(store(), FlagPresets.OPENGL, FlagPresets.RENDER_TAGS, FlagPresets.RENDER_VALUES);
    }

    public void setPresetRenderingMode(String value) {
        FlagPresets.applyTag(store(), FlagPresets.OPENGL, FlagPresets.RENDER_TAGS, FlagPresets.RENDER_VALUES, value);
    }

    public String getPresetDynamicResolution() {
        return FlagPresets.matchTag(store(), FlagPresets.DYN_RES, FlagPresets.DYN_TAGS, FlagPresets.DYN_VALUES);
    }

    public void setPresetDynamicResolution(String value) {
        FlagPresets.applyTag(store(), FlagPresets.DYN_RES, FlagPresets.DYN_TAGS, FlagPresets.DYN_VALUES, value);
    }

    public String getPresetTextureQuality() {
        return FlagPresets.matchTextureQuality(store());
    }

    public void setPresetTextureQuality(String value) {
        FlagPresets.applyTextureQuality(store(), value);
    }
}
