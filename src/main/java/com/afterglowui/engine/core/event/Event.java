package com.afterglowui.engine.core.event;

/**
 * Base UI event. Travels down the widget tree (parent → children, topmost
 * child first). A handler calls {@link #stopPropagation()} to halt traversal
 * and {@link #consume()} to mark the event handled (so the host won't also act
 * on it). Mutable by design — one instance is dispatched through the tree.
 */
public abstract class Event {
    private boolean propagationStopped = false;
    private boolean consumed = false;

    public void stopPropagation() { this.propagationStopped = true; }
    public boolean isPropagationStopped() { return propagationStopped; }

    public void consume() { this.consumed = true; }
    public boolean isConsumed() { return consumed; }
}
