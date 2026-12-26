package com.masterstrap.rbx.UI.ViewModels.Settings;

import com.masterstrap.rbx.App;
import com.masterstrap.rbx.FlagPresets;
import com.masterstrap.rbx.FlagStore;

/** Backing methods for the Launcher (behaviour) settings page. */
public class BehaviourViewModel {

    public BehaviourViewModel() {
    }

    public String get_preferred_roblox_app() {
        return App.getMasterstrapSettings().getPreferredRobloxApp();
    }

    public void set_preferred_roblox_app(String value) {
        App.getMasterstrapSettings().setPreferredRobloxApp(value);
    }

    public String get_framerate_limit() {
        return App.getMasterstrapSettings().getFramerateLimit();
    }

    public void set_framerate_limit(String value) {
        String text = value == null ? "" : value.trim();
        App.getMasterstrapSettings().setFramerateLimit(text);
        FlagPresets.applyFramerateLimit(FlagStore.get(), text);
    }
}
