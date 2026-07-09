package com.afterglowui.engine.core.reactive.collections;

/** Receives fine-grained list deltas. Registered via {@link ReactiveList#observeChanges}. */
public interface ListObserver<T> {
    void onChange(ListChange<T> change);
}
