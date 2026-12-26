package com.masterstrap.rbx.UI.Elements.Settings.Pages;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.masterstrap.rbx.Models.MethodPair;
import com.masterstrap.rbx.R;

/** Base class for the scrollable settings pages built from CustomUIComponents. */
public abstract class SettingsPageFragment extends Fragment {

    protected LinearLayout content;

    protected abstract int descriptionRes();

    protected abstract void buildPage(LinearLayout content);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_page, container, false);
        content = view.findViewById(R.id.linear_content);
        TextView description = view.findViewById(R.id.textview_description);
        description.setText(descriptionRes());
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        content.removeAllViews();
        buildPage(content);
    }

    protected String str(int res, Object... args) {
        return requireContext().getString(res, args);
    }

    protected static MethodPair pair(Class<?> clazz, String getter, String setter, Class<?>... setterParams) {
        try {
            return new MethodPair(clazz.getMethod(getter), clazz.getMethod(setter, setterParams));
        } catch (NoSuchMethodException error) {
            throw new IllegalStateException("Missing setting method on " + clazz.getSimpleName() + ": " + getter, error);
        }
    }
}
