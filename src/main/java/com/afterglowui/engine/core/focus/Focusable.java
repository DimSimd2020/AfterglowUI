package com.afterglowui.engine.core.focus;

/**
 * Implemented by widgets that can hold keyboard focus (text fields, buttons
 * reachable by Tab, etc.). The {@link FocusManager} tracks which one is active
 * and routes keyboard events to it; these callbacks let the widget react to
 * gaining/losing focus (e.g. show/hide a caret).
 */
public interface Focusable {
    /** Tab order; lower comes first. Widgets with the same index keep
     *  registration order. */
    int tabIndex();

    /** Whether this widget currently accepts focus (e.g. not disabled). */
    boolean focusable();

    void onFocusGained();

    void onFocusLost();
}
