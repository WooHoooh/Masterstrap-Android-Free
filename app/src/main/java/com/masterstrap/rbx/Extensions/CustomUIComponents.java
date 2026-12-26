package com.masterstrap.rbx.Extensions;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

import com.masterstrap.rbx.App;
import com.masterstrap.rbx.Models.MethodPair;
import com.masterstrap.rbx.R;

import java.lang.reflect.Method;

/**
 * Programmatic Masterstrap-style settings components. Preserves the rounded dark/light card
 * look of the upstream UI while removing the reflection polling loops of the snapshot.
 */
public final class CustomUIComponents {

    public interface OnToggleChanged {
        void onChanged(boolean enabled);
    }

    public static final class ToggleResult {
        public final View view;
        public final SwitchCompat toggle;
        public final TextView nameView;
        public Runnable enable;
        public Runnable disable;
        public OnToggleChanged onToggle;

        ToggleResult(View view, SwitchCompat toggle, TextView nameView) {
            this.view = view;
            this.toggle = toggle;
            this.nameView = nameView;
        }
    }

    public static final class DropdownResult {
        public final View view;
        public final Spinner spinner;
        public final ArrayAdapter<String> adapter;
        public final TextView nameView;

        DropdownResult(View view, Spinner spinner, ArrayAdapter<String> adapter, TextView nameView) {
            this.view = view;
            this.spinner = spinner;
            this.adapter = adapter;
            this.nameView = nameView;
        }
    }

    public static final class TextboxResult {
        public final View view;
        public final EditText editText;
        public final TextView nameView;

        TextboxResult(View view, EditText editText, TextView nameView) {
            this.view = view;
            this.editText = editText;
            this.nameView = nameView;
        }
    }

    public static final class ButtonResult {
        public final View view;
        public final LinearLayout container;
        public final TextView nameView;

        ButtonResult(View view, LinearLayout container, TextView nameView) {
            this.view = view;
            this.container = container;
            this.nameView = nameView;
        }
    }

    private CustomUIComponents() {
    }

    private static int dp(Context context, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    private static int color(Context context, int res) {
        return ContextCompat.getColor(context, res);
    }

    private static LinearLayout newCard(Context context, boolean horizontal) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        if (horizontal) {
            card.setGravity(Gravity.CENTER_VERTICAL);
        }
        card.setBackgroundResource(R.drawable.bg_card);
        int pad = dp(context, 12);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(context, 8);
        card.setLayoutParams(params);
        return card;
    }

    private static LinearLayout textColumn(Context context, String name, String description,
                                           TextView[] nameOut) {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(context);
        title.setText(name);
        title.setTextColor(color(context, R.color.textPrimary));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        column.addView(title);
        if (nameOut != null && nameOut.length > 0) {
            nameOut[0] = title;
        }
        if (description != null && !description.isEmpty()) {
            TextView desc = new TextView(context);
            desc.setText(description);
            desc.setTextColor(color(context, R.color.textSecondary));
            desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
            LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            descParams.topMargin = dp(context, 3);
            desc.setLayoutParams(descParams);
            column.addView(desc);
        }
        return column;
    }

    private static Object instantiate(MethodPair method) {
        try {
            Class<?> clazz = method.getMethod.getDeclaringClass();
            return clazz.getDeclaredConstructor().newInstance();
        } catch (Exception error) {
            App.getLogger().writeException("CustomUIComponents.instantiate", error);
            throw new IllegalStateException("Cannot create view model for " + method.getMethod, error);
        }
    }

    private static void invokeSet(MethodPair method, Object instance, Object value) {
        try {
            Method setter = method.setMethod;
            if (setter.getParameterTypes().length == 1
                    && setter.getParameterTypes()[0] == boolean.class && value instanceof Boolean) {
                setter.invoke(instance, value);
            } else if (setter.getParameterTypes().length == 1
                    && setter.getParameterTypes()[0] == String.class && !(value instanceof String)) {
                setter.invoke(instance, String.valueOf(value));
            } else {
                setter.invoke(instance, value);
            }
        } catch (Exception error) {
            App.getLogger().writeException("CustomUIComponents.set", error);
        }
    }

