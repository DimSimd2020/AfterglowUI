package com.afterglowui.engine.core.theme;

/**
 * An immutable visual theme for a container screen — the AfterglowUI equivalent of
 * Luminous's {@code ScreenTheme}. A screen never names a texture path: it names
 * a theme {@link #id}, the {@link ScreenThemeRegistry} resolves it to this
 * value, and the {@link #assetsKey} maps onto the atlas region prefix
 * {@code container/<assetsKey>/...} (frame + title sprites). Swapping a screen's
 * look is therefore a one-line theme-id change.
 *
 * <ul>
 *   <li>{@link #assetsKey} — atlas folder under {@code container/} that holds
 *       {@code frame/{corner,horizontal,vertical}} and {@code title/tag}.</li>
 *   <li>{@link #glowColor} — ARGB tint for the title glow banner behind the
 *       header (replaces Luminous's per-theme colorReactive).</li>
 *   <li>{@link #borderPadding} — extra inset (logical px) added inside the
 *       nine-slice frame, on top of the corner-sprite border thickness.</li>
 *   <li>{@link #displayName} — human label, for theme pickers / debug.</li>
 * </ul>
 */
public final class ScreenTheme {
    public final String id;
    public final String assetsKey;
    public final int glowColor;
    public final int borderPadding;
    public final String displayName;

    public ScreenTheme(String id, String assetsKey, int glowColor,
                       int borderPadding, String displayName) {
        this.id = id;
        this.assetsKey = assetsKey;
        this.glowColor = glowColor;
        this.borderPadding = borderPadding;
        this.displayName = displayName;
    }

    /** Atlas region key of this theme's nine-slice corner sprite. */
    public String frameCornerRegion()     { return "container/" + assetsKey + "/frame/corner"; }
    public String frameHorizontalRegion() { return "container/" + assetsKey + "/frame/horizontal"; }
    public String frameVerticalRegion()   { return "container/" + assetsKey + "/frame/vertical"; }

    /** Atlas region key of this theme's title banner ("tag") sprite. */
    public String titleTagRegion() { return "container/" + assetsKey + "/title/tag"; }

    @Override
    public String toString() {
        return "ScreenTheme(" + id + " -> " + assetsKey + ")";
    }
}
