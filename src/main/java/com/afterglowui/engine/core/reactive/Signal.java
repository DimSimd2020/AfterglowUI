package com.afterglowui.engine.core.reactive;

import java.util.ArrayList;
import java.util.List;

/**
 * The basic mutable reactive cell (a "signal"). Writing a value that differs
 * (by {@code equals}) from the current one marks observers stale and schedules
 * their recompute through {@link ReactiveScope} (so batched writes collapse).
 *
 * @param <T> value type
 */
public final class Signal<T> implements Writable<T> {
    private T value;
    private final List<ReactiveNode.Observer> observers = new ArrayList<ReactiveNode.Observer>(2);

    public Signal(T initial) {
        this.value = initial;
    }

    public static <T> Signal<T> of(T initial) {
        return new Signal<T>(initial);
    }

    @Override
    public T get() {
        Tracker.track(this);
        return value;
    }

    @Override
    public T peek() {
        return value;
    }

    @Override
    public void set(T next) {
        if (value == null ? next == null : value.equals(next)) {
            return; // no change, no notification
        }
        this.value = next;
        notifyObservers();
    }

    @Override
    public void update(Updater<T> updater) {
        set(updater.apply(value));
    }

    @Override
    public Subscription observe(final ReactiveNode.Observer observer) {
        observers.add(observer);
        return new Subscription() {
            @Override public void dispose() {
                observers.remove(observer);
            }
        };
    }

    private void notifyObservers() {
        if (observers.isEmpty()) return;
        // Snapshot: observers may re-subscribe/unsubscribe during notification.
        final List<ReactiveNode.Observer> snapshot = new ArrayList<ReactiveNode.Observer>(observers);
        ReactiveScope.schedule(new Runnable() {
            @Override public void run() {
                for (ReactiveNode.Observer o : snapshot) {
                    o.onChanged();
                }
            }
        });
    }
}
