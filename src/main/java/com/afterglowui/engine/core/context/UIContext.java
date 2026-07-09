package com.afterglowui.engine.core.context;

/**
 * Per-tree shared context: the environment plus the invalidation entry points
 * a widget calls when reactive state changes its measurement, position, or
 * appearance. The mount layer supplies the implementation and coalesces these
 * flags into at most one measure/layout/draw pass per frame.
 */
public interface UIContext {
    Environment environment();

    /** Shared focus manager for keyboard focus / Tab navigation. */
    com.afterglowui.engine.core.focus.FocusManager focus();

    /** Shared modal controller for overlays/dialogs above the main tree. */
    com.afterglowui.engine.core.modal.ModalController modals();

    /** Shared cursor collector; a hovered widget requests its pointer shape here
     *  during draw, and the host applies the winner after the frame. */
    com.afterglowui.engine.core.cursor.CursorManager cursors();

    /** Request a remeasure of the whole tree before the next frame. */
    void requestMeasure();

    /** Request a relayout (sizes unchanged, positions may move). */
    void requestLayout();

    /** Request a redraw (geometry unchanged). */
    void requestRedraw();

    /** Current mouse position in logical UI pixels. */
    float mouseX();
    float mouseY();
}
