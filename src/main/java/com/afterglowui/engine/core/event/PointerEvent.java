package com.afterglowui.engine.core.event;

/**
 * A pointer (mouse) event in logical UI pixels. Position is absolute in the
 * tree's coordinate space; widgets hit-test it against their absolute bounds.
 */
public final class PointerEvent extends Event {
    public enum Type { DOWN, UP, MOVE, DRAG, SCROLL }

    public final Type type;
    public final float x;
    public final float y;
    /** Mouse button (0=left,1=right,2=middle); -1 for MOVE/SCROLL. */
    public final int button;
    /** Scroll delta in notches; 0 unless type == SCROLL. */
    public final float scroll;

    public PointerEvent(Type type, float x, float y, int button, float scroll) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.button = button;
        this.scroll = scroll;
    }

    public static PointerEvent down(float x, float y, int button) {
        return new PointerEvent(Type.DOWN, x, y, button, 0f);
    }

    public static PointerEvent up(float x, float y, int button) {
        return new PointerEvent(Type.UP, x, y, button, 0f);
    }

    public static PointerEvent move(float x, float y) {
        return new PointerEvent(Type.MOVE, x, y, -1, 0f);
    }

    public static PointerEvent drag(float x, float y, int button) {
        return new PointerEvent(Type.DRAG, x, y, button, 0f);
    }

    public static PointerEvent scroll(float x, float y, float notches) {
        return new PointerEvent(Type.SCROLL, x, y, -1, notches);
    }
}
