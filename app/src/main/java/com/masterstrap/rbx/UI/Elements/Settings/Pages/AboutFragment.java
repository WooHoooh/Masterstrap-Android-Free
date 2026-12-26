package com.masterstrap.rbx.UI.Elements.Settings.Pages;

import android.content.Context;
import android.widget.LinearLayout;

import com.masterstrap.rbx.App;
import com.masterstrap.rbx.BuildConfig;
import com.masterstrap.rbx.Extensions.CustomUIComponents;
import com.masterstrap.rbx.NativeAbi;
import com.masterstrap.rbx.R;
import com.masterstrap.rbx.UI.ViewModels.GlobalViewModel;

/** Project identity, licence and component information. */
public class AboutFragment extends SettingsPageFragment {

    @Override
    protected int descriptionRes() {
        return R.string.about_description;
    }

    @Override
    protected void buildPage(LinearLayout content) {
        Context context = requireContext();
        CustomUIComponents.addInfo(context, content, getString(R.string.about_free_note));
        CustomUIComponents.addInfo(context, content, getString(R.string.about_version_fmt,
                BuildConfig.VERSION_NAME, BuildConfig.APPLICATION_ID, NativeAbi.describeAbis()));

        CustomUIComponents.addSection(context, content, getString(R.string.about_license_title));
        CustomUIComponents.addInfo(context, content, getString(R.string.about_license_text));

        CustomUIComponents.addSection(context, content, getString(R.string.about_open_repo));
        CustomUIComponents.addButton(context, content, getString(R.string.about_open_repo),
                App.PROJECT_REPO_URL,
                v -> GlobalViewModel.openWebpage(requireContext(), App.PROJECT_REPO_URL));
        CustomUIComponents.addButton(context, content, getString(R.string.about_open_upstream),
                App.PROJECT_UPSTREAM_URL,
                v -> GlobalViewModel.openWebpage(requireContext(), App.PROJECT_UPSTREAM_URL));
        CustomUIComponents.addButton(context, content, getString(R.string.about_open_shizuku),
                App.SHIZUKU_URL,
                v -> GlobalViewModel.openWebpage(requireContext(), App.SHIZUKU_URL));

        CustomUIComponents.addSection(context, content, getString(R.string.about_third_party_title));
        CustomUIComponents.addInfo(context, content, getString(R.string.about_third_party_text));
    }
}
