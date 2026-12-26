package com.masterstrap.rbx;

import android.os.Build;

/**
 * Guards the ARM64-only build.
 *
 * <p>The APK packages a tiny native library for arm64-v8a only. Android therefore refuses
 * to install the APK on 32-bit or non-ARM devices. At runtime we also verify both the
 * native library and {@link Build#SUPPORTED_ABIS}.</p>
 */
public final class NativeAbi {

    private static Boolean testOverride;

    private NativeAbi() {
    }

    static {
        try {
            System.loadLibrary("masterstrap_abi");
        } catch (Throwable ignored) {
            // Checked at runtime by isArm64OnlyBuild().
        }
    }

    /** Implemented in app/src/main/cpp/abi_guard.c (arm64-v8a only). */
    public static native String nativeAbi();

    /** Test hook for JVM/Robolectric tests. Never set in production code. */
    static void setTestOverride(Boolean value) {
        testOverride = value;
    }

    public static boolean isArm64OnlyBuild() {
        if (testOverride != null) {
            return testOverride;
        }
        String[] abis = Build.SUPPORTED_ABIS;
        if (abis == null || abis.length == 0 || !"arm64-v8a".equals(abis[0])) {
            return false;
        }
        boolean has64 = false;
        for (String abi : Build.SUPPORTED_64_BIT_ABIS) {
            if ("arm64-v8a".equals(abi)) {
                has64 = true;
                break;
            }
        }
        if (!has64) {
            return false;
        }
        try {
            return "arm64-v8a".equals(nativeAbi());
        } catch (Throwable error) {
            return false;
        }
    }

    public static String describeAbis() {
        String[] abis = Build.SUPPORTED_ABIS;
        return abis == null ? "unknown" : String.join(", ", abis);
    }
}
