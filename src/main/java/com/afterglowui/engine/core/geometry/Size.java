package com.afterglowui.engine.core.geometry;

/**
 * Immutable measured size in logical UI pixels. Produced by a widget's measure
 * phase and consumed by its parent's layout phase.
 */
public final class Size {
    public static final Size ZERO = new Size(0f, 0f);

    public final float width;
    public final float height;

    public Size(float width, float height) {
        this.width = width;
        this.height = height;
    }

    public static Size of(float width, float height) {
        return new Size(width, height);
    }

    public Size withWidth(float w) {
        return new Size(w, this.height);
    }

    public Size withHeight(float h) {
        return new Size(this.width, h);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Size)) return false;
        Size other = (Size) o;
        return width == other.width && height == other.height;
    }

    @Override
    public int hashCode() {
        return Float.floatToIntBits(width) * 31 + Float.floatToIntBits(height);
    }

    @Override
    public String toString() {
        return "Size(" + width + ", " + height + ")";
    }
}
