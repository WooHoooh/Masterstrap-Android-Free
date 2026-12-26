package com.masterstrap.rbx;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.masterstrap.rbx.UI.ViewModels.Settings.AppearanceViewModel;
import com.masterstrap.rbx.UI.ViewModels.Settings.BehaviourViewModel;
import com.masterstrap.rbx.UI.ViewModels.Settings.LocalPreferencesViewModel;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;
import java.util.Map;

/** Robolectric tests for flag storage, import/export, backups and presets. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FlagStoreAndPresetsTest {

    private Context context;
    private FlagStore store;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        FlagStore.resetForTests();
        store = FlagStore.init(context);
        store.clear();
    }

    @Test
    public void putPersistsAcrossStoreReload() {
        store.put("DFIntTaskSchedulerTargetFps", 60);
        store.put("FFlagDebugSkyGray", "True");
        assertEquals(2, store.size());
        assertTrue(store.contains("FFlagDebugSkyGray"));

        FlagStore.resetForTests();
        FlagStore reloaded = FlagStore.init(context);
        assertEquals(2, reloaded.size());
        assertEquals("True", String.valueOf(reloaded.get("FFlagDebugSkyGray")));

        assertTrue(reloaded.remove("DFIntTaskSchedulerTargetFps"));
        assertFalse(reloaded.contains("DFIntTaskSchedulerTargetFps"));
    }

    @Test
    public void rejectsInvalidKeys() {
        try {
            store.put("bad key", 1);
            fail("Invalid key must be rejected");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }

    @Test
    public void importHandlesNewAndConflictingFlags() {
        store.put("DFIntTaskSchedulerTargetFps", 60);
        FlagStore.ImportResult result = store.parseImport(
                "{\"DFIntTaskSchedulerTargetFps\":120,\"FFlagDebugSkyGray\":true,"
                        + "\"bad-key\":1}");
        assertEquals(2, result.incoming.size());
        assertEquals(1, result.conflicts.size());
        assertEquals("True", result.incoming.get("FFlagDebugSkyGray"));
        assertEquals(1, result.skipped);

        int[] keep = store.applyImport(result, false);
        assertEquals(1, keep[0]);
        assertEquals(0, keep[1]);
        assertEquals(60, ((Number) store.get("DFIntTaskSchedulerTargetFps")).intValue());
        assertEquals("True", String.valueOf(store.get("FFlagDebugSkyGray")));

        // Both flags now exist, so replacing conflicts updates both.
        int[] replace = store.applyImport(result, true);
        assertEquals(0, replace[0]);
        assertEquals(2, replace[1]);
        assertEquals(120, ((Number) store.get("DFIntTaskSchedulerTargetFps")).intValue());
    }

    @Test
    public void invalidImportThrows() {
        try {
            store.parseImport("{oops");
            fail("Invalid JSON must throw");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }

    @Test
    public void backupsSaveLoadAndDelete() {
        store.put("FFlagDebugSkyGray", "True");
        String name = store.saveBackup("my backup/1");
        assertEquals("my_backup_1", name);

        store.clear();
        store.put("FFlagDebugDisplayFPS", "True");
        assertFalse(store.contains("FFlagDebugSkyGray"));

        List<FlagStore.Backup> backups = store.listBackups();
        assertEquals(1, backups.size());
        assertEquals("my_backup_1", backups.get(0).name);

        assertTrue(store.loadBackup("my_backup_1"));
        assertTrue(store.contains("FFlagDebugSkyGray"));
        assertFalse(store.contains("FFlagDebugDisplayFPS"));

        assertTrue(store.deleteBackup("my_backup_1"));
        assertTrue(store.listBackups().isEmpty());
    }

    @Test
    public void jsonExportRoundTrips() {
        store.put("DFIntDebugDynamicRenderKiloPixels", 922);
        store.put("FFlagDebugSkyGray", "True");
        String json = store.toJson();
        Map<String, Object> snapshot = store.snapshot();
        FlagStore.resetForTests();
        FlagStore fresh = FlagStore.init(context);
        fresh.clear();
        FlagStore.ImportResult result = fresh.parseImport(json);
        assertEquals(2, result.incoming.size());
        int[] counts = fresh.applyImport(result, true);
        assertEquals(2, counts[0]);
        assertEquals(snapshot.keySet(), fresh.snapshot().keySet());
    }

    @Test
    public void fastFlagViewModelWritesRealFlags() {
        LocalPreferencesViewModel vm = new LocalPreferencesViewModel();
        App.getMasterstrapSettings().setUseFastFlags(true);

        vm.setPresetFpsBoost(true);
        assertTrue(vm.isPresetFpsBoost());
        assertTrue(store.contains(FlagPresets.DRS_AUTO));
        assertEquals(60, ((Number) store.get(FlagPresets.TARGET_FPS)).intValue());
        vm.setPresetFpsBoost(false);
        assertFalse(vm.isPresetFpsBoost());
        assertFalse(store.contains(FlagPresets.DRS_AUTO));
        assertFalse(store.contains(FlagPresets.TARGET_FPS));

        vm.setPresetMsaaQuality("2x");
        assertEquals("2x", vm.getPresetMsaaQuality());
        assertEquals(2, ((Number) store.get(FlagPresets.MSAA)).intValue());
        vm.setPresetMsaaQuality("Automatic");
        assertEquals("Automatic", vm.getPresetMsaaQuality());
        assertFalse(store.contains(FlagPresets.MSAA));

        vm.setPresetTextureQuality("Low");
        assertEquals("Low", vm.getPresetTextureQuality());
        assertEquals(1, ((Number) store.get(FlagPresets.TEX_LEVEL)).intValue());
        assertEquals("True", String.valueOf(store.get(FlagPresets.TEX_ON)));

        vm.setPresetDynamicResolution("720p");
        assertEquals("720p", vm.getPresetDynamicResolution());
        assertEquals(922, ((Number) store.get(FlagPresets.DYN_RES)).intValue());
        vm.setPresetDynamicResolution("Automatic");
        assertEquals("Automatic", vm.getPresetDynamicResolution());
        assertFalse(store.contains(FlagPresets.DYN_RES));

        vm.setPresetRenderingMode("OpenGL");
        assertEquals("OpenGL", vm.getPresetRenderingMode());
        assertEquals("True", String.valueOf(store.get(FlagPresets.OPENGL)));

        vm.setPresetDisableShadows(true);
        assertTrue(vm.isPresetDisableShadows());
        assertTrue(store.contains(FlagPresets.PAUSE_VOXELIZER));
        vm.setPresetDisableShadows(false);
        assertFalse(store.contains(FlagPresets.PAUSE_VOXELIZER));
    }

    @Test
    public void gamePresetsApplyAndClear() {
        assertTrue(GamePresets.games().length >= 2);
        GamePresets.Game allGame = GamePresets.games()[0];
        assertFalse(GamePresets.isActive(store, allGame));
        GamePresets.apply(store, allGame);
        assertTrue(GamePresets.isActive(store, allGame));
        assertTrue(store.contains(FlagPresets.TARGET_FPS));
        GamePresets.clear(store, allGame);
        assertFalse(GamePresets.isActive(store, allGame));
        assertFalse(store.contains(FlagPresets.TARGET_FPS));

        GamePresets.Game rivals = GamePresets.games()[1];
        GamePresets.apply(store, rivals);
        assertTrue(GamePresets.isActive(store, rivals));
        assertEquals(12, ((Number) store.get(FlagPresets.SKIP_MIPS)).intValue());
        assertEquals(1, ((Number) store.get(FlagPresets.FRM)).intValue());
        assertEquals(0, ((Number) store.get(FlagPresets.GUI_BLUR)).intValue());
    }

    @Test
    public void behaviourViewModelManagesFramerateFlags() {
        BehaviourViewModel vm = new BehaviourViewModel();
        vm.set_preferred_roblox_app("VNG");
        assertEquals("VNG", vm.get_preferred_roblox_app());
        assertEquals("com.roblox.client.vnggames",
                com.masterstrap.rbx.Enums.RobloxAppType.fromStored(vm.get_preferred_roblox_app()).getPackageName());
        vm.set_preferred_roblox_app("nonsense");
        assertEquals("GLOBAL", vm.get_preferred_roblox_app());

        vm.set_framerate_limit("144");
        assertEquals(144, ((Number) store.get(FlagPresets.TARGET_FPS)).intValue());
        assertEquals("False", String.valueOf(store.get(FlagPresets.ANDROID_VSYNC)));
        assertFalse(store.contains(FlagPresets.LIMIT_240));

        vm.set_framerate_limit("60");
        assertEquals(60, ((Number) store.get(FlagPresets.TARGET_FPS)).intValue());
        assertFalse(store.contains(FlagPresets.ANDROID_VSYNC));
        assertFalse(store.contains(FlagPresets.LIMIT_240));

        vm.set_framerate_limit("0");
        assertFalse(store.contains(FlagPresets.TARGET_FPS));
        assertEquals("False", String.valueOf(store.get(FlagPresets.ANDROID_VSYNC)));
        assertEquals("False", String.valueOf(store.get(FlagPresets.LIMIT_240)));

        vm.set_framerate_limit("");
        assertFalse(store.contains(FlagPresets.ANDROID_VSYNC));
        assertFalse(store.contains(FlagPresets.LIMIT_240));
    }

    @Test
    public void appearanceAndThemeSettingsPersist() {
        AppearanceViewModel vm = new AppearanceViewModel();
        vm.set_app_theme("light");
        assertEquals("light", vm.get_app_theme());
        assertFalse(App.isDarkTheme());
        vm.set_app_theme("dark");
        assertEquals("dark", vm.get_app_theme());
        assertTrue(App.isDarkTheme());

        vm.set_force_portrait(true);
        assertTrue(vm.is_force_portrait());
        assertTrue(App.getMasterstrapSettings().isForcePotraitMode());
        vm.set_force_portrait(false);
        assertFalse(App.getMasterstrapSettings().isForcePotraitMode());
    }

    @Test
    public void customResolutionSettingsPersist() {
        MasterstrapSettings settings = App.getMasterstrapSettings();
        settings.setCustomResolution(720, 1600);
        assertEquals(720, settings.getCustomWidth());
        assertEquals(1600, settings.getCustomHeight());
        settings.setActiveCustomResolution("720x1600");
        settings.setBaselineOverride("");
        assertEquals("720x1600", settings.getActiveCustomResolution());
        assertEquals("", settings.getBaselineOverride());
        settings.setPreferredDisplayModeId(3);
        assertEquals(3, settings.getPreferredDisplayModeId());
        settings.setPreferredDisplayModeId(-5);
        assertEquals(0, settings.getPreferredDisplayModeId());

        assertNotNull(context.getString(R.string.resolution_confirm_message, "720 × 1600", 10));
    }
}
