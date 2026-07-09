package com.afterglowui.engine.core.graphics;

/**
 * Immutable text styling passed to the renderer. Kept minimal and value-like;
 * use the {@code with*} methods to derive variants. {@code scale} is relative
 * to the backend font's natural size (1.0 = native).
 *
 * <p>{@code font} names a bitmap font registered with the renderer (e.g.
 * {@code "nunito_bold"}); {@code null} means the vanilla Minecraft font. The
 * key maps onto the {@code ui_kit/fonts/<font>/} resource folder.
 */
public final class TextStyle {
    public static final TextStyle DEFAULT = new TextStyle(Color.WHITE, 1.0f, true, false, null);

    public final int color;
    public final float scale;
    public final boolean shadow;
    public final boolean centered;
    public final String font;

    public TextStyle(int color, float scale, boolean shadow, boolean centered) {
        this(color, scale, shadow, centered, null);
    }

    public TextStyle(int color, float scale, boolean shadow, boolean centered, String font) {
        this.color = color;
        this.scale = scale;
        this.shadow = shadow;
        this.centered = centered;
        this.font = font;
    }

    public TextStyle withColor(int c) {
        return new TextStyle(c, scale, shadow, centered, font);
    }

    public TextStyle withScale(float s) {
        return new TextStyle(color, s, shadow, centered, font);
    }

    public TextStyle withShadow(boolean s) {
        return new TextStyle(color, scale, s, centered, font);
    }

    public TextStyle withCentered(boolean c) {
        return new TextStyle(color, scale, shadow, c, font);
    }

    /** Derive a variant rendered with the named bitmap font (null = vanilla). */
    public TextStyle withFont(String f) {
        return new TextStyle(color, scale, shadow, centered, f);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TextStyle)) return false;
        TextStyle t = (TextStyle) o;
        return color == t.color && scale == t.scale && shadow == t.shadow && centered == t.centered
                && (font == null ? t.font == null : font.equals(t.font));
    }

    @Override
    public int hashCode() {
        int h = color;
        h = h * 31 + Float.floatToIntBits(scale);
        h = h * 31 + (shadow ? 1 : 0);
        h = h * 31 + (centered ? 1 : 0);
        h = h * 31 + (font != null ? font.hashCode() : 0);
        return h;
    }
}
