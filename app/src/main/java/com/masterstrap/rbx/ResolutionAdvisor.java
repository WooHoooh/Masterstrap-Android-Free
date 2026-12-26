package com.masterstrap.rbx;

/** Pure validation helpers for custom display resolutions. */
public final class ResolutionAdvisor {

    public static final int MIN_WIDTH = 320;
    public static final int MIN_HEIGHT = 240;
    public static final int MAX_WIDTH = 4096;
    public static final int MAX_HEIGHT = 4096;
    public static final long MAX_PIXELS = 12_000_000L;
    public static final double MAX_ASPECT_DIFFERENCE = 0.20;

    private ResolutionAdvisor() {
    }

    public static final class Check {
        public final boolean ok;
        public final int width;
        public final int height;
        public final String error;
        public final boolean aspectWarning;
        public final String warning;

        Check(boolean ok, int width, int height, String error, boolean aspectWarning, String warning) {
            this.ok = ok;
            this.width = width;
            this.height = height;
            this.error = error;
            this.aspectWarning = aspectWarning;
            this.warning = warning;
        }
    }

    /**
     * Validates a requested width/height against the device's native size.
     * Aspect warnings do not block the change - the caller asks the user to confirm.
     */
    public static Check check(String widthText, String heightText, int nativeWidth, int nativeHeight) {
        int width;
        int height;
        try {
            width = Integer.parseInt(widthText == null ? "" : widthText.trim());
            height = Integer.parseInt(heightText == null ? "" : heightText.trim());
        } catch (NumberFormatException error) {
            return fail("Enter a width and a height as numbers.");
        }
        if (width < MIN_WIDTH || width > MAX_WIDTH) {
            return fail("Width must be between " + MIN_WIDTH + " and " + MAX_WIDTH + " pixels.");
        }
        if (height < MIN_HEIGHT || height > MAX_HEIGHT) {
            return fail("Height must be between " + MIN_HEIGHT + " and " + MAX_HEIGHT + " pixels.");
        }
        if ((long) width * height > MAX_PIXELS) {
            return fail("That resolution has too many pixels (limit " + MAX_PIXELS + ").");
        }
        String warning = null;
        if (nativeWidth > 0 && nativeHeight > 0) {
            double nativeShape = (double) Math.min(nativeWidth, nativeHeight) / Math.max(nativeWidth, nativeHeight);
            double wantedShape = (double) Math.min(width, height) / Math.max(width, height);
            double diff = Math.abs(wantedShape - nativeShape) / nativeShape;
            if (diff > MAX_ASPECT_DIFFERENCE) {
                warning = width + " × " + height + " (" + aspect(width, height) + ")";
            }
        }
        return new Check(true, width, height, null, warning != null, warning);
    }

    public static Check check(int width, int height, int nativeWidth, int nativeHeight) {
        return check(String.valueOf(width), String.valueOf(height), nativeWidth, nativeHeight);
    }

    private static Check fail(String error) {
        return new Check(false, 0, 0, error, false, null);
    }

    public static int gcd(int a, int b) {
        a = Math.abs(a);
        b = Math.abs(b);
        while (b != 0) {
            int t = a % b;
            a = b;
            b = t;
        }
        return a == 0 ? 1 : a;
    }

    /** Human readable aspect ratio, e.g. 2400x1080 -> "20:9". */
    public static String aspect(int width, int height) {
        if (width <= 0 || height <= 0) {
            return "?";
        }
        int g = gcd(width, height);
        return (width / g) + ":" + (height / g);
    }

    /** Formats "1080 × 2400 (9:20)". */
    public static String describe(int width, int height) {
        return width + " × " + height + " (" + aspect(width, height) + ")";
    }
}
