package com.masterstrap.rbx;

import android.content.Context;
import android.content.pm.PackageManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import rikka.shizuku.Shizuku;

/**
 * Runs shell commands with elevated privileges, either through Shizuku (recommended, adb
 * shell UID) or through a root shell (su). No command is ever run without the user having
 * installed/granted one of those. All methods are blocking: call them off the main thread.
 */
public final class ShellExecutor {

    public enum Backend {
        ROOT("root"),
        SHIZUKU("Shizuku"),
        NONE("none");

        private final String label;

        Backend(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public static final class Result {
        public final boolean ok;
        public final String output;
        public final int exitCode;

        public Result(boolean ok, String output, int exitCode) {
            this.ok = ok;
            this.output = output == null ? "" : output;
            this.exitCode = exitCode;
        }
    }

    private static final String RC_MARK = "__MS_RC_";
    private static final String RC_END = "__";

    private static volatile boolean rootProbed;
    private static volatile boolean rootAvailable;

    private final Context context;

    private ShellExecutor(Context context) {
        this.context = context;
    }

    public static ShellExecutor get(Context context) {
        return new ShellExecutor(context.getApplicationContext());
    }

    // ---- Shizuku helpers (safe against missing binder) ----

    public static boolean shizukuRunning() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable error) {
            return false;
        }
    }

    public static boolean shizukuGranted() {
        try {
            return shizukuRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable error) {
            return false;
        }
    }

