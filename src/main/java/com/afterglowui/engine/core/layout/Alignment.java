package com.afterglowui.engine.core.layout;

/**
 * 2D alignment of a child within a larger box. Expressed as normalized biases
 * on each axis (0 = start/left/top, 0.5 = center, 1 = end/right/bottom), which
 * makes computing the offset a single multiply.
 */
public final class Alignment {
    public final float biasX;
    public final float biasY;

    public Alignment(float biasX, float biasY) {
        this.biasX = biasX;
        this.biasY = biasY;
    }

    public static final Alignment TOP_LEFT      = new Alignment(0f,   0f);
    public static final Alignment TOP_CENTER     = new Alignment(0.5f, 0f);
    public static final Alignment TOP_RIGHT      = new Alignment(1f,   0f);
    public static final Alignment CENTER_LEFT     = new Alignment(0f,   0.5f);
    public static final Alignment CENTER          = new Alignment(0.5f, 0.5f);
    public static final Alignment CENTER_RIGHT     = new Alignment(1f,   0.5f);
    public static final Alignment BOTTOM_LEFT      = new Alignment(0f,   1f);
    public static final Alignment BOTTOM_CENTER    = new Alignment(0.5f, 1f);
    public static final Alignment BOTTOM_RIGHT     = new Alignment(1f,   1f);

    /** X offset to place a child of {@code childW} inside {@code availW}. */
    public float offsetX(float availW, float childW) {
        return (availW - childW) * biasX;
    }

    /** Y offset to place a child of {@code childH} inside {@code availH}. */
    public float offsetY(float availH, float childH) {
        return (availH - childH) * biasY;
    }
}
