package com.afterglowui.engine.core.cursor;

/**
 * The pointer shape a widget wants while the mouse is over it. Kept backend-free
 * (no LWJGL here) — the mount layer maps each value to a native cursor. The set
 * mirrors the cursors the UI actually needs; {@link #DEFAULT} is the arrow.
 *
 * <p>Each value carries its own {@link #priority()} so {@code CursorManager} can
 * resolve overlapping requests WITHOUT a {@code switch} over the enum: a
 * {@code switch} on an enum makes javac emit a synthetic {@code $1} switch-map
 * class, which fails to load under the FML class loader
 * ({@code NoClassDefFoundError CursorManager$1} on hover). A field lookup needs
 * no extra class.
 */
public enum Cursor {
    DEFAULT(0),
    POINTER(2),   // clickable (hand)
    TEXT(1),      // editable text (I-beam)
    GRAB(3),      // draggable, not yet grabbed
    GRABBING(4);  // actively dragging

    private final int priority;

    Cursor(int priority) {
        this.priority = priority;
    }

    /** Resolution rank (low→high): DEFAULT < TEXT < POINTER < GRAB < GRABBING. */
    public int priority() {
        return priority;
    }
}
