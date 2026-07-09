package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.BaseWidget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.image.AtlasRegion;
import com.afterglowui.engine.core.reactive.Constant;
import com.afterglowui.engine.core.reactive.Readable;

/**
 * A horizontal/vertical fill bar drawn from a bar atlas region (e.g.
 * {@code energy_fill} in {@code bar_assets}). Draws the fill clipped to the
 * current {@link #progress} (0..1) in the chosen {@link Direction}. Progress is
 * reactive so it animates from a signal without manual invalidation.
 */
public class Bar extends BaseWidget {
    public enum Direction { L2R, R2L, B2T, T2B }

    private final Atlas atlas;
    private final String fillRegion;
    private Readable<Float> progress;
    private Direction direction = Direction.L2R;
    private float fixedWidth = Float.NaN;
    private float fixedHeight = Float.NaN;
    private int tint = Color.WHITE;

    public Bar(Atlas atlas, String fillRegion, Readable<Float> progress) {
        this.atlas = atlas;
        this.fillRegion = fillRegion;
        this.progress = progress;
    }

    public Bar(Atlas atlas, String fillRegion, float progress) {
        this(atlas, fillRegion, Constant.of(progress));
    }

    public Bar direction(Direction d) { this.direction = d; return this; }
    public Bar size(float w, float h) { this.fixedWidth = w; this.fixedHeight = h; markNeedsMeasure(); return this; }
    public Bar tint(int argb) { this.tint = argb; return this; }
    public void setProgress(Readable<Float> p) { this.progress = p; }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        AtlasRegion r = atlas.region(fillRegion);
        float natW = r != null ? r.pw : 16f;
        float natH = r != null ? r.ph : 4f;
        float w = Float.isNaN(fixedWidth) ? natW : fixedWidth;
        float h = Float.isNaN(fixedHeight) ? natH : fixedHeight;
        Constraints c = ctx.constraints();
        return c.constrain(new Size(w, h));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        AtlasRegion region = atlas.region(fillRegion);
        if (region == null) return;
        Renderer r = ctx.renderer();
        Position p = position();
        Size s = size();
        float prog = clamp01(progress.get());
        int drawTint = Color.multiplyAlpha(tint, ctx.opacity());

        // Compute the visible fraction rectangle + matching UV sub-rect.
        float x = p.x, y = p.y, w = s.width, h = s.height;
        float u0 = region.u0, v0 = region.v0, u1 = region.u1, v1 = region.v1;

        switch (direction) {
            case L2R: {
                float fw = w * prog;
                float fu1 = u0 + (u1 - u0) * prog;
                r.texturedRect(atlas.texture(), x, y, fw, h, u0, v0, fu1, v1, drawTint, 0.5f);
                break;
            }
            case R2L: {
                float fw = w * prog;
                float fu0 = u1 - (u1 - u0) * prog;
                r.texturedRect(atlas.texture(), x + (w - fw), y, fw, h, fu0, v0, u1, v1, drawTint, 0.5f);
                break;
            }
            case B2T: {
                float fh = h * prog;
                float fv0 = v1 - (v1 - v0) * prog;
                r.texturedRect(atlas.texture(), x, y + (h - fh), w, fh, u0, fv0, u1, v1, drawTint, 0.5f);
                break;
            }
            case T2B: {
                float fh = h * prog;
                float fv1 = v0 + (v1 - v0) * prog;
                r.texturedRect(atlas.texture(), x, y, w, fh, u0, v0, u1, fv1, drawTint, 0.5f);
                break;
            }
        }
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
