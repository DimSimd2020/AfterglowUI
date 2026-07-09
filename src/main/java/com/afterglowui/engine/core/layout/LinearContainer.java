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
 * Shared linear-layout solver for {@link Column} and {@link Row}. One axis is
 * the "main" axis (where children stack) and the other is "cross". A single
 * {@code horizontal} flag flips the two, so the entire algorithm is written
 * once — this is the unified model that replaces Luminous's three layout
 * generations.
 *
 * <p>Distribution along the main axis is governed by an {@link Arrangement};
 * placement on the cross axis by an {@link Alignment} bias. Overflow is handled
 * by {@link OverflowBehavior} (clip or proportional shrink).
 */
public abstract class LinearContainer extends Container {
    private final boolean horizontal;

    private Arrangement arrangement = Arrangement.start();
    private float crossBias = 0f;            // 0=start,0.5=center,1=end on cross axis
    private OverflowBehavior overflow = OverflowBehavior.CLIP;
    private float gap = 0f;

    protected LinearContainer(boolean horizontal) {
        this.horizontal = horizontal;
    }

    public LinearContainer arrangement(Arrangement a) {
        this.arrangement = a;
        markNeedsMeasure();
        return this;
    }

    /** Cross-axis alignment bias: 0 start, 0.5 center, 1 end. */
    public LinearContainer crossAlign(float bias) {
        this.crossBias = bias;
        markNeedsMeasure();
        return this;
    }

    public LinearContainer gap(float gap) {
        this.gap = gap;
        markNeedsMeasure();
        return this;
    }

    public LinearContainer overflow(OverflowBehavior o) {
        this.overflow = o;
        markNeedsMeasure();
        return this;
    }

    private float main(Size s)  { return horizontal ? s.width : s.height; }
    private float cross(Size s) { return horizontal ? s.height : s.width; }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        // Children measure loosely on both axes; we lay them out ourselves.
        MeasureContext childCtx = ctx.withConstraints(c.loosen());

        float sumMain = 0f;
        float maxCross = 0f;
        int n = children.size();
        for (Widget child : children) {
            Size s = child.measure(childCtx);
            sumMain += main(s);
            float cr = cross(s);
            if (cr > maxCross) maxCross = cr;
        }
        if (n > 1) {
            sumMain += gap * (n - 1);
        }

        float mainExtent, crossExtent;
        if (horizontal) {
            mainExtent = c.hasBoundedWidth() ? Math.max(sumMain, c.minWidth) : sumMain;
            crossExtent = Math.max(maxCross, c.minHeight);
            return new Size(mainExtent, crossExtent);
        } else {
            mainExtent = c.hasBoundedHeight() ? Math.max(sumMain, c.minHeight) : sumMain;
            crossExtent = Math.max(maxCross, c.minWidth);
            return new Size(crossExtent, mainExtent);
        }
    }

    @Override
    protected void onLayout(LayoutContext ctx) {
        Position origin = ctx.position();
        Size self = size();
        float mainSize  = horizontal ? self.width : self.height;
        float crossSize = horizontal ? self.height : self.width;

        int n = children.size();
        float childrenMain = 0f;
        for (Widget child : children) {
            childrenMain += main(child.size());
        }
        if (n > 1) childrenMain += gap * (n - 1);

        float free = mainSize - childrenMain;

        // Proportional shrink when overflowing and SHRINK is requested.
        float scale = 1f;
        if (free < 0f && overflow == OverflowBehavior.SHRINK && childrenMain > 0f) {
            scale = mainSize / childrenMain;
            free = 0f;
        }

        float leading = arrangement.leading(Math.max(free, 0f), n);
        float between = arrangement.between(Math.max(free, 0f), n);
        if (between == 0f) {
            between = gap;
        }

        float cursor = leading;
        for (Widget child : children) {
            Size cs = child.size();
            float cMain  = main(cs) * scale;
            float cCross = cross(cs);

            if (scale != 1f) {
                Constraints tight = horizontal
                        ? Constraints.tight(cMain, cCross)
                        : Constraints.tight(cCross, cMain);
                child.measure(new MeasureContext(ctx.ui(), tight));
                cs = child.size();
                cCross = cross(cs);
            }

            float crossOffset = (crossSize - cCross) * crossBias;

            float x, y;
            if (horizontal) {
                x = origin.x + cursor;
                y = origin.y + crossOffset;
            } else {
                x = origin.x + crossOffset;
                y = origin.y + cursor;
            }
            child.layout(ctx.withPosition(x, y));
            cursor += cMain + between;
        }
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        for (Widget child : children) {
            child.draw(ctx);
        }
    }
}
