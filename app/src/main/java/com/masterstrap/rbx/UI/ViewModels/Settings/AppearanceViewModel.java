package com.masterstrap.rbx.UI.ViewModels.Settings;

import com.masterstrap.rbx.App;

/** Backing methods for the Appearance settings page. */
public class AppearanceViewModel {

    public AppearanceViewModel() {
    }

    public String get_app_theme() {
        return App.getMasterstrapSettings().getAppThemeInApp();
    }

    public void set_app_theme(String value) {
        App.getMasterstrapSettings().setAppThemeInApp(value);
        App.applyTheme();
    }

    public boolean is_force_portrait() {
        return App.getMasterstrapSettings().isForcePotraitMode();
    }

    public void set_force_portrait(boolean value) {
        App.getMasterstrapSettings().setForcePotraitMode(value);
    }
}
