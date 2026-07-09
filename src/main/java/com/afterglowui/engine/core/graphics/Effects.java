package com.afterglowui.engine.core.graphics;

/**
 * Optional GPU post-effects a backend may offer, kept separate from the core
 * drawing primitives so {@link Renderer} stays minimal. The headline effect is
 * widget-level backdrop blur ("frosted glass"): blur whatever has already been
 * drawn behind a rectangle, then the widget paints its translucent surface on
 * top.
 */
public interface Effects {
    /**
     * Blur the current framebuffer contents within the given logical-pixel
     * rectangle in place. {@code radius} is the blur strength in logical px;
     * {@code passes} controls quality (more passes = smoother). After this call
     * the region on screen is blurred and the caller draws its panel over it.
     */
    void backdropBlur(float x, float y, float width, float height, float radius, int passes);
}
