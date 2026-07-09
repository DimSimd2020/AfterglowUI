package com.afterglowui.engine.core.geometry;

/**
 * A declarative size request resolved against an available extent during the
 * measure phase. Mirrors CSS-ish sizing: fixed px, percentage of available,
 * fill all available, or wrap the content's natural size.
 */
public abstract class Measure {

    /** Resolve this request against the available extent on one axis.
     *  {@code natural} is the content's own measured size on that axis.
     *  Returns {@code Float.NaN} for {@link #wrapContent()} to signal
     *  "use natural size" to the caller. */
    public abstract float resolve(float available, float natural);

    public static Measure px(float value) {
        return new Px(value);
    }

    public static Measure percent(float fraction) {
        return new Percent(fraction);
    }

    public static Measure fill() {
        return FILL;
    }

    public static Measure wrapContent() {
        return WRAP;
    }

    private static final Measure FILL = new Measure() {
        @Override public float resolve(float available, float natural) {
            return (Float.isInfinite(available) || Float.isNaN(available)) ? natural : available;
        }
        @Override public String toString() { return "Measure.Fill"; }
    };

    private static final Measure WRAP = new Measure() {
        @Override public float resolve(float available, float natural) {
            return natural;
        }
        @Override public String toString() { return "Measure.WrapContent"; }
    };

    public static final class Px extends Measure {
        public final float value;
        Px(float value) { this.value = value; }
        @Override public float resolve(float available, float natural) { return value; }
        @Override public boolean equals(Object o) {
            return o instanceof Px && ((Px) o).value == value;
        }
        @Override public int hashCode() { return Float.floatToIntBits(value); }
        @Override public String toString() { return "Measure.Px(" + value + ")"; }
    }

    public static final class Percent extends Measure {
        public final float fraction;
        Percent(float fraction) { this.fraction = fraction; }
        @Override public float resolve(float available, float natural) {
            return (Float.isInfinite(available) || Float.isNaN(available)) ? natural : available * fraction;
        }
        @Override public boolean equals(Object o) {
            return o instanceof Percent && ((Percent) o).fraction == fraction;
        }
        @Override public int hashCode() { return Float.floatToIntBits(fraction); }
        @Override public String toString() { return "Measure.Percent(" + fraction + ")"; }
    }
}
