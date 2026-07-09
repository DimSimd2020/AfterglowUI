package com.afterglowui.engine.core.focus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Tracks the focused {@link Focusable} and provides Tab/Shift+Tab navigation.
 * Widgets register on attach and unregister on detach; the manager keeps them
 * ordered by {@link Focusable#tabIndex()} (stable within equal indices). The
 * mount layer routes keyboard events to {@link #focused()} and calls
 * {@link #moveNext}/{@link #movePrevious} on Tab.
 */
public final class FocusManager {
    private final List<Focusable> registered = new ArrayList<Focusable>();
    private Focusable focused;
    private boolean orderDirty = false;

    public void register(Focusable f) {
        if (!registered.contains(f)) {
            registered.add(f);
            orderDirty = true;
        }
    }

    public void unregister(Focusable f) {
        registered.remove(f);
        if (focused == f) {
            setFocus(null);
        }
    }

    public Focusable focused() {
        return focused;
    }

    public boolean hasFocus() {
        return focused != null;
    }

    /** Move focus to a specific widget (must be registered and focusable). */
    public void requestFocus(Focusable f) {
        if (f != null && (!registered.contains(f) || !f.focusable())) {
            return;
        }
        setFocus(f);
    }

    public void clearFocus() {
        setFocus(null);
    }

    /** Drop all registrations and focus. Called when the host swaps its root so
     *  Focusables from the discarded tree don't linger in the Tab order. */
    public void reset() {
        setFocus(null);
        registered.clear();
        orderDirty = false;
    }

    public void moveNext() {
        step(+1);
    }

    public void movePrevious() {
        step(-1);
    }

    private void step(int dir) {
        List<Focusable> order = ordered();
        if (order.isEmpty()) return;

        int n = order.size();
        int start;
        if (focused == null) {
            start = (dir > 0) ? -1 : n;  // forward starts before 0, backward starts at last
        } else {
            start = order.indexOf(focused);
        }
        for (int i = 1; i <= n; i++) {
            int idx = ((start + dir * i) % n + n) % n;
            Focusable candidate = order.get(idx);
            if (candidate.focusable()) {
                setFocus(candidate);
                return;
            }
        }
    }

    private List<Focusable> ordered() {
        if (orderDirty) {
            // Stable sort by tabIndex (registration order preserved within ties).
            Collections.sort(registered, new Comparator<Focusable>() {
                @Override public int compare(Focusable a, Focusable b) {
                    return Integer.compare(a.tabIndex(), b.tabIndex());
                }
            });
            orderDirty = false;
        }
        return registered;
    }

    private void setFocus(Focusable next) {
        if (focused == next) return;
        Focusable prev = focused;
        focused = next;
        if (prev != null) prev.onFocusLost();
        if (next != null) next.onFocusGained();
    }
}
