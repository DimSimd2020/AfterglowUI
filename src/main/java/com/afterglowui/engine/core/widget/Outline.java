package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.SingleChild;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;

/**
 * Draws its child, then strokes a thin rectangular outline around it — the
 * decorative gold hairline that sits just inside a themed nine-slice frame on
 * the Luminous "decorative" container (the inner border around the slot grid).
 *
 * <p>Layout-transparent: it reports the child's size unchanged and positions the
 * child at its own origin, so wrapping content in an outline never shifts it.
 * The stroke is drawn on top of the child at a configurable {@code inset} from
 * the bounds, so a positive inset pulls the line in over the content edge while
 * a zero inset traces the exact border.
 */
public final class Outline extends SingleChild {

    private int color = Color.argb(0xFF, 0xE8, 0xC8, 0x6A); // warm gold default
    private float thickness = 1f;
    private float inset = 0f;

    public Outline(Widget child) {
        super(child);
    }

    public Outline color(int argb) {
        this.color = argb;
        return this;
    }

    public Outline thickness(float t) {
        this.thickness = t;
        return this;
    }

    /** Pull the stroke in from the bounds by {@code px} on every side. */
    public Outline inset(float px) {
        this.inset = px;
        return this;
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        // Child first, so the hairline sits on top of its edge.
        if (child != null) {
            child.draw(ctx);
        }
        Renderer r = ctx.renderer();
        Position p = position();
        Size s = size();
        int drawColor = Color.multiplyAlpha(color, ctx.opacity());
        r.strokeRect(p.x + inset, p.y + inset,
                s.width - inset * 2f, s.height - inset * 2f, drawColor, thickness);
    }
}
