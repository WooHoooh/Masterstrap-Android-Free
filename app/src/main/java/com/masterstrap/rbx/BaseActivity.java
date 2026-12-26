package com.masterstrap.rbx;

import android.content.pm.ActivityInfo;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/** Shared activity behaviour: saved orientation and persisted app-window display mode. */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applyOrientationNow();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyOrientationNow();
        DisplayResolutionManager.applySavedMode(this);
    }

    /** Applies the "Force portrait mode" setting immediately. */
    public void applyOrientationNow() {
        boolean portrait = App.getMasterstrapSettings().isForcePotraitMode();
        setRequestedOrientation(portrait
                ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
    }
}
