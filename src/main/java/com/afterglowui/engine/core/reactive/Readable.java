package com.afterglowui.engine.core.reactive;

/**
 * A read-only reactive source of {@code T}. Reading via {@link #get()} inside a
 * tracked scope (computed/effect) registers a dependency automatically.
 */
public interface Readable<T> extends ReactiveNode {
    T get();

    /** Read the current value WITHOUT registering a dependency. */
    T peek();
}