    private static Object invokeGet(MethodPair method, Object instance) {
        try {
            return method.getMethod.invoke(instance);
        } catch (Exception error) {
            App.getLogger().writeException("CustomUIComponents.get", error);
            return null;
        }
    }

    // ---- Sections and info ----

    public static void addSection(Context context, LinearLayout parent, String title) {
        TextView view = new TextView(context);
        view.setText(title);
        view.setTextColor(color(context, R.color.textSecondary));
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setAllCaps(true);
        view.setLetterSpacing(0.06f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(context, 12);
        params.bottomMargin = dp(context, 6);
        view.setLayoutParams(params);
        parent.addView(view);
    }

    public static TextView addInfo(Context context, LinearLayout parent, String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextColor(color(context, R.color.textSecondary));
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        view.setLineSpacing(dp(context, 2), 1f);
        view.setBackgroundResource(R.drawable.bg_card_alt);
        int pad = dp(context, 12);
        view.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(context, 8);
        view.setLayoutParams(params);
        parent.addView(view);
        return view;
    }

    /** Small pill button used in dialogs, toolbars and editor actions. */
    public static TextView chipButton(Context context, String text, boolean primary) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setGravity(Gravity.CENTER);
        view.setBackgroundResource(primary ? R.drawable.bg_primary_button : R.drawable.bg_chip);
        view.setTextColor(color(context, primary ? R.color.textOnPrimary : R.color.textSecondary));
        view.setPadding(dp(context, 12), dp(context, 7), dp(context, 12), dp(context, 7));
        view.setClickable(true);
        view.setFocusable(true);
        return view;
    }

    // ---- Toggle ----

