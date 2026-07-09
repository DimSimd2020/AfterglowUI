package com.afterglowui.engine.core.context;

import com.afterglowui.engine.core.geometry.Rect;
import com.afterglowui.engine.core.graphics.Renderer;

/**
 * Immutable context for the draw phase. Carries the renderer, the current clip
 * rect, an inherited opacity multiplier, and the pixel-art sharpness hint that
 * flows down to textured draws. Derive children with the {@code with*} methods.
 */
public final class DrawContext {
    private final UIContext ui;
    private final Renderer renderer;
    private final Rect clip;
    private final float opacity;
    private final Float sharpness;

    public DrawContext(UIContext ui, Renderer renderer, Rect clip, float opacity, Float sharpness) {
        this.ui = ui;
        this.renderer = renderer;
        this.clip = clip;
        this.opacity = opacity;
        this.sharpness = sharpness;
    }

    public UIContext ui() { return ui; }

    public Renderer renderer() { return renderer; }

    public Rect clip() { return clip; }

    /** Inherited opacity multiplier, 0..1. */
    public float opacity() { return opacity; }

    /** Pixel-art AA hint for textured draws; null = plain bilinear. */
    public Float sharpness() { return sharpness; }

    public DrawContext withClip(Rect c) {
        return new DrawContext(ui, renderer, c, opacity, sharpness);
    }

    /** Multiply (compose) the inherited opacity by an additional factor. */
    public DrawContext withOpacity(float factor) {
        float f = factor < 0f ? 0f : (factor > 1f ? 1f : factor);
        return new DrawContext(ui, renderer, clip, opacity * f, sharpness);
    }

    public DrawContext withSharpness(Float s) {
        return new DrawContext(ui, renderer, clip, opacity, s);
    }
}
