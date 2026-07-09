package com.afterglowui.engine.core.context;

import com.afterglowui.engine.core.geometry.Constraints;

/**
 * Immutable context for the measure phase. Carries the constraints the parent
 * imposes on the child. Derive a child context with {@link #withConstraints}
 * rather than mutating — this keeps measurement referentially transparent.
 */
public final class MeasureContext {
    private final UIContext ui;
    private final Constraints constraints;

    public MeasureContext(UIContext ui, Constraints constraints) {
        this.ui = ui;
        this.constraints = constraints;
    }

    public UIContext ui() { return ui; }

    public Constraints constraints() { return constraints; }

    public MeasureContext withConstraints(Constraints c) {
        return new MeasureContext(ui, c);
    }
}
