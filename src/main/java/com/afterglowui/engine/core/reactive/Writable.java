package com.afterglowui.engine.core.reactive;

/** A reactive source whose value can be replaced. */
public interface Writable<T> extends Readable<T> {
    void set(T value);

    /** Apply an in-place update function to the current value. */
    void update(Updater<T> updater);

    interface Updater<T> {
        T apply(T current);
    }
}
