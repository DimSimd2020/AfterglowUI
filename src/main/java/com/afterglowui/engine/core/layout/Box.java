package com.afterglowui.engine.core.layout;

import com.afterglowui.engine.core.Container;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.LayoutContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;

/**
 * Stacks all children in the same space (z-order = child order, last on top),
 * each aligned within the box by a shared {@link Alignment}. The box sizes
 * itself to the largest child (or fills, when constraints are tight).
 */
public class Box extends Container {
    private Alignment alignment = Alignment.TOP_LEFT;

    public Box() { }

    public Box align(Alignment alignment) {
        this.alignment = alignment;
        markNeedsMeasure();
        return this;
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        // Children measure loosely (they don't have to fill the box).
        MeasureContext childCtx = ctx.withConstraints(c.loosen());
        float maxW = 0f, maxH = 0f;
        for (Widget child : children) {
            Size s = child.measure(childCtx);
            if (s.width > maxW) maxW = s.width;
            if (s.height > maxH) maxH = s.height;
        }
        // Expand to fill when the parent demands a minimum.
        float w = Math.max(maxW, c.minWidth);
        float h = Math.max(maxH, c.minHeight);
        return new Size(w, h);
    }

    @Override
    protected void onLayout(LayoutContext ctx) {
        Position origin = ctx.position();
        Size box = size();
        for (Widget child : children) {
            Size cs = child.size();
            float x = origin.x + alignment.offsetX(box.width, cs.width);
            float y = origin.y + alignment.offsetY(box.height, cs.height);
            child.layout(ctx.withPosition(x, y));
        }
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        for (Widget child : children) {
            child.draw(ctx);
        }
    }
}
