package com.afterglowui.engine.core.reactive;

/**
 * A reactive dependency node. Computed values and effects register themselves
 * as observers; mutating a source notifies its observers. This is the unit the
 * {@link Tracker} collects when a reactive read happens inside a tracked scope.
 */
public interface ReactiveNode {
    /** Subscribe an observer; the returned subscription removes it. */
    Subscription observe(Observer observer);

    /** Called by the runtime when this node becomes stale. */
    interface Observer {
        void onChanged();
    }
}
