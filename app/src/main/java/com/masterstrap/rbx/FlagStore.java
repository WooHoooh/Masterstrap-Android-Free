package com.masterstrap.rbx;

import android.content.Context;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Persistent store for the active FastFlags plus named backups.
 * Backed by filesDir/flags.json so the data is private to the app.
 */
public final class FlagStore {

    private static FlagStore instance;
    private static final Pattern BACKUP_CHARS = Pattern.compile("[^A-Za-z0-9._-]");

    private final File flagsFile;
    private final File backupDir;
    private final LinkedHashMap<String, Object> flags = new LinkedHashMap<>();
    private boolean loaded;

    private FlagStore(Context context) {
        this.flagsFile = new File(context.getFilesDir(), "flags.json");
        this.backupDir = new File(context.getFilesDir(), "backups");
        //noinspection ResultOfMethodCallIgnored
        this.backupDir.mkdirs();
    }

    public static synchronized FlagStore init(Context context) {
        if (instance == null) {
            instance = new FlagStore(context.getApplicationContext());
        }
        return instance;
    }

    public static synchronized FlagStore get() {
        if (instance == null) {
            Context context = App.getAppContext();
            if (context == null) {
                throw new IllegalStateException("App context is not ready");
            }
            init(context);
        }
        return instance;
    }

    /** Test hook: forgets the singleton so a new context can be used. */
    static synchronized void resetForTests() {
        instance = null;
    }

