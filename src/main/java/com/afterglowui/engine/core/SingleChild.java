package com.afterglowui.engine.core;

import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.LayoutContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.context.UIContext;
import com.afterglowui.engine.core.event.Event;
import com.afterglowui.engine.core.geometry.Size;

/**
 * Base for widgets that wrap exactly one child. By default it is transparent to
 * layout: it measures the child with the same constraints, reports the child's
 * size, positions the child at its own origin, and draws the child. Modifiers
 * subclass this and override one phase to add their behavior.
 */
public abstract class SingleChild extends BaseWidget {
    protected Widget child;

    protected SingleChild(Widget child) {
        this.child = child;
        if (child != null) {
            child.setParent(this);
        }
    }

    public Widget child() { return child; }

    public void setChild(Widget child) {
        if (child != null && child.isDisposed()) return;
        if (this.child != null) {
            this.child.dispose();
            this.child.setParent(null);
        }
        this.child = child;
        if (child != null) {
            child.setParent(this);
            if (context() != null) {
                child.attach(context());
            }
        }
        markNeedsMeasure();
    }

    @Override
    public void attach(UIContext context) {
        super.attach(context);
        if (child != null && !child.isDisposed()) {
            child.attach(context);
        }
    }

    @Override
    protected void onDispose() {
        if (child != null) {
            child.dispose();
        }
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        if (child == null) return Size.ZERO;
        return child.measure(ctx);
    }

    @Override
    protected void onLayout(LayoutContext ctx) {
        if (child != null) {
            child.layout(ctx); // same origin as self
        }
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        if (child != null) {
            child.draw(ctx);
        }
    }

    @Override
    public void dispatchEvent(Event event) {
        if (isDisposed()) return;
        if (event.isPropagationStopped()) return;
        if (child != null) {
            child.dispatchEvent(event);
            if (event.isPropagationStopped()) return;
        }
        handleEvent(event);
    }
}
