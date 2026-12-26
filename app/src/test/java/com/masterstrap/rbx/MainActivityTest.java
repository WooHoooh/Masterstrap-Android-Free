package com.masterstrap.rbx;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/** Robolectric smoke tests for the home screen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MainActivityTest {

    @Before
    public void setUp() {
        NativeAbi.setTestOverride(true);
        FlagStore.get().clear();
    }

    @After
    public void tearDown() {
        NativeAbi.setTestOverride(null);
    }

    @Test
    public void homeScreenBuildsAndShowsLiveStatus() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNotNull(activity.findViewById(R.id.button_launch_roblox));
        assertNotNull(activity.findViewById(R.id.button_configure));
        assertNotNull(activity.findViewById(R.id.button_resolution));
        assertNotNull(activity.findViewById(R.id.button_games));
        assertNotNull(activity.findViewById(R.id.button_project));

        TextView summary = activity.findViewById(R.id.textview_resolution_summary);
        assertTrue(summary.getText().toString().contains("dpi"));
        assertTrue(summary.getText().toString().contains("×"));

        TextView status = activity.findViewById(R.id.textview_backend_status);
        assertTrue(status.getText().toString().contains("Backend:"));

        TextView version = activity.findViewById(R.id.textview_version);
        assertTrue(version.getText().toString().contains("Active flags:"));
        assertTrue(version.getText().toString().contains("ABI:"));
    }

    @Test
    public void homeButtonsOpenSettingsPages() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        activity.findViewById(R.id.button_resolution).performClick();
        Intent intent = Shadows.shadowOf(activity).getNextStartedActivity();
        assertNotNull(intent);
        assertEquals(SettingsActivity.class.getName(), intent.getComponent().getClassName());
        assertEquals("resolution", intent.getStringExtra(SettingsActivity.EXTRA_PAGE));

        activity.findViewById(R.id.button_configure).performClick();
        Intent configure = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals("fastflag", configure.getStringExtra(SettingsActivity.EXTRA_PAGE));

        activity.findViewById(R.id.button_games).performClick();
        Intent games = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals("games", games.getStringExtra(SettingsActivity.EXTRA_PAGE));
    }

    @Test
    public void unsupportedAbiShowsBlockingDialog() {
        NativeAbi.setTestOverride(false);
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNull(activity.findViewById(R.id.button_launch_roblox));
        Dialog dialog = ShadowDialog.getLatestDialog();
        assertNotNull(dialog);
        assertTrue(dialog instanceof AlertDialog);
        assertTrue(dialog.isShowing());
        ((AlertDialog) dialog).getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertTrue(activity.isFinishing());
    }

    @Test
    public void launchButtonWithoutRobloxShowsDialog() throws Exception {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        View launch = activity.findViewById(R.id.button_launch_roblox);
        launch.performClick();
        // LaunchController.prepare runs on a background executor; wait for the main-thread dialog.
        long deadline = System.currentTimeMillis() + 5000;
        Dialog dialog = null;
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
            dialog = ShadowDialog.getLatestDialog();
            if (dialog != null && dialog.isShowing()) {
                break;
            }
            Thread.sleep(25);
        }
        assertNotNull("Expected a dialog because Roblox is not installed in the test", dialog);
    }
}
