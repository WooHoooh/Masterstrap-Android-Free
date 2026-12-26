package com.masterstrap.rbx;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Small file + logcat logger. Keeps the log file bounded. */
public final class AppLogger {

    private static final String TAG = "MasterstrapFree";
    private static final long MAX_LOG_BYTES = 256 * 1024;

    private final File logFile;

    public AppLogger(Context context) {
        this.logFile = new File(context.getApplicationContext().getFilesDir(), "masterstrap.log");
    }

    public void writeException(String tag, Throwable error) {
        Log.e(TAG, tag, error);
        StringWriter sw = new StringWriter();
        error.printStackTrace(new PrintWriter(sw));
        append(tag + ": " + sw);
    }

    public void write(String tag, String message) {
        Log.i(TAG, tag + ": " + message);
        append(tag + ": " + message);
    }

    private synchronized void append(String text) {
        try {
            if (logFile.length() > MAX_LOG_BYTES) {
                //noinspection ResultOfMethodCallIgnored
                logFile.delete();
            }
            String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
            byte[] bytes = (stamp + " " + text + "\n").getBytes(StandardCharsets.UTF_8);
            try (FileOutputStream out = new FileOutputStream(logFile, true)) {
                out.write(bytes);
            }
        } catch (Exception ignored) {
            // Logging must never crash the app.
        }
    }
}
