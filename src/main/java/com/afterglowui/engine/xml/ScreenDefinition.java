package com.afterglowui.engine.xml;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.graphics.Color;

/**
 * Parsed result of a screen XML file: the panel size, the backdrop (blur + pink
 * glow) parameters, and the built root {@link Widget} tree ready to mount. The
 * in-game host reads these fields to render the screen the editor produced.
 */
public final class ScreenDefinition {
    public final int width;
    public final int height;

    public final float backdropBlur;     // 0 = none
    public final int glowColor;          // ARGB
    public final float glowAlpha;        // 0..1

    public final Widget root;            // built panel tree

    public ScreenDefinition(int width, int height,
                            float backdropBlur, int glowColor, float glowAlpha,
                            Widget root) {
        this.width = width;
        this.height = height;
        this.backdropBlur = backdropBlur;
        this.glowColor = glowColor;
        this.glowAlpha = glowAlpha;
        this.root = root;
    }

    public boolean hasBackdrop() {
        return backdropBlur > 0f || glowAlpha > 0f;
    }

    public static ScreenDefinition empty() {
        return new ScreenDefinition(0, 0, 0f, Color.TRANSPARENT, 0f, null);
    }
}