    public synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (!flagsFile.isFile()) {
            return;
        }
        try {
            String json = readFile(flagsFile);
            FlagJson.ParseResult result = FlagJson.parseObject(json);
            flags.clear();
            flags.putAll(result.flags);
        } catch (Exception error) {
            if (App.getAppContext() != null) {
                App.getLogger().writeException("FlagStore.load", error);
            }
        }
    }

    public synchronized void save() {
        load();
        try {
            writeFileAtomically(flagsFile, toJsonLocked());
        } catch (Exception error) {
            if (App.getAppContext() != null) {
                App.getLogger().writeException("FlagStore.save", error);
            }
        }
    }

    public synchronized Map<String, Object> snapshot() {
        load();
        return new LinkedHashMap<>(flags);
    }

    public synchronized List<String> sortedKeys() {
        load();
        List<String> keys = new ArrayList<>(flags.keySet());
        Collections.sort(keys, String.CASE_INSENSITIVE_ORDER);
        return keys;
    }

    public synchronized int size() {
        load();
        return flags.size();
    }

    public synchronized boolean isEmpty() {
        load();
        return flags.isEmpty();
    }

    public synchronized Object get(String key) {
        load();
        return flags.get(key);
    }

    public synchronized boolean contains(String key) {
        load();
        return flags.containsKey(key);
    }

    public synchronized void put(String key, Object value) {
        if (!FlagJson.isValidKey(key)) {
            throw new IllegalArgumentException("Invalid flag name");
        }
        if (value == null) {
            throw new IllegalArgumentException("Invalid flag value");
        }
        load();
        flags.put(key, value);
        save();
    }

    public synchronized boolean remove(String key) {
        load();
        boolean removed = flags.remove(key) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    public synchronized void putAll(Map<String, Object> values) {
        load();
        for (Map.Entry<String, Object> e : values.entrySet()) {
            if (FlagJson.isValidKey(e.getKey()) && e.getValue() != null) {
                flags.put(e.getKey(), e.getValue());
            }
        }
        save();
    }

    public synchronized void removeAll(Collection<String> keys) {
        load();
        boolean changed = false;
        for (String key : keys) {
            changed |= flags.remove(key) != null;
        }
        if (changed) {
            save();
        }
    }

    public synchronized void replaceAll(Map<String, Object> values) {
        load();
        flags.clear();
        for (Map.Entry<String, Object> e : values.entrySet()) {
            if (FlagJson.isValidKey(e.getKey()) && e.getValue() != null) {
                flags.put(e.getKey(), e.getValue());
            }
        }
        save();
    }

    public synchronized void clear() {
        load();
        flags.clear();
        save();
    }

    public synchronized String toJson() {
        load();
        return toJsonLocked();
    }

    private String toJsonLocked() {
        return FlagJson.stringify(flags, true);
    }

    // ---- Import ----

    public static final class ImportResult {
        public final LinkedHashMap<String, Object> incoming;
        public final List<String> conflicts;
        public final int skipped;

        ImportResult(LinkedHashMap<String, Object> incoming, List<String> conflicts, int skipped) {
            this.incoming = incoming;
            this.conflicts = conflicts;
            this.skipped = skipped;
        }
    }

    public synchronized ImportResult parseImport(String json) {
        FlagJson.ParseResult parsed = FlagJson.parseObject(json);
        load();
        List<String> conflicts = new ArrayList<>();
        LinkedHashMap<String, Object> incoming = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : parsed.flags.entrySet()) {
            incoming.put(e.getKey(), FlagJson.normalizeImported(e.getValue()));
            if (flags.containsKey(e.getKey())) {
                conflicts.add(e.getKey());
            }
        }
        return new ImportResult(incoming, conflicts, parsed.skipped);
    }

    /** Returns {added, replaced}. */
    public synchronized int[] applyImport(ImportResult result, boolean replaceConflicts) {
        load();
        int added = 0;
        int replaced = 0;
        for (Map.Entry<String, Object> e : result.incoming.entrySet()) {
            boolean exists = flags.containsKey(e.getKey());
            if (exists) {
                if (replaceConflicts) {
                    flags.put(e.getKey(), e.getValue());
                    replaced++;
                }
            } else {
                flags.put(e.getKey(), e.getValue());
                added++;
            }
        }
        save();
        return new int[]{added, replaced};
    }

    // ---- Backups ----

    public static final class Backup {
        public final String name;
        public final long modified;

        Backup(String name, long modified) {
            this.name = name;
            this.modified = modified;
        }
    }

    public synchronized String saveBackup(String rawName) {
        String base = rawName == null ? "" : rawName.trim();
        if (base.isEmpty()) {
            base = "backup-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
                    .format(new java.util.Date());
        }
        base = BACKUP_CHARS.matcher(base).replaceAll("_");
        if (base.length() > 60) {
            base = base.substring(0, 60);
        }
        if (base.isEmpty()) {
            base = "backup";
        }
        //noinspection ResultOfMethodCallIgnored
        backupDir.mkdirs();
        File target = new File(backupDir, base + ".json");
        try {
            writeFileAtomically(target, toJson());
        } catch (IOException error) {
            if (App.getAppContext() != null) {
                App.getLogger().writeException("FlagStore.saveBackup", error);
            }
        }
        return base;
    }

    public synchronized List<Backup> listBackups() {
        List<Backup> out = new ArrayList<>();
        File[] files = backupDir.listFiles();
        if (files != null) {
            for (File file : files) {
                String n = file.getName();
                if (file.isFile() && n.endsWith(".json")) {
                    out.add(new Backup(n.substring(0, n.length() - 5), file.lastModified()));
                }
            }
        }
        Collections.sort(out, (a, b) -> Long.compare(b.modified, a.modified));
        return out;
    }

    public synchronized boolean loadBackup(String name) {
        File file = backupFile(name);
        if (file == null || !file.isFile()) {
            return false;
        }
        try {
            FlagJson.ParseResult result = FlagJson.parseObject(readFile(file));
            replaceAll(result.flags);
            return true;
        } catch (Exception error) {
            if (App.getAppContext() != null) {
                App.getLogger().writeException("FlagStore.loadBackup", error);
            }
            return false;
        }
    }

    public synchronized boolean deleteBackup(String name) {
        File file = backupFile(name);
        return file != null && file.isFile() && file.delete();
    }

    private File backupFile(String name) {
        if (name == null) {
            return null;
        }
        String safe = BACKUP_CHARS.matcher(name).replaceAll("_");
        if (safe.isEmpty()) {
            return null;
        }
        return new File(backupDir, safe + ".json");
    }

    // ---- File helpers ----

    private static String readFile(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static void writeFileAtomically(File target, String content) throws IOException {
        File parent = target.getParentFile();
        if (parent != null) {
            //noinspection ResultOfMethodCallIgnored
            parent.mkdirs();
        }
        File tmp = new File(target.getParentFile(), target.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        if (!tmp.renameTo(target)) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            if (!tmp.renameTo(target)) {
                throw new IOException("Could not move " + tmp + " to " + target);
            }
        }
    }

    /** Helper for tests and tools that need a JSONObject view. */
    public static JSONObject toJsonObject(Map<String, Object> flags) {
        JSONObject object = new JSONObject();
        try {
            for (Map.Entry<String, Object> e : flags.entrySet()) {
                object.put(e.getKey(), e.getValue());
            }
        } catch (Exception ignored) {
        }
        return object;
    }
}
