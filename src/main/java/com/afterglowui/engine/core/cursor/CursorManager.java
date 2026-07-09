package com.afterglowui.engine.core.cursor;

/**
 * Collects the cursor a widget requests during a frame. Widgets call
 * {@link #request(Cursor)} from their draw pass when hovered; the highest-priority
 * request wins (so a clickable button inside a text field still shows the hand).
 * The host {@link #reset() resets} it at the start of each frame and reads
 * {@link #resolved()} afterwards to apply the native cursor.
 *
 * <p>Priority order (low→high): DEFAULT < TEXT < POINTER < GRAB < GRABBING. The
 * idea is that a more "actionable" intent overrides a passive one when shapes
 * overlap in the same frame.
 */
public final class CursorManager {
    private Cursor current = Cursor.DEFAULT;

    /** Clear to DEFAULT at the start of a frame, before draw requests come in. */
    public void reset() {
        current = Cursor.DEFAULT;
    }

    /** A hovered widget asks for a cursor; the higher priority is kept. */
    public void request(Cursor cursor) {
        if (cursor == null) return;
        if (cursor.priority() > current.priority()) {
            current = cursor;
        }
    }

    /** The winning cursor for this frame. */
    public Cursor resolved() {
        return current;
    }
}
