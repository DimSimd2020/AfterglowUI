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

/**
 * A widget bound to a vanilla inventory slot. The engine owns the slot's
 * <em>position</em>: during draw the widget writes its laid-out absolute
 * coordinates back through a {@link SlotSink}, so the hosting
 * {@code GuiContainer} can keep the real {@code Slot.xDisplayPosition /
 * yDisplayPosition} in sync. That makes vanilla item rendering, hover
 * highlighting and click handling land exactly where the engine drew the slot —
 * the engine never has to re-implement item drawing.
 *
 * <p>The widget itself only draws the slot <em>background</em> from the atlas
 * (e.g. {@code ui/container/slot/default}); the {@code ItemStack} on top is left
 * to the container's normal {@code drawSlot} pass.
 */
public final class SlotWidget extends BaseWidget {

    /** Receives the slot's laid-out top-left in absolute (screen) logical px. */
    public interface SlotSink {
        void place(int slotIndex, float absX, float absY);
    }

    private final Atlas atlas;
    private final int slotIndex;
    private final SlotSink sink;

    private String region = "ui/container/slot/default";
    private String hoverRegion = "ui/container/slot/hovered";
    private String hoverGlowRegion = "ui/container/slot/hover_glow";
    private boolean overlayHoverGlow = false;
    private float cell = 18f;       // standard MC slot cell (16px item + 1px border)
    private int tint = Color.WHITE;
    private boolean hovered;

    public SlotWidget(Atlas atlas, int slotIndex, SlotSink sink) {
        this.atlas = atlas;
        this.slotIndex = slotIndex;
        this.sink = sink;
    }

    public SlotWidget region(String normal, String hover) {
        this.region = normal;
        this.hoverRegion = hover;
        return this;
    }

    /**
     * Switch hover feedback from "swap to the hovered sprite" to "keep the base
     * sprite and additively overlay a soft glow region" ({@code glowRegion}).
     * Used by the grey vanilla skin: the slot stays grey, and a soft pink fill
     * blooms inside it on hover instead of the whole cell lightening.
     */
    public SlotWidget hoverGlow(String glowRegion) {
        this.hoverGlowRegion = glowRegion;
        this.overlayHoverGlow = true;
        return this;
    }

    public SlotWidget cell(float size) {
        this.cell = size;
        markNeedsMeasure();
        return this;
    }

    public SlotWidget tint(int argb) {
        this.tint = argb;
        return this;
    }

    public void setHovered(boolean h) {
        this.hovered = h;
    }

    public int slotIndex() {
        return slotIndex;
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        return c.constrain(new Size(cell, cell));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Position p = position();
        Size s = size();

        // Report the slot position so the host can sync the vanilla Slot. Vanilla
        // draws the 16x16 item at the reported top-left, so inset by (cell-16)/2
        // to center the item inside our (typically 18px) cell.
        if (sink != null) {
            float inset = (Math.min(s.width, s.height) - 16f) * 0.5f;
            if (inset < 0f) inset = 0f;
            sink.place(slotIndex, p.x + inset, p.y + inset);
        }

        // Self-determine hover from the shared mouse position.
        float mx = context() != null ? context().mouseX() : -1f;
        float my = context() != null ? context().mouseY() : -1f;
        boolean over = mx >= p.x && mx < p.x + s.width && my >= p.y && my < p.y + s.height;
        this.hovered = over;

        Renderer r = ctx.renderer();
        int drawTint = Color.multiplyAlpha(tint, ctx.opacity());
        AtlasRegion reg = null;
        Texture tex = null;
        if (atlas != null) {
            // Glow-overlay mode keeps the base sprite and blooms a soft fill on
            // top when hovered; classic mode swaps to the hovered sprite.
            String name = (!overlayHoverGlow && hovered && atlas.has(hoverRegion))
                    ? hoverRegion : region;
            reg = atlas.region(name);
            tex = atlas.texture();
        }
        if (reg != null && tex != null) {
            r.texturedRect(tex, p.x, p.y, s.width, s.height,
                    reg.u0, reg.v0, reg.u1, reg.v1, drawTint, ctx.sharpness());
            // Soft pink hover bloom, drawn on top of the grey base.
            if (overlayHoverGlow && hovered && atlas.has(hoverGlowRegion)) {
                AtlasRegion glow = atlas.region(hoverGlowRegion);
                int glowTint = Color.multiplyAlpha(Color.WHITE, ctx.opacity());
                r.texturedRect(tex, p.x, p.y, s.width, s.height,
                        glow.u0, glow.v0, glow.u1, glow.v1, glowTint, ctx.sharpness());
            }
        } else {
            // Fallback: a faint neutral grey cell so layout is still visible
            // without the atlas (no blue/pink tint).
            r.fillRect(p.x, p.y, s.width, s.height, Color.argb(0x40, 0x20, 0x20, 0x22));
            r.strokeRect(p.x, p.y, s.width, s.height, Color.argb(0x66, 0x90, 0x94, 0x9A), 1f);
        }
    }
}
