package com.afterglowui.engine.core.graphics;

/**
 * Backend-agnostic 2D drawing surface in logical UI pixels. The engine core
 * draws exclusively through this interface; the only concrete implementation
 * lives in the {@code impl} package and talks to OpenGL/Minecraft. Keeping the
 * core free of MC types is what makes the engine testable and portable.
 */
public interface Renderer {

    TransformStack transforms();

    ScissorStack scissor();

    /** Optional GPU post-effects (backdrop blur, etc.). */
    Effects effects();

    /** Filled axis-aligned rectangle in ARGB. */
    void fillRect(float x, float y, float width, float height, int argb);

    /** 1px-thin (logical) outline rectangle. */
    void strokeRect(float x, float y, float width, float height, int argb, float thickness);

    /** Straight line between two points. */
    void line(float x1, float y1, float x2, float y2, int argb, float thickness);

    /**
     * Draw a (sub)region of a texture. {@code sharpness} controls the pixel-art
     * anti-aliasing shader: null = plain bilinear, 0 = soft, 1 = crisp.
     */
    void texturedRect(Texture texture,
                      float x, float y, float width, float height,
                      float u0, float v0, float u1, float v1,
                      int tint, Float sharpness);

    /**
     * Draw a textured quad with <em>additive</em> blending (src*srcAlpha + dst),
     * so the sprite reads as emitted light over the background rather than a
     * translucent shape painted on top. Used for soft glows/blooms: a white
     * radial mask tinted by {@code tint} adds colored light that fades to
     * nothing where the mask alpha is 0 — no grey "lens" oval. Always bilinear
     * (no pixel-art sharpening), since glows are smooth gradients.
     */
    void texturedRectAdditive(Texture texture,
                              float x, float y, float width, float height,
                              float u0, float v0, float u1, float v1,
                              int tint);

    /** Measure text width in logical px for the given style. */
    float textWidth(CharSequence text, TextStyle style);

    /** Line height in logical px for the given style. */
    float textHeight(TextStyle style);

    /** Draw a single line of text with its top-left at (x, y). */
    void drawText(CharSequence text, float x, float y, TextStyle style);

    /**
     * Break {@code text} into lines that each fit within {@code maxWidth}
     * logical px for the given style, splitting on whitespace where possible and
     * hard-splitting words longer than the line. Returns one entry per line.
     */
    java.util.List<String> wrapText(CharSequence text, float maxWidth, TextStyle style);
}
