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
 * A richer inventory slot than {@link SlotWidget}: it picks its background sprite
 * from the {@code widgets/inventory_slot/...} family by <em>content type</em>
 * (item / liquid / gas / essence / aspect), <em>variant</em> (normal /
 * drag-and-drop / reference / inactive), <em>color</em> (default / red / green /
 * blue) and <em>state</em> (default / hovered / dragged). This is the AfterglowUI port
 * of Luminous's typed {@code InventorySlot}.
 *
 * <p>Like {@link SlotWidget}, the engine owns only the slot <em>position</em>:
 * the laid-out top-left is reported through a {@link SlotWidget.SlotSink} so the
 * hosting {@code GuiContainer} keeps the real {@code Slot.xDisplayPosition /
 * yDisplayPosition} in sync, and vanilla draws the {@code ItemStack} + handles
 * clicks on top. We draw only the slot background.
 *
 * <p>The atlas paths differ per variant (reference/inactive carry no color), so
 * region selection is a fallback chain: the requested (type, variant, color,
 * state) → the same minus color → the {@code default} state → the plain
 * {@code ui/container/slot/default} → a faint procedural cell. That keeps the
 * widget rendering even with a partial atlas.
 */
public final class InventorySlot extends BaseWidget {

    public enum ContentType {
        ITEM("item"), LIQUID("liquid"), GAS("gas"), ESSENCE("essence"), ASPECT("aspect");
        final String key;
        ContentType(String k) { this.key = k; }
    }

    public enum Variant {
        NORMAL("normal", true),
        DRAG_AND_DROP("drag_and_drop", true),
        REFERENCE("reference", false),
        INACTIVE("inactive", false);
        final String key;
        final boolean hasColor;
        Variant(String k, boolean c) { this.key = k; this.hasColor = c; }
    }

    public enum SlotColor {
        DEFAULT("default"), RED("red"), GREEN("green"), BLUE("blue");
        final String key;
        SlotColor(String k) { this.key = k; }
    }

    public enum State {
        DEFAULT("default"), HOVERED("hovered"), DRAGGED("dragged");
        final String key;
        State(String k) { this.key = k; }
    }

    private static final String BASE = "widgets/inventory_slot/";
    private static final String FALLBACK = "ui/container/slot/default";
    private static final String FALLBACK_HOVER = "ui/container/slot/hovered";

    private final Atlas atlas;
    private final int slotIndex;
    private final SlotWidget.SlotSink sink;

    private ContentType type = ContentType.ITEM;
    private Variant variant = Variant.NORMAL;
    private SlotColor color = SlotColor.DEFAULT;
    private float cell = 18f;        // matches the vanilla 18px cell
    private int tint = Color.WHITE;
    private boolean dragged;
    private boolean hovered;

    public InventorySlot(Atlas atlas, int slotIndex, SlotWidget.SlotSink sink) {
        this.atlas = atlas;
        this.slotIndex = slotIndex;
        this.sink = sink;
    }

    public InventorySlot type(ContentType t)   { this.type = t; return this; }
    public InventorySlot variant(Variant v)    { this.variant = v; return this; }
    public InventorySlot color(SlotColor c)    { this.color = c; return this; }
    public InventorySlot tint(int argb)        { this.tint = argb; return this; }
    public InventorySlot cell(float size)      { this.cell = size; markNeedsMeasure(); return this; }
    public InventorySlot dragged(boolean d)    { this.dragged = d; return this; }

    public int slotIndex() { return slotIndex; }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        return c.constrain(new Size(cell, cell));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Position p = position();
        Size s = size();

        // Report slot position so the host can sync the vanilla Slot. Vanilla
        // draws a 16x16 item at the reported top-left, so center it in the cell.
        if (sink != null) {
            float inset = (Math.min(s.width, s.height) - 16f) * 0.5f;
            if (inset < 0f) inset = 0f;
            sink.place(slotIndex, p.x + inset, p.y + inset);
        }

        // Self-determine hover from the shared mouse position.
        float mx = context() != null ? context().mouseX() : -1f;
        float my = context() != null ? context().mouseY() : -1f;
        this.hovered = mx >= p.x && mx < p.x + s.width && my >= p.y && my < p.y + s.height;

        Renderer r = ctx.renderer();
        int drawTint = Color.multiplyAlpha(tint, ctx.opacity());

        AtlasRegion reg = resolveRegion();
        Texture tex = atlas != null ? atlas.texture() : null;
        if (reg != null && tex != null) {
            r.texturedRect(tex, p.x, p.y, s.width, s.height,
                    reg.u0, reg.v0, reg.u1, reg.v1, drawTint, ctx.sharpness());
        } else {
            // Last-ditch procedural cell so layout stays visible without an atlas.
            r.fillRect(p.x, p.y, s.width, s.height, Color.argb(0x55, 0x10, 0x10, 0x20));
            r.strokeRect(p.x, p.y, s.width, s.height, Color.argb(0x88, 0x40, 0x20, 0x38), 1f);
        }
    }

    /** State this frame: dragged wins, then hover, else default. */
    private State currentState() {
        if (dragged) return State.DRAGGED;
        if (hovered) return State.HOVERED;
        return State.DEFAULT;
    }

    /**
     * Resolve the best available region, narrowing from the most specific path to
     * progressively simpler fallbacks. Returns null only when even the plain slot
     * sprite is absent (then the caller draws a procedural cell).
     */
    private AtlasRegion resolveRegion() {
        if (atlas == null) return null;
        State st = currentState();

        // 1) exact (type/variant[/color]/state)
        String exact = regionPath(type, variant, color, st);
        AtlasRegion r = lookup(exact);
        if (r != null) return r;

        // 2) drop a non-default color (e.g. red/green/blue not present for a state)
        if (variant.hasColor && color != SlotColor.DEFAULT) {
            r = lookup(regionPath(type, variant, SlotColor.DEFAULT, st));
            if (r != null) return r;
        }

        // 3) drop a non-default state (hovered/dragged sprite missing)
        if (st != State.DEFAULT) {
            r = lookup(regionPath(type, variant, color, State.DEFAULT));
            if (r != null) return r;
            if (variant.hasColor && color != SlotColor.DEFAULT) {
                r = lookup(regionPath(type, variant, SlotColor.DEFAULT, State.DEFAULT));
                if (r != null) return r;
            }
        }

        // 4) fall back to the plain default/hovered slot skin
        r = lookup(hovered ? FALLBACK_HOVER : FALLBACK);
        if (r != null) return r;
        return lookup(FALLBACK);
    }

    private AtlasRegion lookup(String name) {
        return atlas.has(name) ? atlas.region(name) : null;
    }

    /** Build {@code widgets/inventory_slot/<type>/<variant>[/<color>]/<state>}. */
    private static String regionPath(ContentType t, Variant v, SlotColor c, State st) {
        StringBuilder sb = new StringBuilder(BASE);
        sb.append(t.key).append('/').append(v.key).append('/');
        if (v.hasColor) {
            sb.append(c.key).append('/');
        }
        sb.append(st.key);
        return sb.toString();
    }
}
