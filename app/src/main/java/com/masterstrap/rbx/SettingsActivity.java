package com.masterstrap.rbx;

import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.masterstrap.rbx.UI.Elements.Settings.Pages.AboutFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.AppearanceFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.BehaviourFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.FastFlagFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.FastFlagsEditorFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.GamesFragment;
import com.masterstrap.rbx.UI.Elements.Settings.Pages.ResolutionFragment;

import java.util.LinkedHashMap;
import java.util.Map;

/** Settings host with the Masterstrap two-pane layout (categories on the left, page on the right). */
public class SettingsActivity extends BaseActivity {

    public static final String EXTRA_PAGE = "page";

    private static final String[] PAGES = {"fastflag", "games", "resolution", "launcher", "appearance", "about"};
    private static final int[] CATEGORY_LABELS = {
            R.string.cat_fastflag, R.string.cat_games, R.string.cat_resolution,
            R.string.cat_launcher, R.string.cat_appearance, R.string.cat_about
    };
    private static final int[] PAGE_TITLES = {
            R.string.page_fastflag_title, R.string.page_games_title, R.string.page_resolution_title,
            R.string.page_launcher_title, R.string.page_appearance_title, R.string.page_about_title
    };
    private static final int[] PAGE_DESCRIPTIONS = {
            R.string.page_fastflag_description, R.string.page_games_description, R.string.page_resolution_description,
            R.string.page_launcher_description, R.string.page_appearance_description, R.string.page_about_description
    };

    private final Map<String, TextView> categoryViews = new LinkedHashMap<>();
    private TextView titleView;
    private TextView subtitleView;
    private String currentPage = "fastflag";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        titleView = findViewById(R.id.textview5);
        subtitleView = findViewById(R.id.textview3);
        LinearLayout categories = findViewById(R.id.linear_categories);
        buildCategories(categories);

        findViewById(R.id.button_close).setOnClickListener(v -> finish());
        findViewById(R.id.button_save).setOnClickListener(v -> {
            FlagStore.get().save();
            Toast.makeText(this, R.string.settings_saved_toast, Toast.LENGTH_SHORT).show();
            refreshCurrentFragment();
        });
        findViewById(R.id.button_saveandlaunch).setOnClickListener(v -> {
            FlagStore.get().save();
            LaunchUi.prepareAndLaunch(this);
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!"fastflag".equals(currentPage) && isEditorOpen()) {
                    selectPage("fastflag");
                } else {
                    finish();
                }
            }
        });

        String page = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PAGE);
        selectPage(normalizePage(page));
    }

    private static String normalizePage(String page) {
        if (page == null) {
            return "fastflag";
        }
        for (String candidate : PAGES) {
            if (candidate.equals(page)) {
                return candidate;
            }
        }
        if ("editor".equals(page)) {
            return "editor";
        }
        return "fastflag";
    }

    private boolean isEditorOpen() {
        Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.page_container);
        return fragment instanceof FastFlagsEditorFragment;
    }

    private void buildCategories(LinearLayout container) {
        int padH = dp(10);
        int padV = dp(10);
        for (int i = 0; i < PAGES.length; i++) {
            final String page = PAGES[i];
            TextView item = new TextView(this);
            item.setText(CATEGORY_LABELS[i]);
            item.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(padH, padV, padH, padV);
            item.setClickable(true);
            item.setFocusable(true);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = dp(4);
            item.setLayoutParams(params);
            item.setOnClickListener(v -> selectPage(page));
            categoryViews.put(page, item);
            container.addView(item);
        }
    }

    private static int dp(int value) {
        return Math.round(value * android.content.res.Resources.getSystem().getDisplayMetrics().density);
    }

    private void refreshCategoryStyles() {
        String selected = isEditorOpen() ? "fastflag" : currentPage;
        for (Map.Entry<String, TextView> entry : categoryViews.entrySet()) {
            boolean active = entry.getKey().equals(selected);
            TextView view = entry.getValue();
            view.setBackgroundResource(active ? R.drawable.bg_card : 0);
            view.setTextColor(ContextCompat.getColor(this, active ? R.color.textPrimary : R.color.textSecondary));
            view.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    /** Opens a settings page. "editor" opens the FastFlag Editor inside the FastFlag category. */
    public void movePage(String page) {
        selectPage(normalizePage(page));
    }

    private void selectPage(String page) {
        Fragment fragment;
        int titleRes;
        int descRes;
        if ("editor".equals(page)) {
            currentPage = "editor";
            fragment = new FastFlagsEditorFragment();
            titleRes = R.string.page_editor_title;
            descRes = R.string.page_editor_description;
        } else {
            currentPage = page;
            int index = 0;
            for (int i = 0; i < PAGES.length; i++) {
                if (PAGES[i].equals(page)) {
                    index = i;
                    break;
                }
            }
            titleRes = PAGE_TITLES[index];
            descRes = PAGE_DESCRIPTIONS[index];
            switch (page) {
                case "games":
                    fragment = new GamesFragment();
                    break;
                case "resolution":
                    fragment = new ResolutionFragment();
                    break;
                case "launcher":
                    fragment = new BehaviourFragment();
                    break;
                case "appearance":
                    fragment = new AppearanceFragment();
                    break;
                case "about":
                    fragment = new AboutFragment();
                    break;
                case "fastflag":
                default:
                    fragment = new FastFlagFragment();
                    break;
            }
        }
        titleView.setText(titleRes);
        subtitleView.setText(descRes);
        refreshCategoryStyles();
        if (getSupportFragmentManager().isStateSaved()) {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.page_container, fragment)
                    .commitAllowingStateLoss();
        } else {
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.page_container, fragment)
                    .commit();
        }
    }

    private void refreshCurrentFragment() {
        selectPage(currentPage);
    }

    /** Returns the currently displayed page id ("fastflag", "editor", ...). */
    public String getCurrentPage() {
        return currentPage;
    }
}
