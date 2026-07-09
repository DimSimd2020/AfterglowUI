package com.afterglowui.engine.core.graphics;

/**
 * Packed ARGB color helpers. Colors are plain {@code int}s in 0xAARRGGBB form
 * (the format Minecraft's font/GL paths expect), so there is no allocation per
 * color. This class is a namespace of static operations, not an instance type.
 */
public final class Color {
    private Color() { }

    public static final int TRANSPARENT = 0x00000000;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int BLACK = 0xFF000000;

    public static int argb(int a, int r, int g, int b) {
        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static int rgb(int r, int g, int b) {
        return argb(255, r, g, b);
    }

    /** Build from normalized 0..1 floats. */
    public static int of(float r, float g, float b, float a) {
        return argb(
            Math.round(clamp01(a) * 255f),
            Math.round(clamp01(r) * 255f),
            Math.round(clamp01(g) * 255f),
            Math.round(clamp01(b) * 255f));
    }

    public static int alpha(int color) { return (color >>> 24) & 0xFF; }
    public static int red(int color)   { return (color >> 16) & 0xFF; }
    public static int green(int color) { return (color >> 8) & 0xFF; }
    public static int blue(int color)  { return color & 0xFF; }

    public static float alphaF(int color) { return alpha(color) / 255f; }
    public static float redF(int color)   { return red(color) / 255f; }
    public static float greenF(int color) { return green(color) / 255f; }
    public static float blueF(int color)  { return blue(color) / 255f; }

    /** Replace the alpha channel (0..255). */
    public static int withAlpha(int color, int a) {
        return (color & 0x00FFFFFF) | ((a & 0xFF) << 24);
    }

    /** Scale the existing alpha by {@code factor} (0..1). */
    public static int multiplyAlpha(int color, float factor) {
        int a = Math.round(alpha(color) * clamp01(factor));
        return withAlpha(color, a);
    }

    /** Linear interpolation between two ARGB colors. */
    public static int lerp(int from, int to, float t) {
        float it = 1f - t;
        return argb(
            Math.round(alpha(from) * it + alpha(to) * t),
            Math.round(red(from) * it + red(to) * t),
            Math.round(green(from) * it + green(to) * t),
            Math.round(blue(from) * it + blue(to) * t));
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