    public static ToggleResult addToggle(Context context, LinearLayout parent, String name,
                                         String description, MethodPair method) {
        LinearLayout card = newCard(context, true);
        TextView[] nameOut = new TextView[1];
        LinearLayout column = textColumn(context, name, description, nameOut);
        LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        columnParams.setMarginEnd(dp(context, 8));
        card.addView(column, columnParams);

        SwitchCompat toggle = new SwitchCompat(context);
        toggle.setShowText(false);
        card.addView(toggle);

        Object instance = instantiate(method);
        Object initial = invokeGet(method, instance);
        final boolean[] state = {initial instanceof Boolean && (Boolean) initial};
        final boolean[] internal = {false};
        internal[0] = true;
        toggle.setChecked(state[0]);
        internal[0] = false;

        ToggleResult result = new ToggleResult(card, toggle, nameOut[0]);
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (internal[0]) {
                return;
            }
            state[0] = isChecked;
            invokeSet(method, instance, isChecked);
            if (result.onToggle != null) {
                result.onToggle.onChanged(isChecked);
            }
        });
        result.enable = () -> {
            internal[0] = true;
            toggle.setEnabled(true);
            toggle.setAlpha(1f);
            toggle.setChecked(state[0]);
            internal[0] = false;
        };
        result.disable = () -> {
            internal[0] = true;
            toggle.setChecked(false);
            toggle.setEnabled(false);
            toggle.setAlpha(0.4f);
            internal[0] = false;
        };
        parent.addView(card);
        return result;
    }

    // ---- Dropdown ----

    public static DropdownResult addDropdown(Context context, LinearLayout parent, String name,
                                             String description, String[] options,
                                             MethodPair method) {
        return addDropdown(context, parent, name, description, options, options, method);
    }

    public static DropdownResult addDropdown(Context context, LinearLayout parent, String name,
                                             String description, String[] labels, String[] values,
                                             MethodPair method) {
        LinearLayout card = newCard(context, false);
        TextView[] nameOut = new TextView[1];
        card.addView(textColumn(context, name, description, nameOut));

        Spinner spinner = new Spinner(context);
        spinner.setBackgroundResource(R.drawable.bg_input);
        LinearLayout.LayoutParams spinnerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        spinnerParams.topMargin = dp(context, 8);
        spinner.setLayoutParams(spinnerParams);
        spinner.setMinimumHeight(dp(context, 42));

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(context,
                android.R.layout.simple_spinner_item, labels) {
            @Override
            public View getView(int position, View convertView, ViewGroup parentView) {
                TextView view = (TextView) super.getView(position, convertView, parentView);
                view.setTextColor(color(context, R.color.textPrimary));
                view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                view.setPadding(dp(context, 2), dp(context, 8), dp(context, 2), dp(context, 8));
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parentView) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parentView);
                view.setTextColor(color(context, R.color.textPrimary));
                view.setBackgroundColor(color(context, R.color.surfaceCard));
                view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                view.setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 10));
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        Object instance = instantiate(method);
        Object initial = invokeGet(method, instance);
        String initialValue = initial == null ? "" : String.valueOf(initial);
        int index = 0;
        for (int i = 0; i < values.length && i < labels.length; i++) {
            if (values[i].equals(initialValue) || labels[i].equals(initialValue)) {
                index = i;
                break;
            }
        }
        spinner.setSelection(index, false);

        final int[] lastPosition = {index};
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parentView, View view, int position, long id) {
                if (position == lastPosition[0] || position < 0 || position >= values.length) {
                    return;
                }
                lastPosition[0] = position;
                invokeSet(method, instance, values[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parentView) {
            }
        });

        card.addView(spinner);
        parent.addView(card);
        return new DropdownResult(card, spinner, adapter, nameOut[0]);
    }

    // ---- Textbox ----

    public static TextboxResult addTextbox(Context context, LinearLayout parent, String name,
                                           String description, String hint, String typeIs,
                                           MethodPair method) {
        LinearLayout card = newCard(context, false);
        TextView[] nameOut = new TextView[1];
        card.addView(textColumn(context, name, description, nameOut));

        EditText input = new EditText(context);
        input.setBackgroundResource(R.drawable.bg_input);
        input.setTextColor(color(context, R.color.textPrimary));
        input.setHintTextColor(color(context, R.color.textMuted));
        input.setHint(hint == null ? "" : hint);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        input.setSingleLine(true);
        if ("number".equals(typeIs)) {
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
        } else {
            input.setInputType(InputType.TYPE_CLASS_TEXT);
        }
        input.setPadding(dp(context, 10), dp(context, 8), dp(context, 10), dp(context, 8));
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        inputParams.topMargin = dp(context, 8);
        input.setLayoutParams(inputParams);

        Object instance = instantiate(method);
        Object initial = invokeGet(method, instance);
        if (initial != null) {
            input.setText(String.valueOf(initial));
            input.setSelection(input.getText().length());
        }

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                invokeSet(method, instance, s.toString());
            }
        });

        card.addView(input);
        parent.addView(card);
        return new TextboxResult(card, input, nameOut[0]);
    }

    // ---- Button card ----

    public static ButtonResult addButton(Context context, LinearLayout parent, String name,
                                         String description, View.OnClickListener listener) {
        LinearLayout card = newCard(context, true);
        card.setClickable(true);
        card.setFocusable(true);
        TextView[] nameOut = new TextView[1];
        LinearLayout column = textColumn(context, name, description, nameOut);
        LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        card.addView(column, columnParams);

        TextView arrow = new TextView(context);
        arrow.setText("›");
        arrow.setTextColor(color(context, R.color.textSecondary));
        arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        card.addView(arrow);

        if (listener != null) {
            card.setOnClickListener(listener);
        }
        parent.addView(card);
        return new ButtonResult(card, card, nameOut[0]);
    }
}
