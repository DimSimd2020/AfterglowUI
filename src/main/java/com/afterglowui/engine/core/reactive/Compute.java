package com.afterglowui.engine.core.reactive;

/** Side-effect-free value producer for {@link Computed}. */
public interface Compute<T> {
    T get();
}
