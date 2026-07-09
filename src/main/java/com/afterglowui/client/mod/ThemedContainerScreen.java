package com.afterglowui.client.mod;

import com.afterglowui.client.AfterglowUIAtlases;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.theme.ScreenTheme;
import com.afterglowui.engine.core.theme.ScreenThemeRegistry;
import com.afterglowui.engine.impl.image.RuntimeAtlas;
import com.afterglowui.engine.impl.mount.AfterglowContainerScreen;
import net.minecraft.inventory.Container;

/**
 * A container screen that knows its look only by a theme <em>id</em>. It resolves
 * the id through {@link ScreenThemeRegistry} to a {@link ScreenTheme}, and exposes
 * the resolved assets key / colors to subclasses — the AfterglowUI counterpart of
 * Luminous's {@code ThemedContainerScreen}.
 *
 * <p>The point of this layer: a concrete screen hardcodes a one-word theme id
 * (e.g. {@code "base"}); it never spells out a texture path. Re-skinning the
 * whole screen is a one-line id change, and the texture-path knowledge lives in
 * exactly one place ({@link ScreenTheme}).
 */
public abstract class ThemedContainerScreen extends AfterglowContainerScreen {

    private final String themeId;

    protected ThemedContainerScreen(Container container, String themeId) {
        super(container);
        this.themeId = themeId != null ? themeId : "base";
    }

    /** The raw theme id this screen was built with. */
    protected final String themeId() {
        return themeId;
    }

    /** Resolve the theme; never null (unknown ids fall back to the default). */
    protected final ScreenTheme getScreenTheme() {
        return ScreenThemeRegistry.get(themeId);
    }

    /** Atlas folder key for this theme ({@code container/<assetsKey>/...}). */
    protected final String assetsKey() {
        return getScreenTheme().assetsKey;
    }

    /** Title-banner glow tint for this theme. */
    protected final int glowColor() {
        return getScreenTheme().glowColor;
    }

    /** Extra inset inside the nine-slice frame for this theme. */
    protected final int borderPadding() {
        return getScreenTheme().borderPadding;
    }

    /**
     * The shared, runtime-packed UI atlas, or {@code null} if resources are not
     * ready yet. Building it is cached, so calling this per screen is cheap.
     */
    protected final Atlas atlas() {
        RuntimeAtlas ra = AfterglowUIAtlases.ui();
        return ra.isBuilt() ? ra.atlas() : null;
    }
}
