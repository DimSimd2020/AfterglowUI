package com.afterglowui.engine.core.graphics;

import com.afterglowui.engine.core.geometry.Rect;

/**
 * Stack of nested clip rectangles. Pushing intersects with the current clip
 * (so children can only shrink the visible area). The backend applies the
 * top-of-stack rect as a GL scissor box. {@link Scope} lets callers use
 * try-with-resources for balanced push/pop.
 */
public interface ScissorStack {
    Scope push(Rect clip);

    /** Current effective clip, or null when nothing is clipped. */
    Rect current();

    interface Scope extends AutoCloseable {
        @Override void close();
    }
}
