package com.masterstrap.rbx;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Real Roblox FastFlag mappings used by the presets.
 *
 * <p>Values follow the upstream Masterstrap Android README (FPS Boost preset, DRS flags, MSAA,
 * FRM quality) and the flag names used by public Roblox Android FFlag managers. Boolean flags
 * are stored as "True"/"False" strings, which is the format the upstream documentation uses.</p>
 */
public final class FlagPresets {

    public static final String T = "True";
    public static final String F = "False";

    // Graphics quality
    public static final String MSAA = "FIntDebugForceMSAASamples";
    public static final String FRM = "DFIntDebugFRMQualityLevelOverride";
    public static final String OPENGL = "FFlagDebugGraphicsPreferOpenGL";
    public static final String DYN_RES = "DFIntDebugDynamicRenderKiloPixels";
    public static final String TEX_ON = "DFFlagTextureQualityOverrideEnabled";
    public static final String TEX_LEVEL = "DFIntTextureQualityOverride";

    // Android platform / pipeline
    public static final String ANDROID_GL_VIEW = "FFlagAndroidGLView";
    public static final String ANDROID_VSYNC = "FFlagEnableAndroidVsync";
    public static final String ANDROID_POWER = "FFlagEnableAndroidPowerManager";
    public static final String LIMIT_240 = "FFlagTaskSchedulerLimitTargetFpsTo2402";
    public static final String TARGET_FPS = "DFIntTaskSchedulerTargetFps";

    // Dynamic resolution scaling
    public static final String DRS_AUTO = "FFlagAutomaticDRS";
    public static final String DRS_BASIC = "FFlagDRSBasicManagement";
    public static final String DRS_LOW_DPI = "FFlagAutomaticDRSEnableLowDPI";
    public static final String DRS_PERCENT = "FIntAutomaticDRSHundredthPercent";
    public static final String DRS_THRESHOLD = "FIntAutomaticDRSQLThreshold";

    // Rendering / effects
    public static final String SHADOW_BIAS = "FIntRenderShadowmapBias";
    public static final String SHADOW_HUGE = "FIntRenderShadowHugeRadius";
    public static final String PAUSE_VOXELIZER = "DFFlagDebugPauseVoxelizer";
    public static final String POSTFX_PIXELS = "DFIntRenderPostFxBasePixelCount";
    public static final String BLOOM_CUTOFF = "FFlagBloomFrmCutoff";
    public static final String GRASS_MAX = "FIntFRMMaxGrassDistance";
    public static final String GRASS_MIN = "FIntFRMMinGrassDistance";
    public static final String SKY_GRAY = "FFlagDebugSkyGray";
    public static final String SHOW_FPS = "FFlagDebugDisplayFPS";
    public static final String GUI_BLUR = "FIntRobloxGuiBlurIntensity";
    public static final String DPI_SCALE = "DFFlagDisableDPIScale";
    public static final String MAX_ZOOM = "FIntCameraMaxZoomDistance";

    // Geometry / textures
    public static final String LOD_12 = "DFIntCSGLevelOfDetailSwitchingDistanceL12";
    public static final String LOD_23 = "DFIntCSGLevelOfDetailSwitchingDistanceL23";
    public static final String LOD_34 = "DFIntCSGLevelOfDetailSwitchingDistanceL34";
    public static final String SKIP_MIPS = "DFIntDebugTextureManagerSkipMips";
    public static final String MIN_MIP_RES = "DFIntDebugLimitMinTextureResolutionWhenSkipMips";
    public static final String MESH_CACHE = "FFlagAdaptiveMeshCacheSizeForAndroid";
    public static final String MESH_CACHE_UNIFIED = "FFlagUnifiedMeshCacheSizeComputation";
    public static final String MESH_CACHE_MB = "FIntDefaultMeshCacheSizeMB";
    public static final String MESH_PRELOAD = "DFFlagEnableMeshPreloading2";
    public static final String OPTIMIZE_PARTS = "DFFlagOptimizePartsInPart";
    public static final String ANIM_LOD = "FFlagAnimationLodBoneEnabled";
    public static final String ANIM_THREADS = "FIntAnimationParallelThreadMax";
    public static final String HUMANOID_THREADS = "FIntHumanoidParallelThreadMax";
    public static final String LIMIT_60HZ = "FFlagAuroraLimit60HzRenderSim";
    public static final String BATCH_NET_ON = "FFlagBatchNetAssetJoinBlobEnable";
    public static final String BATCH_NET = "FFlagBatchNetAssetJoinBlob";

