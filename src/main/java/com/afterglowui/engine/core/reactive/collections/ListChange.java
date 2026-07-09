package com.afterglowui.engine.core.reactive.collections;

/**
 * A fine-grained change emitted by a {@link ReactiveList}. Observers can rebuild
 * just the affected part instead of the whole list — this is the delta model
 * (Insert/Remove/Replace/Move/Clear) that makes dynamic lists cheap.
 *
 * @param <T> element type
 */
public final class ListChange<T> {
    public enum Type { INSERT, REMOVE, REPLACE, MOVE, CLEAR }

    public final Type type;
    public final int index;     // primary index (insert/remove/replace/move-from)
    public final int toIndex;   // move target; -1 otherwise
    public final T element;     // new element (insert/replace); removed element (remove)
    public final T oldElement;  // previous element (replace); null otherwise

    private ListChange(Type type, int index, int toIndex, T element, T oldElement) {
        this.type = type;
        this.index = index;
        this.toIndex = toIndex;
        this.element = element;
        this.oldElement = oldElement;
    }

    public static <T> ListChange<T> insert(int index, T element) {
        return new ListChange<T>(Type.INSERT, index, -1, element, null);
    }

    public static <T> ListChange<T> remove(int index, T removed) {
        return new ListChange<T>(Type.REMOVE, index, -1, removed, null);
    }

    public static <T> ListChange<T> replace(int index, T newElement, T oldElement) {
        return new ListChange<T>(Type.REPLACE, index, -1, newElement, oldElement);
    }

    public static <T> ListChange<T> move(int from, int to, T element) {
        return new ListChange<T>(Type.MOVE, from, to, element, null);
    }

    public static <T> ListChange<T> clear() {
        return new ListChange<T>(Type.CLEAR, -1, -1, null, null);
    }
}
