package dev.rgdock;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure policy shared by the app and its shell helper. */
public final class SafetyPolicy {
    public static final long PREVIEW_MS = 5000;
    public static final int MIN_EDGE = 480, MAX_EDGE = 3840;
    public static final long MAX_PIXELS = 3840L * 2160;
    private SafetyPolicy() {}
    public static void validate(int width, int height) {
        if (width < MIN_EDGE || height < MIN_EDGE || width > MAX_EDGE || height > MAX_EDGE
                || (long) width * height > MAX_PIXELS)
            throw new IllegalArgumentException("Use 480–3840 pixels per side, up to 3840 × 2160 pixels total.");
        double ratio = (double) width / height;
        if (ratio < 0.4 || ratio > 2.5)
            throw new IllegalArgumentException("Choose an aspect ratio between 2:5 and 5:2.");
    }
    public static String overrideFrom(String output) {
        Matcher m = Pattern.compile("Override size:\\s*(\\d+x\\d+)").matcher(output);
        return m.find() ? m.group(1) : "reset";
    }
    public static String effectiveFrom(String output) {
        String override = overrideFrom(output);
        if (!override.equals("reset")) return override;
        Matcher m = Pattern.compile("Physical size:\\s*(\\d+x\\d+)").matcher(output);
        if (!m.find()) throw new IllegalArgumentException("Cannot read current Android resolution.");
        return m.group(1);
    }
    public static boolean applied(String requested, String output) {
        validateOverride(requested);
        return requested.equals("reset") ? overrideFrom(output).equals("reset") : effectiveFrom(output).equals(requested);
    }
    public static boolean expired(long now, long deadline) { return now >= deadline; }
    public static void validateOverride(String value) {
        if (value.equals("reset")) return;
        if (!value.matches("[0-9]{3,4}x[0-9]{3,4}")) throw new IllegalArgumentException("Invalid stored size");
        // A user's pre-existing size must be restored even if outside our selectable limits.
    }
}
