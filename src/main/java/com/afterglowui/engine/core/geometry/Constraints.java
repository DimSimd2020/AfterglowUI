package com.afterglowui.engine.core.geometry;

/**
 * Immutable layout constraints passed down the tree during the measure phase
 * (Compose-style). A widget must return a {@link Size} within these bounds.
 * Infinity on a max axis means "unbounded" (e.g. inside a scroll container).
 */
public final class Constraints {
    public final float minWidth;
    public final float maxWidth;
    public final float minHeight;
    public final float maxHeight;

    public Constraints(float minWidth, float maxWidth, float minHeight, float maxHeight) {
        this.minWidth = minWidth;
        this.maxWidth = maxWidth;
        this.minHeight = minHeight;
        this.maxHeight = maxHeight;
    }

    /** Loose constraints: anything from 0 up to the given size. */
    public static Constraints loose(float maxWidth, float maxHeight) {
        return new Constraints(0f, maxWidth, 0f, maxHeight);
    }

    /** Tight constraints: the widget is forced to exactly this size. */
    public static Constraints tight(float width, float height) {
        return new Constraints(width, width, height, height);
    }

    public static Constraints unbounded() {
        return new Constraints(0f, Float.POSITIVE_INFINITY, 0f, Float.POSITIVE_INFINITY);
    }

    public boolean hasBoundedWidth() {
        return !Float.isInfinite(maxWidth) && !Float.isNaN(maxWidth);
    }

    public boolean hasBoundedHeight() {
        return !Float.isInfinite(maxHeight) && !Float.isNaN(maxHeight);
    }

    public float constrainWidth(float w) {
        return clamp(w, minWidth, maxWidth);
    }

    public float constrainHeight(float h) {
        return clamp(h, minHeight, maxHeight);
    }

    public Size constrain(Size size) {
        return new Size(constrainWidth(size.width), constrainHeight(size.height));
    }

    /**
     * Shrinks the available space by the given insets, clamping at zero, and
     * loosens the minimums to zero. Used by padding/margin during measure.
     */
    public Constraints deflate(float horizontal, float vertical) {
        float mw = Math.max(0f, maxWidth - horizontal);
        float mh = Math.max(0f, maxHeight - vertical);
        return new Constraints(0f, mw, 0f, mh);
    }

    public Constraints copy(float minWidth, float maxWidth, float minHeight, float maxHeight) {
        return new Constraints(minWidth, maxWidth, minHeight, maxHeight);
    }

    /** Drops minimums to zero, keeping the same maximums. */
    public Constraints loosen() {
        return new Constraints(0f, maxWidth, 0f, maxHeight);
    }

    private static float clamp(float v, float lo, float hi) {
        if (v < lo) return lo;
        if (v > hi) return hi;
        return v;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Constraints)) return false;
        Constraints c = (Constraints) o;
        return minWidth == c.minWidth && maxWidth == c.maxWidth
                && minHeight == c.minHeight && maxHeight == c.maxHeight;
    }

    @Override
    public int hashCode() {
        int h = Float.floatToIntBits(minWidth);
        h = h * 31 + Float.floatToIntBits(maxWidth);
        h = h * 31 + Float.floatToIntBits(minHeight);
        h = h * 31 + Float.floatToIntBits(maxHeight);
        return h;
    }

    @Override
    public String toString() {
        return "Constraints(w=[" + minWidth + "," + maxWidth + "], h=[" + minHeight + "," + maxHeight + "])";
    }
}
