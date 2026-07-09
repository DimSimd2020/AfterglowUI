package com.afterglowui.engine.core.layout;

/**
 * Main-axis distribution of children in a Column/Row, mirroring CSS
 * justify-content plus a fixed spacing variant. Resolves to a leading offset
 * and a between-children gap given the free space and child count.
 */
public abstract class Arrangement {

    /** Leading offset before the first child. */
    public abstract float leading(float freeSpace, int count);

    /** Gap inserted between adjacent children (added on top of any base gap). */
    public abstract float between(float freeSpace, int count);

    public static Arrangement start()        { return START; }
    public static Arrangement end()          { return END; }
    public static Arrangement center()       { return CENTER; }
    public static Arrangement spaceBetween() { return SPACE_BETWEEN; }
    public static Arrangement spaceAround()  { return SPACE_AROUND; }
    public static Arrangement spaceEvenly()  { return SPACE_EVENLY; }

    /** Fixed gap between children, packed at the start. */
    public static Arrangement spacedBy(float gap) {
        return new SpacedBy(gap);
    }

    private static final Arrangement START = new Arrangement() {
        @Override public float leading(float free, int n) { return 0f; }
        @Override public float between(float free, int n) { return 0f; }
    };

    private static final Arrangement END = new Arrangement() {
        @Override public float leading(float free, int n) { return free; }
        @Override public float between(float free, int n) { return 0f; }
    };

    private static final Arrangement CENTER = new Arrangement() {
        @Override public float leading(float free, int n) { return free * 0.5f; }
        @Override public float between(float free, int n) { return 0f; }
    };

    private static final Arrangement SPACE_BETWEEN = new Arrangement() {
        @Override public float leading(float free, int n) { return 0f; }
        @Override public float between(float free, int n) { return n > 1 ? free / (n - 1) : 0f; }
    };

    private static final Arrangement SPACE_AROUND = new Arrangement() {
        @Override public float leading(float free, int n) { return n > 0 ? free / (n * 2) : 0f; }
        @Override public float between(float free, int n) { return n > 0 ? free / n : 0f; }
    };

    private static final Arrangement SPACE_EVENLY = new Arrangement() {
        @Override public float leading(float free, int n) { return free / (n + 1); }
        @Override public float between(float free, int n) { return free / (n + 1); }
    };

    public static final class SpacedBy extends Arrangement {
        public final float gap;
        SpacedBy(float gap) { this.gap = gap; }
        @Override public float leading(float free, int n) { return 0f; }
        @Override public float between(float free, int n) { return gap; }
    }
}
