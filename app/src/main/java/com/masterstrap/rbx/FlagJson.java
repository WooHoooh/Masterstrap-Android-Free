package com.masterstrap.rbx;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * JSON helpers for Roblox FastFlags (ClientAppSettings.json).
 *
 * <p>FastFlags are a flat object with scalar values. Keys use letters, digits and underscores.
 * Values are kept as Boolean, Number or String so the file stays close to what the user wrote.
 * Flag values are stringly typed inside Roblox, so preset helpers compare values in a
 * normalized form ("True" == true, "1" == 1).</p>
 */
public final class FlagJson {

    private static final Pattern VALID_KEY = Pattern.compile("[A-Za-z0-9_]+");

    private FlagJson() {
    }

    public static final class ParseResult {
        public final LinkedHashMap<String, Object> flags;
        public final int skipped;

        public ParseResult(LinkedHashMap<String, Object> flags, int skipped) {
            this.flags = flags;
            this.skipped = skipped;
        }
    }

    public static boolean isValidKey(String key) {
        return key != null && key.length() > 0 && key.length() <= 200 && VALID_KEY.matcher(key).matches();
    }

    /** Parses a JSON object of flags. Throws IllegalArgumentException for invalid input. */
    public static ParseResult parseObject(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Empty JSON");
        }
        String text = raw.trim();
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1).trim();
        }
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Empty JSON");
        }
        final Object value;
        try {
            JSONTokener tokener = new JSONTokener(text);
            value = tokener.nextValue();
            if (tokener.nextClean() != 0) {
                throw new IllegalArgumentException("Unexpected text after the JSON object");
            }
        } catch (JSONException error) {
            throw new IllegalArgumentException(error.getMessage() == null ? "Invalid JSON" : error.getMessage());
        }
        if (!(value instanceof JSONObject)) {
            throw new IllegalArgumentException("Top-level value must be a JSON object");
        }
        return parseJsonObject((JSONObject) value);
    }

    public static ParseResult parseJsonObject(JSONObject object) {
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();
        int skipped = 0;
        java.util.Iterator<String> keys = object.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object value = object.opt(key);
            if (!isValidKey(key) || !isScalar(value)) {
                skipped++;
                continue;
            }
            out.put(key, value);
        }
        return new ParseResult(out, skipped);
    }

    private static boolean isScalar(Object value) {
        return value instanceof Boolean || value instanceof Number || value instanceof String;
    }

    /**
     * Parses one user-entered flag value.
     * Accepts true/false, numbers, quoted JSON strings and plain text.
     */
    public static Object parseValue(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Empty value");
        }
        String text = raw.trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Empty value");
        }
        if (text.startsWith("{") || text.startsWith("[")) {
            throw new IllegalArgumentException("Only true/false, numbers or text values are supported");
        }
        try {
            JSONTokener tokener = new JSONTokener(text);
            Object value = tokener.nextValue();
            if (isScalar(value) && tokener.nextClean() == 0) {
                return value;
            }
        } catch (JSONException ignored) {
            // Fall through: treat as plain text.
        }
        return text;
    }

    /** Canonical form used to compare flag values ("True" and true are equal). */
    public static String canonical(Object value) {
        if (value == null || value == JSONObject.NULL) {
            return "";
        }
        if (value instanceof Boolean) {
            return ((Boolean) value) ? "true" : "false";
        }
        if (value instanceof Number) {
            return canonicalNumber((Number) value);
        }
        String s = String.valueOf(value).trim();
        if ("true".equalsIgnoreCase(s)) {
            return "true";
        }
        if ("false".equalsIgnoreCase(s)) {
            return "false";
        }
        try {
            double d = Double.parseDouble(s);
            return canonicalNumber(d);
        } catch (NumberFormatException ignored) {
            return s;
        }
    }

    private static String canonicalNumber(Number number) {
        double d = number.doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d)) {
            return String.valueOf(d);
        }
        if (d == Math.rint(d) && Math.abs(d) < 9.0e15) {
            return Long.toString((long) d);
        }
        String s = Double.toString(d);
        if (s.endsWith(".0")) {
            s = s.substring(0, s.length() - 2);
        }
        return s;
    }

    public static boolean valuesEqual(Object a, Object b) {
        return canonical(a).equals(canonical(b));
    }

    public static String displayValue(Object value) {
        if (value == null || value == JSONObject.NULL) {
            return "";
        }
        if (value instanceof String) {
            return (String) value;
        }
        return canonical(value);
    }

    /** Serializes flags to deterministic, sorted JSON. */
    public static String stringify(Map<String, Object> flags, boolean pretty) {
        List<String> keys = new ArrayList<>(flags.keySet());
        Collections.sort(keys, String.CASE_INSENSITIVE_ORDER);
        StringBuilder sb = new StringBuilder();
        if (!pretty) {
            sb.append('{');
        } else {
            sb.append("{\n");
        }
        int index = 0;
        for (String key : keys) {
            if (index > 0) {
                sb.append(pretty ? ",\n" : ",");
            }
            if (pretty) {
                sb.append("  ");
            }
            sb.append(JSONObject.quote(key)).append(pretty ? ": " : ":");
            sb.append(encodeValue(flags.get(key)));
            index++;
        }
        if (pretty) {
            if (index > 0) {
                sb.append('\n');
            }
            sb.append('}');
        } else {
            sb.append('}');
        }
        return sb.toString();
    }

    /**
     * Encodes a value for ClientAppSettings.json. Booleans are written as "True"/"False"
     * strings (the format the upstream Masterstrap Android documentation uses); numbers stay
     * numbers and strings stay strings.
     */
    public static String encodeValue(Object value) {
        if (value == null || value == JSONObject.NULL) {
            return "\"\"";
        }
        if (value instanceof Boolean) {
            return JSONObject.quote(((Boolean) value) ? "True" : "False");
        }
        if (value instanceof Number) {
            String n = canonicalNumber((Number) value);
            if ("NaN".equals(n) || "Infinity".equals(n) || "-Infinity".equals(n)) {
                return "\"0\"";
            }
            return n;
        }
        return JSONObject.quote(String.valueOf(value));
    }

    /** Leniently parses a single scalar value from imported JSON. */
    public static Object normalizeImported(Object value) {
        if (value instanceof Boolean) {
            return ((Boolean) value) ? "True" : "False";
        }
        return value;
    }
}
