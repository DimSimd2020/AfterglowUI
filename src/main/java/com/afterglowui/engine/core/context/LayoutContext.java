package com.afterglowui.engine.core.context;

import com.afterglowui.engine.core.geometry.Position;

/**
 * Immutable context for the layout phase. Carries the absolute position the
 * parent assigns to this widget (top-left, in logical UI pixels). Children are
 * positioned by deriving a context with {@link #withPosition}.
 */
public final class LayoutContext {
    private final UIContext ui;
    private final Position position;

    public LayoutContext(UIContext ui, Position position) {
        this.ui = ui;
        this.position = position;
    }

    public UIContext ui() { return ui; }

    public Position position() { return position; }

    public LayoutContext withPosition(Position p) {
        return new LayoutContext(ui, p);
    }

    public LayoutContext withPosition(float x, float y) {
        return new LayoutContext(ui, Position.of(x, y));
    }
}
