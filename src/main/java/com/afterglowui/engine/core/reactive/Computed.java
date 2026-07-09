package com.afterglowui.engine.core.reactive;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A lazily-evaluated derived value. Recomputes only when read after one of its
 * dependencies changed (dirty flag + cached value). Dependencies are collected
 * automatically on each recompute and re-subscribed, so the dependency set can
 * change between runs (dynamic dependencies).
 *
 * @param <T> derived value type
 */
public final class Computed<T> implements Readable<T> {
    private final Compute<T> body;

    private T cached;
    private boolean dirty = true;

    private final List<ReactiveNode.Observer> observers = new ArrayList<ReactiveNode.Observer>(2);
    private final List<Subscription> depSubs = new ArrayList<Subscription>(4);

    private final ReactiveNode.Observer onDepChanged = new ReactiveNode.Observer() {
        @Override public void onChanged() {
            markDirty();
        }
    };

    public Computed(Compute<T> body) {
        this.body = body;
    }

    public static <T> Computed<T> of(Compute<T> body) {
        return new Computed<T>(body);
    }

    @Override
    public T get() {
        Tracker.track(this);
        if (dirty) {
            recompute();
        }
        return cached;
    }

    @Override
    public T peek() {
        if (dirty) {
            recompute();
        }
        return cached;
    }

    private void recompute() {
        // Drop stale subscriptions, collect a fresh dependency set.
        clearDeps();
        Tracker.begin();
        Tracker.enterRun();
        try {
            cached = body.get();
        } finally {
            Tracker.exitRun();
            Set<ReactiveNode> deps = Tracker.end();
            for (ReactiveNode dep : deps) {
                depSubs.add(dep.observe(onDepChanged));
            }
        }
        dirty = false;
    }

    private void markDirty() {
        if (dirty) return;
        dirty = true;
        if (!observers.isEmpty()) {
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

    private void clearDeps() {
        for (Subscription s : depSubs) {
            s.dispose();
        }
        depSubs.clear();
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
}
