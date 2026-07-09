package com.afterglowui.engine.core.geometry;

/**
 * Immutable position in logical UI pixels, in the coordinate space of the
 * widget's parent (top-left origin). Assigned during the layout phase.
 */
public final class Position {
    public static final Position ZERO = new Position(0f, 0f);

    public final float x;
    public final float y;

    public Position(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public static Position of(float x, float y) {
        return new Position(x, y);
    }

    public Position translate(float dx, float dy) {
        return new Position(this.x + dx, this.y + dy);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Position)) return false;
        Position other = (Position) o;
        return x == other.x && y == other.y;
    }

    @Override
    public int hashCode() {
        return Float.floatToIntBits(x) * 31 + Float.floatToIntBits(y);
    }

    @Override
    public String toString() {
        return "Position(" + x + ", " + y + ")";
    }
}
