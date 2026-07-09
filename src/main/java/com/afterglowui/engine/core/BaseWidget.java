package com.afterglowui.engine.core;

import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.LayoutContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.context.UIContext;
import com.afterglowui.engine.core.event.Event;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Rect;
import com.afterglowui.engine.core.geometry.Size;

/**
 * Abstract base implementing the bookkeeping every widget shares: parent link,
 * cached size/position, and measure-cache keyed on the incoming constraints.
 * Subclasses implement {@link #onMeasure}/{@link #onLayout}/{@link #onDraw};
 * the public phase methods wrap them with caching and position capture.
 */
public abstract class BaseWidget implements Widget {
    private UIContext context;
    private Widget parent;

    private Size cachedSize = Size.ZERO;
    private Position position = Position.ZERO;

    private Constraints lastConstraints;
    private boolean needsMeasure = true;
    private boolean disposed = false;

    @Override
    public void attach(UIContext context) {
        if (disposed) throw new IllegalStateException("Cannot attach a disposed widget");
        this.context = context;
    }

    @Override
    public UIContext context() { return context; }

    @Override
    public Widget parent() { return parent; }

    @Override
    public void setParent(Widget parent) { this.parent = parent; }

    @Override
    public final Size measure(MeasureContext ctx) {
        if (disposed) return cachedSize;
        Constraints c = ctx.constraints();
        // Reuse the cached size when the constraints are unchanged and clean.
        if (!needsMeasure && c.equals(lastConstraints)) {
            return cachedSize;
        }
        Size measured = ctx.constraints().constrain(onMeasure(ctx));
        this.cachedSize = measured;
        this.lastConstraints = c;
        this.needsMeasure = false;
        return measured;
    }

    @Override
    public final void layout(LayoutContext ctx) {
        this.position = ctx.position();
        onLayout(ctx);
    }

    @Override
    public final void draw(DrawContext ctx) {
        if (disposed) return;
        onDraw(ctx);
    }

    /** Measure self (and children); return desired size before constraining. */
    protected abstract Size onMeasure(MeasureContext ctx);

    /** Position self and children. Default: nothing extra (leaf widget). */
    protected void onLayout(LayoutContext ctx) { }

    /** Render. Leaf widgets must override. */
    protected abstract void onDraw(DrawContext ctx);

    /** Mark this widget (and ancestors) as needing remeasure before next frame. */
    public void markNeedsMeasure() {
        if (needsMeasure) {
            return; // already dirty; ancestors already notified
        }
        needsMeasure = true;
        if (context != null) {
            context.requestMeasure();
        }
        if (parent instanceof BaseWidget) {
            ((BaseWidget) parent).markNeedsMeasure();
        }
    }

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;
        onDispose();
        this.parent = null;
    }

    @Override
    public boolean isDisposed() { return disposed; }

    /** Release child/sub-resources. Default: nothing. */
    protected void onDispose() {}

    @Override
    public Size size() { return cachedSize; }

    @Override
    public Position position() { return position; }

    @Override
    public Rect bounds() {
        return new Rect(position.x, position.y, cachedSize.width, cachedSize.height);
    }

    @Override
    public void dispatchEvent(Event event) {
        if (disposed) return;
        if (event.isPropagationStopped()) return;
        handleEvent(event);
    }

    @Override
    public void handleEvent(Event event) { /* leaf default: ignore */ }
}
