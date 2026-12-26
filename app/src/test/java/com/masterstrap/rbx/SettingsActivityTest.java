package com.masterstrap.rbx;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.test.core.app.ApplicationProvider;

import com.masterstrap.rbx.UI.Elements.Settings.Pages.AboutFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.AppearanceFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.BehaviourFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.FastFlagFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.FastFlagsEditorFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.GamesFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.ResolutionFragment;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Robolectric tests that navigate every settings page and use the editor search. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SettingsActivityTest {

    @Before
    public void setUp() {
        NativeAbi.setTestOverride(true);
        FlagStore.get().clear();
    }

    @After
    public void tearDown() {
        NativeAbi.setTestOverride(null);
    }

    private SettingsActivity launch(String page) {
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, SettingsActivity.class);
        if (page != null) {
            intent.putExtra(SettingsActivity.EXTRA_PAGE, page);
        }
        SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class, intent).setup().get();
        activity.getSupportFragmentManager().executePendingTransactions();
        return activity;
    }

    private Fragment currentFragment(SettingsActivity activity) {
        activity.getSupportFragmentManager().executePendingTransactions();
        return activity.getSupportFragmentManager().findFragmentById(R.id.page_container);
    }

    @Test
    public void resolutionPageOpensFromIntent() {
        SettingsActivity activity = launch("resolution");
        assertTrue(currentFragment(activity) instanceof ResolutionFragment);
        assertEquals("resolution", activity.getCurrentPage());

        TextView info = activity.findViewById(R.id.textview_display_info);
        assertNotNull(info);
        assertTrue(info.getText().toString().contains("Physical mode:"));
        assertTrue(info.getText().toString().contains("Android window resolution:"));
        assertTrue(info.getText().toString().contains("ABI:"));

        TextView privilege = activity.findViewById(R.id.textview_privilege_status);
        assertTrue(privilege.getText().toString().contains("Privileged backend"));
    }

    @Test
    public void everySettingsPageBuildsWithoutCrashing() {
        SettingsActivity activity = launch(null);
        assertTrue(currentFragment(activity) instanceof FastFlagFragment);

        activity.movePage("editor");
        assertTrue(currentFragment(activity) instanceof FastFlagsEditorFragment);
        activity.movePage("games");
        assertTrue(currentFragment(activity) instanceof GamesFragment);
        activity.movePage("fastflag");
        assertTrue(currentFragment(activity) instanceof FastFlagFragment);
        activity.movePage("launcher");
        assertTrue(currentFragment(activity) instanceof BehaviourFragment);
        activity.movePage("appearance");
        assertTrue(currentFragment(activity) instanceof AppearanceFragment);
        activity.movePage("about");
        assertTrue(currentFragment(activity) instanceof AboutFragment);
        activity.movePage("resolution");
        assertTrue(currentFragment(activity) instanceof ResolutionFragment);
    }

    @Test
    public void backFromEditorReturnsToFastFlagPage() {
        SettingsActivity activity = launch("fastflag");
        activity.movePage("editor");
        assertTrue(currentFragment(activity) instanceof FastFlagsEditorFragment);
        activity.getOnBackPressedDispatcher().onBackPressed();
        assertTrue(currentFragment(activity) instanceof FastFlagFragment);
        assertEquals("fastflag", activity.getCurrentPage());

        activity.getOnBackPressedDispatcher().onBackPressed();
        assertTrue(activity.isFinishing());
    }

    @Test
    public void editorListsSearchesAndDeletesFlags() {
        SettingsActivity activity = launch("fastflag");
        activity.movePage("editor");
        Fragment fragment = currentFragment(activity);
        assertTrue(fragment instanceof FastFlagsEditorFragment);
        assertNotNull(fragment.getView());

        FlagStore store = FlagStore.get();
        store.put("DFIntTaskSchedulerTargetFps", 60);
        store.put("FFlagDebugSkyGray", "True");

        EditText search = fragment.getView().findViewById(R.id.edittext_search);
        ListView list = fragment.getView().findViewById(R.id.listview_flag);
        TextView count = fragment.getView().findViewById(R.id.textview_count);

        search.setText("Task");
        assertEquals(1, list.getAdapter().getCount());
        assertEquals("1 flags", count.getText().toString());

        search.setText("flagdebug");
        assertEquals(1, list.getAdapter().getCount());

        search.setText("zzz-no-match");
        assertEquals(0, list.getAdapter().getCount());
        assertEquals("0 flags", count.getText().toString());

        search.setText("");
        assertEquals(2, list.getAdapter().getCount());

        store.remove("FFlagDebugSkyGray");
        search.setText("Sky");
        assertEquals(0, list.getAdapter().getCount());
    }

    @Test
    public void gamePresetCardsApplyFlags() {
        SettingsActivity activity = launch("games");
        Fragment fragment = currentFragment(activity);
        assertTrue(fragment instanceof GamesFragment);
        ViewGroupRoot root = new ViewGroupRoot(fragment.getView());
        assertTrue(root.containsText("All Game"));
        assertTrue(root.containsText("Rivals"));

        // The first card's action button is the first clickable chip after the two game cards.
        TextView action = root.firstText("Apply preset");
        assertNotNull(action);
        action.performClick();
        assertTrue(GamePresets.isActive(FlagStore.get(), GamePresets.games()[0]));
        assertNotNull(root.firstText("Clear preset"));
    }

    /** Small view-tree helper for asserting on programmatic pages. */
    private static final class ViewGroupRoot {
        private final android.view.View root;

        ViewGroupRoot(android.view.View root) {
            this.root = root;
        }

        boolean containsText(String text) {
            return firstText(text) != null;
        }

        TextView firstText(String text) {
            return find(root, text);
        }

        private static TextView find(android.view.View view, String text) {
            if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) {
                return (TextView) view;
            }
            if (view instanceof android.view.ViewGroup) {
                android.view.ViewGroup group = (android.view.ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) {
                    TextView found = find(group.getChildAt(i), text);
                    if (found != null) {
                        return found;
                    }
                }
            }
            return null;
        }
    }
}
