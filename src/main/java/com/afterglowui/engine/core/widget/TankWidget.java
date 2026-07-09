package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.BaseWidget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.graphics.Texture;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.image.AtlasRegion;
import com.afterglowui.engine.core.reactive.Constant;
import com.afterglowui.engine.core.reactive.Readable;

/**
 * A fluid/gas tank gauge. Draws, bottom-to-top: an optional fill (a solid
 * fluid-colored column clipped to the current {@link #level}), then the themed
 * glass frame sprite ({@code widgets/tank/liquid_tank} or {@code .../gas_tank},
 * whose translucent center lets the fill read through), and an optional flare
 * highlight on top. This is the AfterglowUI counterpart to Luminous's tank widget; the
 * level is reactive so it animates from a signal with no manual invalidation.
 */
public class TankWidget extends BaseWidget {
    public enum Kind { LIQUID, GAS }

    private final Atlas atlas;
    private Kind kind = Kind.LIQUID;
    private Readable<Float> level;       // 0..1 fill fraction
    private int fluidColor = Color.argb(0xCC, 0x35, 0x9B, 0xE0); // default watery blue
    private boolean showFlare = true;
    private float fixedWidth = Float.NaN;
    private float fixedHeight = Float.NaN;

    public TankWidget(Atlas atlas, Readable<Float> level) {
        this.atlas = atlas;
        this.level = level;
    }

    public TankWidget(Atlas atlas, float level) {
        this(atlas, Constant.of(level));
    }

    public TankWidget kind(Kind k)        { this.kind = k; return this; }
    public TankWidget fluidColor(int argb){ this.fluidColor = argb; return this; }
    public TankWidget flare(boolean on)   { this.showFlare = on; return this; }
    public void setLevel(Readable<Float> l) { this.level = l; }

    public TankWidget size(float w, float h) {
        this.fixedWidth = w; this.fixedHeight = h; markNeedsMeasure();
        return this;
    }

    private String frameRegion() {
        return kind == Kind.GAS ? "widgets/tank/gas_tank" : "widgets/tank/liquid_tank";
    }

    private String flareRegion() {
        return kind == Kind.GAS ? "widgets/tank/gas_flare" : "widgets/tank/liquid_flare";
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        AtlasRegion frame = atlas != null && atlas.has(frameRegion())
                ? atlas.region(frameRegion()) : null;
        float natW = frame != null ? frame.pw : 56f;
        float natH = frame != null ? frame.ph : 74f;
        float w = Float.isNaN(fixedWidth) ? natW : fixedWidth;
        float h = Float.isNaN(fixedHeight) ? natH : fixedHeight;
        return c.constrain(new Size(w, h));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Renderer r = ctx.renderer();
        Position p = position();
        Size s = size();
        float prog = clamp01(level.get()); // tracked read → reactive relayout

        Texture tex = atlas != null ? atlas.texture() : null;

        // 1) Fluid fill: a colored column rising from the bottom. Inset slightly
        //    so the fill sits inside the glass walls rather than under the frame
        //    border (the frame sprite is ~3px walls on a 56px width).
        float wallX = s.width * 0.10f;
        float wallTop = s.height * 0.06f;
        float wallBot = s.height * 0.06f;
        float innerW = s.width - wallX * 2f;
        float innerH = s.height - wallTop - wallBot;
        float fillH = innerH * prog;
        if (fillH > 0f) {
            int fill = Color.multiplyAlpha(fluidColor, ctx.opacity());
            r.fillRect(p.x + wallX, p.y + wallTop + (innerH - fillH),
                    innerW, fillH, fill);
        }

        // 2) Glass frame over the fill (translucent center shows the fluid).
        int tint = Color.multiplyAlpha(Color.WHITE, ctx.opacity());
        AtlasRegion frame = atlas != null && atlas.has(frameRegion())
                ? atlas.region(frameRegion()) : null;
        if (frame != null && tex != null) {
            r.texturedRect(tex, p.x, p.y, s.width, s.height,
                    frame.u0, frame.v0, frame.u1, frame.v1, tint, ctx.sharpness());
        } else if (frame == null) {
            // Fallback outline so the gauge bounds are visible without art.
            r.strokeRect(p.x, p.y, s.width, s.height,
                    Color.argb(0x99, 0x80, 0x80, 0xA0), 1f);
        }

        // 3) Optional flare highlight on top.
        if (showFlare && atlas != null && atlas.has(flareRegion()) && tex != null) {
            AtlasRegion fl = atlas.region(flareRegion());
            r.texturedRect(tex, p.x, p.y, s.width, s.height,
                    fl.u0, fl.v0, fl.u1, fl.v1, tint, ctx.sharpness());
        }
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
