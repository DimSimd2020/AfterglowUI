package com.afterglowui.engine.core.reactive;

/**
 * A non-reactive constant exposed through the {@link Readable} interface, so
 * APIs can accept "either a signal or a plain value" uniformly. Never notifies.
 */
public final class Constant<T> implements Readable<T> {
    private final T value;

    public Constant(T value) {
        this.value = value;
    }

    public static <T> Constant<T> of(T value) {
        return new Constant<T>(value);
    }

    @Override public T get() { return value; }

    @Override public T peek() { return value; }

    @Override
    public Subscription observe(ReactiveNode.Observer observer) {
        return Subscription.NONE; // constants never change
    }
}
