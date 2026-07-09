package com.afterglowui.engine.core.geometry;

/**
 * Immutable axis-aligned rectangle in logical UI pixels. Used for absolute
 * bounds, clip rects and hit-testing. Origin is top-left; x/y is the
 * top-left corner.
 */
public final class Rect {
    public static final Rect EMPTY = new Rect(0f, 0f, 0f, 0f);

    public final float x;
    public final float y;
    public final float width;
    public final float height;

    public Rect(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public static Rect of(float x, float y, float width, float height) {
        return new Rect(x, y, width, height);
    }

    public static Rect fromBounds(float left, float top, float right, float bottom) {
        return new Rect(left, top, right - left, bottom - top);
    }

    public float left() { return x; }
    public float top() { return y; }
    public float right() { return x + width; }
    public float bottom() { return y + height; }

    public boolean contains(float px, float py) {
        return px >= x && px < x + width && py >= y && py < y + height;
    }

    public Rect translate(float dx, float dy) {
        return new Rect(x + dx, y + dy, width, height);
    }

    /** Intersection of two rects; returns EMPTY (zero-size) when disjoint. */
    public Rect intersect(Rect o) {
        float l = Math.max(left(), o.left());
        float t = Math.max(top(), o.top());
        float r = Math.min(right(), o.right());
        float b = Math.min(bottom(), o.bottom());
        if (r <= l || b <= t) {
            return EMPTY;
        }
        return fromBounds(l, t, r, b);
    }

    public boolean isEmpty() {
        return width <= 0f || height <= 0f;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Rect)) return false;
        Rect r = (Rect) o;
        return x == r.x && y == r.y && width == r.width && height == r.height;
    }

    @Override
    public int hashCode() {
        int h = Float.floatToIntBits(x);
        h = h * 31 + Float.floatToIntBits(y);
        h = h * 31 + Float.floatToIntBits(width);
        h = h * 31 + Float.floatToIntBits(height);
        return h;
    }

    @Override
    public String toString() {
        return "Rect(" + x + ", " + y + ", " + width + "x" + height + ")";
    }
}