    public static boolean isShizukuInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo("moe.shizuku.privileged.api", 0);
            return true;
        } catch (Exception error) {
            return false;
        }
    }

    public static boolean requestShizukuPermission(int requestCode) {
        try {
            if (!shizukuRunning()) {
                return false;
            }
            Shizuku.requestPermission(requestCode);
            return true;
        } catch (Throwable error) {
            return false;
        }
    }

    public static void addPermissionListener(Shizuku.OnRequestPermissionResultListener listener) {
        try {
            Shizuku.addRequestPermissionResultListener(listener);
        } catch (Throwable ignored) {
            // Shizuku is optional.
        }
    }

    public static void removePermissionListener(Shizuku.OnRequestPermissionResultListener listener) {
        try {
            Shizuku.removeRequestPermissionResultListener(listener);
        } catch (Throwable ignored) {
            // Shizuku is optional.
        }
    }

    // ---- Backend detection ----

    /** Backend known without prompting for root. */
    public static Backend peekBackend() {
        if (shizukuGranted()) {
            return Backend.SHIZUKU;
        }
        if (rootProbed && rootAvailable) {
            return Backend.ROOT;
        }
        return Backend.NONE;
    }

    /** True if a root probe already succeeded in this process. */
    public static boolean isRootKnownAvailable() {
        return rootProbed && rootAvailable;
    }

    /** Detects a usable backend. Probing root may show the su prompt once. */
    public Backend detectBackend() {
        if (shizukuGranted()) {
            return Backend.SHIZUKU;
        }
        probeRoot();
        return rootAvailable ? Backend.ROOT : Backend.NONE;
    }

    private static synchronized void probeRoot() {
        if (rootProbed) {
            return;
        }
        rootProbed = true;
        try {
            Process process = new ProcessBuilder("su").redirectErrorStream(true).start();
            Result result = runProcess(process, "id\nexit\n", 6000);
            rootAvailable = result.output.contains("uid=0") || result.output.contains("(root)");
        } catch (Throwable error) {
            rootAvailable = false;
        }
    }

    static synchronized void resetForTests() {
        rootProbed = false;
        rootAvailable = false;
    }

    // ---- Command execution ----

    public Result run(String script) {
        return run(script, 20000);
    }

    public Result run(String script, long timeoutMs) {
        Backend backend = detectBackend();
        if (backend == Backend.SHIZUKU) {
            return runShizuku(script, timeoutMs);
        }
        if (backend == Backend.ROOT) {
            return runRoot(script, timeoutMs);
        }
        return new Result(false, "No privileged backend available (install Shizuku or use root)", -1);
    }

    private Result runRoot(String script, long timeoutMs) {
        try {
            Process process = new ProcessBuilder("su").redirectErrorStream(true).start();
            String payload = script + "\necho " + RC_MARK + "$?" + RC_END + "\nexit\n";
            return runProcess(process, payload, timeoutMs);
        } catch (Exception error) {
            return new Result(false, "su failed: " + error.getMessage(), -1);
        }
    }

    private Result runShizuku(String script, long timeoutMs) {
        try {
            Process process = newShizukuProcess(
                    "sh", "-c", "{ " + script + "\n} 2>&1; echo " + RC_MARK + "$?" + RC_END);
            return runProcess(process, null, timeoutMs);
        } catch (Throwable error) {
            return new Result(false, "Shizuku failed: " + error, -1);
        }
    }

    private static Process newShizukuProcess(String... command) throws Exception {
        Method method = Shizuku.class.getDeclaredMethod(
                "newProcess", String[].class, String[].class, String.class);
        method.setAccessible(true);
        Object value = method.invoke(null, command, null, null);
        if (!(value instanceof Process)) {
            throw new IllegalStateException("Shizuku.newProcess returned " + value);
        }
        return (Process) value;
    }

    /** Writes a file as the privileged user, replacing it atomically. */
    public Result writeFile(String path, String content, String mode) {
        Backend backend = detectBackend();
        if (backend == Backend.NONE) {
            return new Result(false, "No privileged backend available (install Shizuku or use root)", -1);
        }
        String quotedPath = shellQuote(path);
        String tmp = quotedPath + ".msnew";
        String writeCommand = "cat > " + tmp;
        Result write;
        if (backend == Backend.SHIZUKU) {
            write = runShizukuWithStdin(writeCommand, content);
        } else {
            write = runRootWithStdin(writeCommand, content);
        }
        if (!write.ok) {
            return write;
        }
        String finish = "mv -f " + tmp + " " + quotedPath + " && chmod " + mode + " " + quotedPath
                + " && test -s " + quotedPath;
        if (backend == Backend.SHIZUKU) {
            return runShizuku(finish, 15000);
        }
        return runRoot(finish, 15000);
    }

    private Result runRootWithStdin(String command, String stdin) {
        try {
            Process process = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
            return runProcess(process, stdin, 15000);
        } catch (Exception error) {
            return new Result(false, "su failed: " + error.getMessage(), -1);
        }
    }

    private Result runShizukuWithStdin(String command, String stdin) {
        try {
            Process process = newShizukuProcess("sh", "-c", "{ " + command + "\n} 2>&1");
            return runProcess(process, stdin, 15000);
        } catch (Throwable error) {
            return new Result(false, "Shizuku failed: " + error, -1);
        }
    }

    private static Result runProcess(Process process, String stdin, long timeoutMs) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<String> reader = executor.submit(() -> readAll(process.getInputStream()));
        try {
            if (stdin != null) {
                try (OutputStream out = process.getOutputStream()) {
                    out.write(stdin.getBytes(StandardCharsets.UTF_8));
                    out.flush();
                } catch (IOException ignored) {
                    // Process may exit before reading all input.
                }
            }
            boolean finished;
            try {
                finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                finished = false;
            }
            if (!finished) {
                process.destroy();
            }
            String raw;
            try {
                raw = reader.get(finished ? 1500 : 300, TimeUnit.MILLISECONDS);
            } catch (Exception error) {
                raw = "";
            }
            int exit = -1;
            if (finished) {
                try {
                    exit = process.exitValue();
                } catch (IllegalThreadStateException ignored) {
                    // Keep -1.
                }
            }
            executor.shutdownNow();
            return parseResult(raw, exit, finished);
        } catch (Exception error) {
            executor.shutdownNow();
            try {
                process.destroy();
            } catch (Exception ignored) {
            }
            return new Result(false, "Command failed: " + error.getMessage(), -1);
        }
    }

    private static String readAll(InputStream in) {
        try (InputStream stream = in) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = stream.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            return "";
        }
    }

    static Result parseResult(String raw, int processExit, boolean finished) {
        String text = raw == null ? "" : raw;
        int exit = processExit;
        int index = text.lastIndexOf(RC_MARK);
        if (index >= 0) {
            int end = text.indexOf(RC_END, index + RC_MARK.length());
            if (end > index) {
                String number = text.substring(index + RC_MARK.length(), end).trim();
                try {
                    exit = Integer.parseInt(number);
                } catch (NumberFormatException ignored) {
                    // Keep process exit code.
                }
                text = (text.substring(0, index) + text.substring(Math.min(text.length(), end + RC_END.length()))).trim();
            }
        }
        boolean ok = finished && exit == 0;
        return new Result(ok, text.trim(), exit);
    }

    public static String shellQuote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }
}
