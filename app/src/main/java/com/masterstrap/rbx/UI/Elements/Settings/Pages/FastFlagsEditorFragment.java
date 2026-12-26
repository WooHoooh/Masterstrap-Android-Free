package com.masterstrap.rbx.UI.Elements.Settings.Pages;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.masterstrap.rbx.Extensions.CustomUIComponents;
import com.masterstrap.rbx.FlagJson;
import com.masterstrap.rbx.FlagStore;
import com.masterstrap.rbx.R;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Full FastFlag editor: add, edit, delete, search, import, export and backups. */
public class FastFlagsEditorFragment extends Fragment {

    private static final class Row {
        final String name;
        final Object value;

        Row(String name, Object value) {
            this.name = name;
            this.value = value;
        }
    }

    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "masterstrap-editor-io");
        thread.setDaemon(true);
        return thread;
    });
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Row> rows = new ArrayList<>();

    private FlagStore store;
    private ArrayAdapter<Row> adapter;
    private EditText searchInput;
    private TextView countView;
    private EditText importInput;
    private String pendingExportJson;

    private final ActivityResultLauncher<String> createDocument = registerForActivityResult(
            new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null) {
                    writeExport(uri);
                }
            });

    private final ActivityResultLauncher<String[]> openDocument = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    readImportFile(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_flags_editor, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        store = FlagStore.get();
        ((TextView) view.findViewById(R.id.textview_description)).setText(R.string.editor_description);
        searchInput = view.findViewById(R.id.edittext_search);
        countView = view.findViewById(R.id.textview_count);
        ListView list = view.findViewById(R.id.listview_flag);

        buildActions(view.findViewById(R.id.linear_actions));

        adapter = new ArrayAdapter<Row>(requireContext(), 0, rows) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                View item = convertView;
                if (item == null) {
                    item = LayoutInflater.from(parent.getContext())
                            .inflate(R.layout.item_flag, parent, false);
                }
                Row row = rows.get(position);
                ((TextView) item.findViewById(R.id.textview_name)).setText(row.name);
                ((TextView) item.findViewById(R.id.textview_value)).setText(FlagJson.displayValue(row.value));
                return item;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, v, position, id) -> {
            if (position >= 0 && position < rows.size()) {
                showFlagDialog(rows.get(position).name);
            }
        });
        list.setOnItemLongClickListener((parent, v, position, id) -> {
            if (position >= 0 && position < rows.size()) {
                confirmDelete(rows.get(position).name);
            }
            return true;
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                refreshList();
            }
        });

        refreshList();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            refreshList();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        main.removeCallbacksAndMessages(null);
        io.shutdownNow();
        importInput = null;
        adapter = null;
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }

    private void buildActions(LinearLayout actions) {
        Context context = requireContext();
        addAction(actions, CustomUIComponents.chipButton(context, getString(R.string.editor_add), true),
                v -> showFlagDialog(null));
        addAction(actions, CustomUIComponents.chipButton(context, getString(R.string.editor_import), false),
                v -> showImportDialog());
        addAction(actions, CustomUIComponents.chipButton(context, getString(R.string.editor_export), false),
                v -> showExportDialog());
        addAction(actions, CustomUIComponents.chipButton(context, getString(R.string.editor_copy_all), false),
                v -> copyToClipboard(store.toJson()));
        addAction(actions, CustomUIComponents.chipButton(context, getString(R.string.editor_delete_all), false),
                v -> confirmDeleteAll());
        addAction(actions, CustomUIComponents.chipButton(context, getString(R.string.editor_backups), false),
                v -> showBackupsDialog());
    }

    private void addAction(LinearLayout actions, TextView button, View.OnClickListener listener) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(dp(6));
        button.setLayoutParams(params);
        button.setOnClickListener(listener);
        actions.addView(button);
    }

    private void refreshList() {
        if (adapter == null || countView == null) {
            return;
        }
        String query = searchInput == null ? "" : searchInput.getText().toString().trim().toLowerCase(Locale.US);
        Map<String, Object> snapshot = store.snapshot();
        rows.clear();
        for (String key : store.sortedKeys()) {
            Object value = snapshot.get(key);
            if (query.isEmpty()
                    || key.toLowerCase(Locale.US).contains(query)
                    || FlagJson.displayValue(value).toLowerCase(Locale.US).contains(query)) {
                rows.add(new Row(key, value));
            }
        }
        adapter.notifyDataSetChanged();
        if (rows.isEmpty()) {
            countView.setText(query.isEmpty() ? getString(R.string.editor_empty) : getString(R.string.editor_count, 0));
        } else {
            countView.setText(getString(R.string.editor_count, rows.size()));
        }
    }

    // ---- Add / edit / delete ----

    private EditText makeInput(Context context, String hint, String text, boolean multiline) {
        EditText input = new EditText(context);
        input.setBackgroundResource(R.drawable.bg_input);
        input.setTextColor(ContextCompat.getColor(context, R.color.textPrimary));
        input.setHintTextColor(ContextCompat.getColor(context, R.color.textMuted));
        input.setHint(hint);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        input.setPadding(dp(10), dp(8), dp(10), dp(8));
        if (multiline) {
            input.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            input.setGravity(Gravity.TOP | Gravity.START);
            input.setMinLines(5);
            input.setMaxLines(10);
        } else {
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            input.setSingleLine(true);
        }
        if (text != null) {
            input.setText(text);
            input.setSelection(input.getText().length());
        }
        return input;
    }

    private void showFlagDialog(@Nullable String existingName) {
        final boolean editing = existingName != null;
        final Context context = requireContext();
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        int padH = dp(16);
        container.setPadding(padH, dp(8), padH, 0);

        final EditText nameInput = makeInput(context, getString(R.string.editor_name_hint),
                editing ? existingName : "", false);
        if (editing) {
            nameInput.setEnabled(false);
            nameInput.setAlpha(0.6f);
        }
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nameParams.bottomMargin = dp(8);
        container.addView(nameInput, nameParams);

        Object initialValue = editing ? store.get(existingName) : null;
        final EditText valueInput = makeInput(context, getString(R.string.editor_value_hint),
                editing ? FlagJson.displayValue(initialValue) : "", false);
        container.addView(valueInput);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle(editing ? R.string.editor_edit_title : R.string.editor_add_title)
                .setView(container)
                .setPositiveButton(R.string.common_save, null)
                .setNegativeButton(R.string.common_cancel, null);
        if (editing) {
            builder.setNeutralButton(R.string.common_delete, null);
        }
        final AlertDialog dialog = builder.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();
            String rawValue = valueInput.getText().toString();
            if (!FlagJson.isValidKey(name)) {
                nameInput.setError(getString(R.string.editor_invalid_name));
                return;
            }
            if (!editing && store.contains(name)) {
                nameInput.setError(getString(R.string.editor_duplicate));
                return;
            }
            if (rawValue.trim().isEmpty()) {
                valueInput.setError(getString(R.string.editor_invalid_value));
                return;
            }
            Object parsed;
            try {
                parsed = FlagJson.normalizeImported(FlagJson.parseValue(rawValue));
            } catch (IllegalArgumentException error) {
                valueInput.setError(getString(R.string.editor_invalid_value));
                return;
            }
            try {
                store.put(name, parsed);
            } catch (IllegalArgumentException error) {
                valueInput.setError(getString(R.string.editor_invalid_value));
                return;
            }
            dialog.dismiss();
            refreshList();
            Toast.makeText(requireContext(), R.string.editor_flag_saved, Toast.LENGTH_SHORT).show();
        });
        if (editing) {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                dialog.dismiss();
                confirmDelete(existingName);
            });
        }
    }

    private void confirmDelete(final String name) {
        if (!isAdded()) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.editor_delete_flag_title)
                .setMessage(getString(R.string.editor_delete_flag_message, name))
                .setPositiveButton(R.string.common_delete, (dialog, which) -> {
                    store.remove(name);
                    refreshList();
                    Toast.makeText(requireContext(), R.string.editor_flag_deleted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.common_cancel, null)
                .show();
    }

    private void confirmDeleteAll() {
        if (!isAdded()) {
            return;
        }
        if (store.isEmpty()) {
            Toast.makeText(requireContext(), R.string.editor_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.editor_delete_all)
                .setMessage(getString(R.string.editor_delete_all_message, store.size()))
                .setPositiveButton(R.string.common_delete, (dialog, which) -> {
                    store.clear();
                    refreshList();
                    Toast.makeText(requireContext(), R.string.editor_flag_deleted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.common_cancel, null)
                .show();
    }

    // ---- Import ----

    private void showImportDialog() {
        final Context context = requireContext();
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        int padH = dp(16);
        container.setPadding(padH, dp(8), padH, 0);
        final EditText input = makeInput(context, getString(R.string.editor_import_hint), "", true);
        container.addView(input);
        importInput = input;

        final AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.editor_import_title)
                .setView(container)
                .setPositiveButton(R.string.editor_import_action, null)
                .setNeutralButton(R.string.editor_import_from_file, null)
                .setNegativeButton(R.string.common_cancel, null)
                .show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = input.getText().toString();
            if (text.trim().isEmpty()) {
                Toast.makeText(requireContext(), R.string.editor_import_empty, Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            handleImportText(text);
        });
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v ->
                openDocument.launch(new String[]{"application/json", "text/plain", "*/*"}));
        dialog.setOnDismissListener(d -> {
            if (importInput == input) {
                importInput = null;
            }
        });
    }

    private void readImportFile(final Uri uri) {
        final Context app = requireContext().getApplicationContext();
        io.execute(() -> {
            String text = null;
            String error = null;
            try (InputStream in = app.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    error = "The file could not be opened";
                } else {
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                    text = new String(out.toByteArray(), StandardCharsets.UTF_8);
                }
            } catch (Exception e) {
                error = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final String resultText = text;
            final String resultError = error;
            main.post(() -> {
                if (!isAdded()) {
                    return;
                }
                if (resultText == null) {
                    Toast.makeText(requireContext(),
                            getString(R.string.editor_read_failed, resultError == null ? "unknown error" : resultError),
                            Toast.LENGTH_LONG).show();
                    return;
                }
                if (importInput != null) {
                    importInput.setText(resultText);
                    importInput.setSelection(importInput.getText().length());
                } else {
                    handleImportText(resultText);
                }
            });
        });
    }

    private void handleImportText(String text) {
        if (!isAdded()) {
            return;
        }
        final FlagStore.ImportResult result;
        try {
            result = store.parseImport(text);
        } catch (IllegalArgumentException error) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.editor_import_title)
                    .setMessage(getString(R.string.editor_import_invalid,
                            error.getMessage() == null ? "invalid JSON" : error.getMessage()))
                    .setPositiveButton(R.string.common_ok, null)
                    .show();
            return;
        }
        if (result.incoming.isEmpty()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.editor_import_title)
                    .setMessage(R.string.editor_import_no_flags)
                    .setPositiveButton(R.string.common_ok, null)
                    .show();
            return;
        }
        if (result.conflicts.isEmpty()) {
            finishImport(result, false);
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.editor_import_title)
                .setMessage(getString(R.string.editor_import_conflicts_message, result.conflicts.size()))
                .setPositiveButton(R.string.editor_import_replace, (dialog, which) -> finishImport(result, true))
                .setNegativeButton(R.string.editor_import_keep, (dialog, which) -> finishImport(result, false))
                .setNeutralButton(R.string.common_cancel, null)
                .show();
    }

    private void finishImport(FlagStore.ImportResult result, boolean replaceConflicts) {
        int[] counts = store.applyImport(result, replaceConflicts);
        int added = counts[0];
        int replaced = counts[1];
        String message = getString(R.string.editor_import_done, added + replaced, added, replaced);
        if (result.skipped > 0) {
            message += "\n" + getString(R.string.editor_import_skipped, result.skipped);
        }
        refreshList();
        if (!isAdded()) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.editor_import_title)
                .setMessage(message)
                .setPositiveButton(R.string.common_ok, null)
                .show();
    }

    // ---- Export ----

    private void showExportDialog() {
        final Context context = requireContext();
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.editor_export_title)
                .setMessage(R.string.editor_export_choice)
                .setPositiveButton(R.string.editor_copy_action, (dialog, which) -> copyToClipboard(store.toJson()))
                .setNegativeButton(R.string.editor_save_file_action, (dialog, which) -> {
                    pendingExportJson = store.toJson();
                    try {
                        createDocument.launch(getString(R.string.editor_export_file_name));
                    } catch (Exception error) {
                        pendingExportJson = null;
                        Toast.makeText(context, getString(R.string.editor_export_failed,
                                error.getMessage() == null ? error.toString() : error.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                })
                .setNeutralButton(R.string.common_cancel, null)
                .show();
    }

    private void writeExport(final Uri uri) {
        final String json = pendingExportJson == null ? store.toJson() : pendingExportJson;
        pendingExportJson = null;
        if (!isAdded()) {
            return;
        }
        final Context app = requireContext().getApplicationContext();
        io.execute(() -> {
            String error = null;
            try (OutputStream out = app.getContentResolver().openOutputStream(uri, "wt")) {
                if (out == null) {
                    throw new IOException("The file could not be opened");
                }
                out.write(json.getBytes(StandardCharsets.UTF_8));
                out.flush();
            } catch (Exception e) {
                error = e.getMessage() == null ? e.toString() : e.getMessage();
            }
            final String resultError = error;
            main.post(() -> {
                if (!isAdded()) {
                    return;
                }
                if (resultError == null) {
                    Toast.makeText(requireContext(), R.string.editor_saved_file, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(),
                            getString(R.string.editor_export_failed, resultError), Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void copyToClipboard(String json) {
        Context context = getContext();
        if (context == null) {
            return;
        }
        ClipboardManager manager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager != null) {
            manager.setPrimaryClip(ClipData.newPlainText("ClientAppSettings.json", json));
            Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show();
        }
    }

    // ---- Backups ----

    private void showBackupsDialog() {
        final Context context = requireContext();
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        int padH = dp(16);
        container.setPadding(padH, dp(8), padH, 0);

        final EditText nameInput = makeInput(context, getString(R.string.editor_backup_name_hint), "", false);
        container.addView(nameInput);

        LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsParams.topMargin = dp(8);
        container.addView(buttons, buttonsParams);

        final TextView saveButton = CustomUIComponents.chipButton(context,
                getString(R.string.editor_backup_save), true);
        final TextView loadButton = CustomUIComponents.chipButton(context,
                getString(R.string.editor_backup_load), false);
        final TextView deleteButton = CustomUIComponents.chipButton(context,
                getString(R.string.editor_backup_delete), false);
        LinearLayout.LayoutParams chipGap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipGap.setMarginEnd(dp(6));
        buttons.addView(saveButton, chipGap);
        LinearLayout.LayoutParams chipGap2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipGap2.setMarginEnd(dp(6));
        buttons.addView(loadButton, chipGap2);
        buttons.addView(deleteButton);

        final TextView emptyView = new TextView(context);
        emptyView.setText(R.string.editor_backup_none);
        emptyView.setTextColor(ContextCompat.getColor(context, R.color.textMuted));
        emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        LinearLayout.LayoutParams emptyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        emptyParams.topMargin = dp(8);
        container.addView(emptyView, emptyParams);

        final ListView backupList = new ListView(context);
        backupList.setDivider(null);
        backupList.setDividerHeight(0);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(160));
        listParams.topMargin = dp(4);
        container.addView(backupList, listParams);

        final List<FlagStore.Backup> backups = new ArrayList<>();
        final ArrayAdapter<String> backupAdapter = new ArrayAdapter<String>(context,
                android.R.layout.simple_list_item_1, new ArrayList<String>()) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(ContextCompat.getColor(context, R.color.textPrimary));
                view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                view.setPadding(dp(4), dp(8), dp(4), dp(8));
                return view;
            }
        };
        backupList.setAdapter(backupAdapter);
        backupList.setEmptyView(emptyView);

        final int[] selected = {-1};
        backupList.setOnItemClickListener((parent, view, position, id) -> selected[0] = position);

        final AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.editor_backup_title)
                .setView(container)
                .setNegativeButton(R.string.common_close, null)
                .create();

        final Runnable reload = () -> {
            backups.clear();
            backups.addAll(store.listBackups());
            backupAdapter.clear();
            for (FlagStore.Backup backup : backups) {
                backupAdapter.add(backup.name);
            }
            backupAdapter.notifyDataSetChanged();
            selected[0] = -1;
        };

        saveButton.setOnClickListener(v -> {
            store.saveBackup(nameInput.getText().toString());
            nameInput.setText("");
            reload.run();
            Toast.makeText(requireContext(), R.string.editor_backup_saved, Toast.LENGTH_SHORT).show();
        });
        loadButton.setOnClickListener(v -> {
            int index = selected[0];
            if (index < 0 || index >= backups.size()) {
                Toast.makeText(requireContext(), R.string.editor_backup_select, Toast.LENGTH_SHORT).show();
                return;
            }
            if (store.loadBackup(backups.get(index).name)) {
                refreshList();
                dialog.dismiss();
                Toast.makeText(requireContext(), R.string.editor_backup_loaded, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), R.string.editor_backup_select, Toast.LENGTH_SHORT).show();
            }
        });
        deleteButton.setOnClickListener(v -> {
            int index = selected[0];
            if (index < 0 || index >= backups.size()) {
                Toast.makeText(requireContext(), R.string.editor_backup_select, Toast.LENGTH_SHORT).show();
                return;
            }
            store.deleteBackup(backups.get(index).name);
            reload.run();
            Toast.makeText(requireContext(), R.string.editor_backup_deleted, Toast.LENGTH_SHORT).show();
        });

        reload.run();
        dialog.show();
    }
}
