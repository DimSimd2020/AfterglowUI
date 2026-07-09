package com.scryui.client.mod;

import com.scryui.client.ScryUIAtlases;
import com.scryui.engine.core.image.Atlas;
import com.scryui.engine.core.theme.ScreenTheme;
import com.scryui.engine.core.theme.ScreenThemeRegistry;
import com.scryui.engine.impl.image.RuntimeAtlas;
import com.scryui.engine.impl.mount.ScryContainerScreen;
import net.minecraft.inventory.Container;

/**
 * A container screen that knows its look only by a theme <em>id</em>. It resolves
 * the id through {@link ScreenThemeRegistry} to a {@link ScreenTheme}, and exposes
 * the resolved assets key / colors to subclasses — the ScryUI counterpart of
 * Luminous's {@code ThemedContainerScreen}.
 *
 * <p>The point of this layer: a concrete screen hardcodes a one-word theme id
 * (e.g. {@code "base"}); it never spells out a texture path. Re-skinning the
 * whole screen is a one-line id change, and the texture-path knowledge lives in
 * exactly one place ({@link ScreenTheme}).
 */
public abstract class ThemedContainerScreen extends ScryContainerScreen {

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
        RuntimeAtlas ra = ScryUIAtlases.ui();
        return ra.isBuilt() ? ra.atlas() : null;
    }
}
