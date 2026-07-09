package com.afterglowui.engine.core.reactive.collections;

import com.afterglowui.engine.core.reactive.ReactiveNode;
import com.afterglowui.engine.core.reactive.ReactiveScope;
import com.afterglowui.engine.core.reactive.Subscription;
import com.afterglowui.engine.core.reactive.Tracker;

import java.util.ArrayList;
import java.util.List;

/**
 * An observable list with two notification channels:
 *
 * <ul>
 *   <li><b>Coarse</b>: it is a {@link ReactiveNode}, so reading {@link #size()}
 *       or {@link #get(int)} inside a computed/effect registers a dependency and
 *       any mutation re-runs that scope.</li>
 *   <li><b>Fine</b>: {@link #observeChanges} delivers {@link ListChange} deltas
 *       so a list view can patch only the affected rows instead of rebuilding
 *       everything.</li>
 * </ul>
 *
 * Mutations notify both channels; coarse notifications go through
 * {@link ReactiveScope} so batched edits coalesce.
 *
 * @param <T> element type
 */
public final class ReactiveList<T> implements ReactiveNode {
    private final List<T> items = new ArrayList<T>();
    private final List<ReactiveNode.Observer> coarse = new ArrayList<ReactiveNode.Observer>(2);
    private final List<ListObserver<T>> fine = new ArrayList<ListObserver<T>>(2);

    public ReactiveList() { }

    public ReactiveList(List<? extends T> initial) {
        items.addAll(initial);
    }

    // ---- Reads (tracked) ----

    public int size() {
        Tracker.track(this);
        return items.size();
    }

    public boolean isEmpty() {
        Tracker.track(this);
        return items.isEmpty();
    }

    public T get(int index) {
        Tracker.track(this);
        return items.get(index);
    }

    /** Snapshot copy of the current contents (tracked). */
    public List<T> snapshot() {
        Tracker.track(this);
        return new ArrayList<T>(items);
    }

    /** Peek size without registering a dependency. */
    public int peekSize() {
        return items.size();
    }

    // ---- Mutations ----

    public void add(T element) {
        int idx = items.size();
        items.add(element);
        emit(ListChange.insert(idx, element));
    }

    public void add(int index, T element) {
        items.add(index, element);
        emit(ListChange.insert(index, element));
    }

    public T removeAt(int index) {
        T removed = items.remove(index);
        emit(ListChange.remove(index, removed));
        return removed;
    }

    public boolean remove(T element) {
        int idx = items.indexOf(element);
        if (idx < 0) return false;
        removeAt(idx);
        return true;
    }

    public void set(int index, T element) {
        T old = items.set(index, element);
        if (element == null ? old != null : !element.equals(old)) {
            emit(ListChange.replace(index, element, old));
        }
    }

    public void move(int from, int to) {
        if (from == to || from + 1 == to) return;
        T element = items.remove(from);
        int target = (to > from) ? to - 1 : to;
        items.add(target, element);
        emit(ListChange.move(from, to, element));
    }

    public void clear() {
        if (items.isEmpty()) return;
        items.clear();
        emit(ListChange.<T>clear());
    }

    /** Replace all contents in one batch (single coarse notification). */
    public void replaceAll(final List<? extends T> next) {
        ReactiveScope.batch(new Runnable() {
            @Override public void run() {
                items.clear();
                emit(ListChange.<T>clear());
                int i = 0;
                for (T e : next) {
                    items.add(e);
                    emit(ListChange.insert(i++, e));
                }
            }
        });
    }

    // ---- Observation ----

    @Override
    public Subscription observe(final ReactiveNode.Observer observer) {
        coarse.add(observer);
        return new Subscription() {
            @Override public void dispose() { coarse.remove(observer); }
        };
    }

    public Subscription observeChanges(final ListObserver<T> observer) {
        fine.add(observer);
        return new Subscription() {
            @Override public void dispose() { fine.remove(observer); }
        };
    }

    private void emit(final ListChange<T> change) {
        // Fine observers get the precise delta immediately.
        if (!fine.isEmpty()) {
            List<ListObserver<T>> snap = new ArrayList<ListObserver<T>>(fine);
            for (ListObserver<T> o : snap) {
                o.onChange(change);
            }
        }
        // Coarse observers are notified through the batching scheduler.
        if (!coarse.isEmpty()) {
            final List<ReactiveNode.Observer> snap = new ArrayList<ReactiveNode.Observer>(coarse);
            ReactiveScope.schedule(new Runnable() {
                @Override public void run() {
                    for (ReactiveNode.Observer o : snap) {
                        o.onChanged();
                    }
                }
            });
        }
    }
}