    // Option tables ---------------------------------------------------------

    public static final String[] MSAA_TAGS = {"Automatic", "Off / 1x", "2x", "4x", "8x"};
    public static final String[] MSAA_VALUES = {null, "1", "2", "4", "8"};

    public static final String[] FRM_TAGS = {"Automatic", "Level 1 (lowest)", "Level 10 (balanced)", "Level 21 (highest)"};
    public static final String[] FRM_VALUES = {null, "1", "10", "21"};

    public static final String[] RENDER_TAGS = {"Automatic", "OpenGL"};
    public static final String[] RENDER_VALUES = {null, "True"};

    public static final String[] DYN_TAGS = {"Automatic", "144p", "240p", "360p", "480p", "720p", "1080p"};
    public static final String[] DYN_VALUES = {null, "30", "77", "230", "410", "922", "2074"};

    public static final String[] TEX_TAGS = {"Automatic", "Low", "Medium", "High"};
    public static final String[] TEX_VALUES = {null, "1", "2", "3"};

    private FlagPresets() {
    }

    // Preset flag sets -----------------------------------------------------

    /** Upstream README "FPS Boost Preset" for low-end Android devices. */
    public static LinkedHashMap<String, Object> fpsBoost() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(DRS_AUTO, T);
        m.put(DRS_BASIC, T);
        m.put(DRS_LOW_DPI, T);
        m.put(DRS_PERCENT, 75);
        m.put(DRS_THRESHOLD, 5);
        m.put(FRM, 1);
        m.put(MSAA, 1);
        m.put(GUI_BLUR, 0);
        m.put(POSTFX_PIXELS, 0);
        m.put(SHADOW_BIAS, -1);
        m.put(GRASS_MAX, 0);
        m.put(GRASS_MIN, 0);
        m.put(MESH_CACHE, T);
        m.put(MESH_CACHE_UNIFIED, T);
        m.put(MESH_CACHE_MB, 256);
        m.put(ANIM_LOD, T);
        m.put(ANIM_THREADS, 2);
        m.put(HUMANOID_THREADS, 2);
        m.put(LIMIT_60HZ, T);
        m.put(ANDROID_GL_VIEW, T);
        m.put(ANDROID_VSYNC, T);
        m.put(ANDROID_POWER, T);
        m.put(BATCH_NET_ON, T);
        m.put(BATCH_NET, T);
        m.put(BLOOM_CUTOFF, T);
        m.put(OPTIMIZE_PARTS, T);
        m.put(TARGET_FPS, 60);
        return m;
    }

    public static LinkedHashMap<String, Object> lowPoly() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(LOD_12, 0);
        m.put(LOD_23, 0);
        m.put(LOD_34, 0);
        return m;
    }

    public static LinkedHashMap<String, Object> lowTexture() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(SKIP_MIPS, 8);
        m.put(MIN_MIP_RES, 128);
        return m;
    }

    public static LinkedHashMap<String, Object> androidMeshCache() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(MESH_CACHE, T);
        m.put(MESH_CACHE_UNIFIED, T);
        m.put(MESH_CACHE_MB, 256);
        return m;
    }

    public static LinkedHashMap<String, Object> meshPreloading() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(MESH_PRELOAD, T);
        return m;
    }

    public static LinkedHashMap<String, Object> optimizeParts() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(OPTIMIZE_PARTS, T);
        return m;
    }

    public static LinkedHashMap<String, Object> disableShadows() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(SHADOW_BIAS, -1);
        m.put(SHADOW_HUGE, 0);
        m.put(PAUSE_VOXELIZER, T);
        return m;
    }

    public static LinkedHashMap<String, Object> disablePostFx() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(POSTFX_PIXELS, 0);
        m.put(BLOOM_CUTOFF, T);
        return m;
    }

    public static LinkedHashMap<String, Object> disableGrass() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(GRASS_MAX, 0);
        m.put(GRASS_MIN, 0);
        return m;
    }

    public static LinkedHashMap<String, Object> graySky() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(SKY_GRAY, T);
        return m;
    }

    public static LinkedHashMap<String, Object> displayFps() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(SHOW_FPS, T);
        return m;
    }

    public static LinkedHashMap<String, Object> disableGuiBlur() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(GUI_BLUR, 0);
        return m;
    }

    public static LinkedHashMap<String, Object> disableDpiScale() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(DPI_SCALE, T);
        return m;
    }

    public static LinkedHashMap<String, Object> unlimitedZoom() {
        LinkedHashMap<String, Object> m = new LinkedHashMap<>();
        m.put(MAX_ZOOM, 2147483647L);
        return m;
    }

    // Helpers --------------------------------------------------------------

    public static boolean matchesAll(FlagStore store, Map<String, Object> expected) {
        for (Map.Entry<String, Object> e : expected.entrySet()) {
            Object actual = store.get(e.getKey());
            if (actual == null || !FlagJson.valuesEqual(actual, e.getValue())) {
                return false;
            }
        }
        return true;
    }

    public static void apply(FlagStore store, Map<String, Object> values) {
        store.putAll(values);
    }

    public static void clear(FlagStore store, Map<String, Object> values) {
        store.removeAll(values.keySet());
    }

    /** Returns the matching tag for the current flag value, or the first tag (Automatic). */
    public static String matchTag(FlagStore store, String key, String[] tags, String[] values) {
        Object actual = store.get(key);
        if (actual == null) {
            return tags[0];
        }
        for (int i = 1; i < tags.length; i++) {
            if (values[i] != null && FlagJson.valuesEqual(actual, values[i])) {
                return tags[i];
            }
        }
        return tags[0];
    }

    /** Applies a tag from a tag/value table. Automatic (index 0) removes the flag. */
    public static void applyTag(FlagStore store, String key, String[] tags, String[] values, String tag) {
        for (int i = 0; i < tags.length; i++) {
            if (tags[i].equals(tag)) {
                if (values[i] == null) {
                    store.remove(key);
                } else {
                    Object parsed = FlagJson.normalizeImported(FlagJson.parseValue(values[i]));
                    store.put(key, parsed);
                }
                return;
            }
        }
        store.remove(key);
    }

    public static void applyTextureQuality(FlagStore store, String tag) {
        if ("Low".equals(tag)) {
            store.put(TEX_ON, T);
            store.put(TEX_LEVEL, 1);
        } else if ("Medium".equals(tag)) {
            store.put(TEX_ON, T);
            store.put(TEX_LEVEL, 2);
        } else if ("High".equals(tag)) {
            store.put(TEX_ON, T);
            store.put(TEX_LEVEL, 3);
        } else {
            store.remove(TEX_ON);
            store.remove(TEX_LEVEL);
        }
    }

    public static String matchTextureQuality(FlagStore store) {
        Object level = store.get(TEX_LEVEL);
        Object enabled = store.get(TEX_ON);
        if (level == null || enabled == null || !FlagJson.valuesEqual(enabled, T)) {
            return "Automatic";
        }
        if (FlagJson.valuesEqual(level, 1)) {
            return "Low";
        }
        if (FlagJson.valuesEqual(level, 2)) {
            return "Medium";
        }
        if (FlagJson.valuesEqual(level, 3)) {
            return "High";
        }
        return "Automatic";
    }

    /**
     * Applies the framerate limit into the active flags.
     * Empty input removes managed flags, 0 uncaps, any positive number sets the target.
     */
    public static void applyFramerateLimit(FlagStore store, String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            store.remove(TARGET_FPS);
            store.remove(ANDROID_VSYNC);
            store.remove(LIMIT_240);
            return;
        }
        int fps;
        try {
            fps = Integer.parseInt(text);
        } catch (NumberFormatException error) {
            store.remove(TARGET_FPS);
            return;
        }
        if (fps <= 0) {
            store.remove(TARGET_FPS);
            store.put(ANDROID_VSYNC, F);
            store.put(LIMIT_240, F);
            return;
        }
        store.put(TARGET_FPS, fps);
        if (fps > 60) {
            store.put(ANDROID_VSYNC, F);
        } else {
            store.remove(ANDROID_VSYNC);
        }
        if (fps > 240) {
            store.put(LIMIT_240, F);
        } else {
            store.remove(LIMIT_240);
        }
    }
}
