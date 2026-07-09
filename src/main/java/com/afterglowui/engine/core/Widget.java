package com.afterglowui.engine.core;

import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.LayoutContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.context.UIContext;
import com.afterglowui.engine.core.event.Event;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Rect;
import com.afterglowui.engine.core.geometry.Size;

/**
 * The fundamental UI node. Every visual element implements the three-phase
 * pipeline:
 *
 * <ol>
 *   <li>{@link #measure} — given parent {@link MeasureContext constraints},
 *       return the desired {@link Size}.</li>
 *   <li>{@link #layout} — given the assigned {@link LayoutContext position},
 *       place self and children.</li>
 *   <li>{@link #draw} — render within the {@link DrawContext}.</li>
 * </ol>
 *
 * Events are dispatched down the tree via {@link #dispatchEvent}; a node reacts
 * in {@link #handleEvent}.
 */
public interface Widget {

    /** Attach shared per-tree context (called once when mounted). */
    void attach(UIContext context);

    UIContext context();

    Widget parent();

    void setParent(Widget parent);

    Size measure(MeasureContext ctx);

    void layout(LayoutContext ctx);

    void draw(DrawContext ctx);

    /** Last measured size (valid after measure). */
    Size size();

    /** Assigned absolute position (valid after layout). */
    Position position();

    /** Absolute bounds = position + size. Used for hit-testing. */
    Rect bounds();

    /** Walk the event down this subtree (topmost child first). */
    void dispatchEvent(Event event);

    /** React to an event that reached this node. Default: ignore. */
    void handleEvent(Event event);

    /** Dispose this widget and release resources. Idempotent. */
    void dispose();

    /** Whether this widget has been disposed. */
    boolean isDisposed();
}
