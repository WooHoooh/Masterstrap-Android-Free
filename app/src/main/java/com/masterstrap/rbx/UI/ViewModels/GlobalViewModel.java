package com.masterstrap.rbx.UI.ViewModels;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.masterstrap.rbx.App;

public final class GlobalViewModel {

    private GlobalViewModel() {
    }

    public static void openWebpage(Context context, String url) {
        if (context == null || url == null || url.trim().isEmpty()) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException error) {
            App.getLogger().writeException("GlobalViewModel.openWebpage", error);
        }
    }
}
