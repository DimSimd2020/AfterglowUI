package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.SingleChild;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.LayoutContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.graphics.Texture;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.image.AtlasRegion;

/**
 * A nine-slice framed container — the engine equivalent of Luminous's
 * {@code MechanismBackgroundModifier}. Draws a filled center, then the child,
 * then a themed border built from three atlas regions:
 *
 * <ul>
 *   <li>{@code <theme>/frame/corner} — one corner sprite, flipped via UVs for
 *       the other three corners;</li>
 *   <li>{@code <theme>/frame/horizontal} — top/bottom edge, tiled along the
 *       width (sub-UV quads, since the regions live in a packed atlas where
 *       GL_REPEAT would repeat the whole sheet);</li>
 *   <li>{@code <theme>/frame/vertical} — left/right edge, tiled along the
 *       height.</li>
 * </ul>
 *
 * The border thickness equals the corner sprite size, and the child is inset by
 * that thickness on every side so content never overlaps the frame.
 */
public final class NineSlice extends SingleChild {

    private final Atlas atlas;
    private final String themeKey;        // e.g. "decorative" / "industrialization"
    private int centerColor;              // 0 = no center fill
    private boolean hasCenter;

    private final AtlasRegion corner;
    private final AtlasRegion horizontal;
    private final AtlasRegion vertical;
    private final float border;           // border thickness = corner size

    public NineSlice(Atlas atlas, String themeKey, Widget child) {
        super(child);
        this.atlas = atlas;
        this.themeKey = themeKey;
        this.corner = atlas.region("container/" + themeKey + "/frame/corner");
        this.horizontal = atlas.region("container/" + themeKey + "/frame/horizontal");
        this.vertical = atlas.region("container/" + themeKey + "/frame/vertical");
        this.border = corner != null ? corner.pw : 8f;
    }

    /** Set the solid center fill drawn behind the child (ARGB). */
    public NineSlice center(int argb) {
        this.centerColor = argb;
        this.hasCenter = true;
        return this;
    }

    public float borderThickness() {
        return border;
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        // Child measures within the space left after the border inset.
        Constraints inner = c.deflate(border * 2f, border * 2f);
        Size childSize = child != null ? child.measure(ctx.withConstraints(inner)) : Size.ZERO;
        float w = childSize.width + border * 2f;
        float h = childSize.height + border * 2f;
        return new Size(w, h);
    }

    @Override
    protected void onLayout(LayoutContext ctx) {
        if (child == null) return;
        Position p = ctx.position();
        // Inset the child by the border on all sides.
        child.layout(ctx.withPosition(p.x + border, p.y + border));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Renderer r = ctx.renderer();
        Position p = position();
        Size s = size();
        float op = ctx.opacity();

        // 1) center fill
        if (hasCenter) {
            r.fillRect(p.x, p.y, s.width, s.height, Color.multiplyAlpha(centerColor, op));
        }
        // 2) child content (drawn before the frame so the border sits on top)
        if (child != null) {
            child.draw(ctx);
        }
        // 3) themed border
        if (corner == null || horizontal == null || vertical == null) {
            return; // theme missing in atlas — center+child still rendered
        }
        int tint = Color.multiplyAlpha(Color.WHITE, op);
        Texture tex = atlas.texture();
        float x = p.x, y = p.y, w = s.width, h = s.height;
        float b = border;

        // Edges are STRETCHED, not tiled: the edge sprites are uniform along their
        // length (verified: every column of `horizontal` is identical), so tiling
        // them only manufactured a bright 1px seam at each tile boundary. A single
        // stretched quad spans the whole edge with no internal seam and no
        // distortion (we only stretch the uniform axis).
        quad(r, tex, horizontal, x + b, y,         w - 2f * b, b, false, false, tint, ctx.sharpness()); // top
        quad(r, tex, horizontal, x + b, y + h - b, w - 2f * b, b, false, true,  tint, ctx.sharpness()); // bottom (flip v)
        quad(r, tex, vertical,   x,         y + b, b, h - 2f * b, false, false, tint, ctx.sharpness()); // left
        quad(r, tex, vertical,   x + w - b, y + b, b, h - 2f * b, true,  false, tint, ctx.sharpness()); // right (flip u)

        // Corners (single sprite, UV-flipped). corner natural size = b×b.
        quad(r, tex, corner, x,         y,         b, b, false, false, tint, ctx.sharpness()); // TL
        quad(r, tex, corner, x + w - b, y,         b, b, true,  false, tint, ctx.sharpness()); // TR (flip u)
        quad(r, tex, corner, x,         y + h - b, b, b, false, true,  tint, ctx.sharpness()); // BL (flip v)
        quad(r, tex, corner, x + w - b, y + h - b, b, b, true,  true,  tint, ctx.sharpness()); // BR (flip both)
    }

    /** Draw a region into a rect, optionally flipping U and/or V. UVs are inset by
     *  half a texel so {@code GL_LINEAR} samples from pixel centers and never
     *  bleeds in a sliver of the neighbouring packed sprite (the stray 1px lines
     *  along the frame edges/corners). */
    private void quad(Renderer r, Texture tex, AtlasRegion reg,
                      float x, float y, float w, float h,
                      boolean flipU, boolean flipV, int tint, Float sharp) {
        float du = tex.width()  > 0 ? 0.5f / tex.width()  : 0f;
        float dv = tex.height() > 0 ? 0.5f / tex.height() : 0f;
        float ru0 = reg.u0 + du, ru1 = reg.u1 - du;
        float rv0 = reg.v0 + dv, rv1 = reg.v1 - dv;
        float u0 = flipU ? ru1 : ru0;
        float u1 = flipU ? ru0 : ru1;
        float v0 = flipV ? rv1 : rv0;
        float v1 = flipV ? rv0 : rv1;
        r.texturedRect(tex, x, y, w, h, u0, v0, u1, v1, tint, sharp);
    }
}
