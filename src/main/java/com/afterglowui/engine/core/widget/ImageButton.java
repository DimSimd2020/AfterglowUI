package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.BaseWidget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.event.Event;
import com.afterglowui.engine.core.event.PointerEvent;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.graphics.Texture;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.image.AtlasRegion;

/**
 * A button whose visual is a themed sprite from the atlas, switching on state:
 * {@code <base>/default}, {@code <base>/hovered}, {@code <base>/clicked},
 * {@code <base>/disabled}. This is the AfterglowUI port of Luminous's image buttons
 * (e.g. {@code widgets/button/big}, {@code .../container_sort/left},
 * {@code .../arrow/right}). An optional icon region is drawn centered on top.
 *
 * <p>Sizing: the natural size is taken from the {@code default} sprite, so the
 * button measures to the art unless an explicit {@link #size(float, float)} is
 * given. Missing state sprites fall back to {@code default}, so a two-state set
 * (default/hovered only) still works.
 */
public class ImageButton extends BaseWidget {
    public interface OnClick { void onClick(); }

    /**
     * An optional crisp vector arrow drawn on top of the button face, computed
     * from the button rect so it stays perfectly symmetric at any size. Stroked
     * with {@link Renderer#line} (like a font glyph) instead of a downscaled
     * sprite, so it reads sharp at small sizes without baking pixel art.
     */
    public enum Arrow { NONE, DOWN, UP, UP_BAR }

    /** Light ink for the vector arrow stroke, matching the kit's icon grey. */
    private static final int ARROW_INK = Color.argb(0xFF, 0xD6, 0xDA, 0xE0);

    /** Default aura tint: the synthwave pink used across the chest theme. */
    private static final int AURA_PINK = Color.rgb(0xFF, 0x2D, 0x95);

    private final Atlas atlas;
    private final String base;       // e.g. "widgets/button/container_sort/left"
    private OnClick onClick;

    private String iconRegion;       // optional centered overlay
    private Arrow arrow = Arrow.NONE; // optional vector arrow overlay
    private float arrowNudgeY = 0f;  // vertical nudge for the vector arrow (logical px)
    private boolean hoverAura;       // pulsing colored aura on hover (instead of white sprite)
    private int auraColor = AURA_PINK;
    private float fixedWidth = Float.NaN;
    private float fixedHeight = Float.NaN;
    private int tint = Color.WHITE;
    private Float sharpness = 0.5f;

    private boolean hovered;
    private boolean pressed;
    private boolean disabled;

    public ImageButton(Atlas atlas, String base, OnClick onClick) {
        this.atlas = atlas;
        this.base = base;
        this.onClick = onClick;
    }

    public ImageButton icon(String region) { this.iconRegion = region; return this; }
    public ImageButton arrow(Arrow a)      { this.arrow = a; return this; }
    /** Nudge the vector arrow up (negative) or down (positive) by logical px. */
    public ImageButton arrowNudgeY(float dy) { this.arrowNudgeY = dy; return this; }
    /** Pulsing colored aura bleeding outside the button on hover, instead of the
     *  white {@code hovered} sprite. */
    public ImageButton hoverAura(boolean on) { this.hoverAura = on; return this; }
    public ImageButton hoverAura(int argb)   { this.hoverAura = true; this.auraColor = argb; return this; }
    public ImageButton tint(int argb)      { this.tint = argb; return this; }
    public ImageButton sharpness(Float s)  { this.sharpness = s; return this; }
    public ImageButton disabled(boolean d) { this.disabled = d; return this; }

    public ImageButton size(float w, float h) {
        this.fixedWidth = w; this.fixedHeight = h; markNeedsMeasure();
        return this;
    }

    private String stateName() {
        if (disabled) return "disabled";
        if (pressed)  return "clicked";
        // With a hover aura we keep the neutral face on hover (the glow conveys
        // the hover, not a brighter sprite) and only swap when pressed.
        if (hovered && !hoverAura) return "hovered";
        return "default";
    }

    /** Resolve the current state sprite, falling back to {@code default}. */
    private AtlasRegion stateRegion() {
        if (atlas == null) return null;
        String want = base + "/" + stateName();
        if (atlas.has(want)) return atlas.region(want);
        String def = base + "/default";
        return atlas.has(def) ? atlas.region(def) : null;
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        AtlasRegion def = atlas != null && atlas.has(base + "/default")
                ? atlas.region(base + "/default") : null;
        float natW = def != null ? def.pw : 32f;
        float natH = def != null ? def.ph : 32f;
        float w = Float.isNaN(fixedWidth) ? natW : fixedWidth;
        float h = Float.isNaN(fixedHeight) ? natH : fixedHeight;
        return c.constrain(new Size(w, h));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Renderer r = ctx.renderer();
        Position p = position();
        Size s = size();

        // Clickable → request the hand cursor while hovered (unless disabled).
        if (hovered && !disabled && context() != null) {
            context().cursors().request(com.afterglowui.engine.core.cursor.Cursor.POINTER);
        }

        float opacity = disabled ? ctx.opacity() * 0.6f : ctx.opacity();
        int drawTint = Color.multiplyAlpha(tint, opacity);
        Float sharp = ctx.sharpness() != null ? ctx.sharpness() : sharpness;

        AtlasRegion bg = stateRegion();
        Texture tex = atlas != null ? atlas.texture() : null;

        // Pulsing colored aura: draw the rounded button shape itself, grown ~4px
        // on every side and tinted, ADDITIVELY under the button — so only the
        // grown ring bleeds out past the opaque face as emitted light. The button
        // sprite drawn on top covers the center, leaving a soft glowing edge.
        if (hoverAura && hovered && !disabled && bg != null && tex != null) {
            float t = (System.currentTimeMillis() % 1400L) / 1400f;
            // 0..1..0 triangle → smooth in/out pulse between two alphas.
            float pulse = 0.5f - 0.5f * (float) Math.cos(t * 2.0 * Math.PI);
            float aA = (0.35f + 0.45f * pulse) * opacity; // ~0.35..0.80
            int auraTint = Color.multiplyAlpha(auraColor, aA);
            float grow = 1.5f;
            r.texturedRectAdditive(tex,
                    p.x - grow, p.y - grow,
                    s.width + grow * 2f, s.height + grow * 2f,
                    bg.u0, bg.v0, bg.u1, bg.v1, auraTint);
            // Keep animating while hovered so the pulse is continuous.
            if (context() != null) context().requestRedraw();
        }

        if (bg != null && tex != null) {
            r.texturedRect(tex, p.x, p.y, s.width, s.height,
                    bg.u0, bg.v0, bg.u1, bg.v1, drawTint, sharp);
        } else {
            // Fallback flat button so it stays clickable/visible without art.
            int flat = pressed ? Color.argb(0xFF, 0x30, 0x10, 0x28)
                    : (hovered ? Color.argb(0xEE, 0x20, 0x18, 0x30)
                    : Color.argb(0xCC, 0x10, 0x10, 0x20));
            r.fillRect(p.x, p.y, s.width, s.height, Color.multiplyAlpha(flat, opacity));
        }

        // Centered icon overlay at its natural size.
        if (iconRegion != null && atlas != null && atlas.has(iconRegion) && tex != null) {
            AtlasRegion ic = atlas.region(iconRegion);
            float ix = p.x + (s.width - ic.pw) * 0.5f;
            float iy = p.y + (s.height - ic.ph) * 0.5f;
            r.texturedRect(tex, ix, iy, ic.pw, ic.ph,
                    ic.u0, ic.v0, ic.u1, ic.v1, drawTint, sharp);
        }

        // Crisp vector arrow overlay, stroked from the button rect so it is
        // symmetric by construction (no downscaled pixel art).
        if (arrow != Arrow.NONE) {
            drawArrow(r, p.x, p.y, s.width, s.height, opacity);
        }
    }

    /**
     * Stroke a tray-style sort arrow centered in the button: a vertical shaft
     * with a chevron head, plus a tray lip the arrow points at. Geometry is
     * derived from the button size, so the three glyphs are pixel-symmetric and
     * stay crisp at any scale. Drawn with {@link Renderer#line}, so it adds no
     * texture binds and no extra shader passes.
     */
    private void drawArrow(Renderer r, float bx, float by, float bw, float bh, float opacity) {
        int ink = Color.multiplyAlpha(ARROW_INK, opacity);
        float cx = bx + bw * 0.5f;
        float cy = by + bh * 0.5f + arrowNudgeY;
        // Arrow body spans ~46% of the button height; the tray lip sits past it.
        float half = bh * 0.23f;
        float headH = bh * 0.16f;
        float headW = bw * 0.18f;
        float th = Math.max(1f, bh * 0.09f);   // stroke thickness ~1px at 11px

        boolean up = (arrow == Arrow.UP || arrow == Arrow.UP_BAR);
        float tipY = up ? cy - half : cy + half; // where the head points
        float tailY = up ? cy + half : cy - half;

        // Shaft.
        r.line(cx, tailY, cx, tipY, ink, th);
        // Chevron head at the tip.
        float backY = up ? tipY + headH : tipY - headH;
        r.line(cx, tipY, cx - headW, backY, ink, th);
        r.line(cx, tipY, cx + headW, backY, ink, th);

        // Tray lip: a horizontal bar drawn behind the arrow's tail (the tray the
        // item is pushed into / pulled out of). DOWN drops into a tray below;
        // UP lifts out of a tray below; UP_BAR adds the same baseline but reads as
        // the hotbar variant via its tail bar — kept distinct so the three
        // buttons differ at a glance while staying symmetric.
        float barW = bw * 0.28f;
        float barGap = headH * 0.6f;
        float barY = (arrow == Arrow.UP) ? cy - half - barGap   // lip above the head
                                         : cy + half + barGap;  // lip below the tail
        r.line(cx - barW, barY, cx + barW, barY, ink, th);
    }

    @Override
    public void handleEvent(Event event) {
        if (disabled || !(event instanceof PointerEvent)) return;
        PointerEvent pe = (PointerEvent) event;
        boolean inside = bounds().contains(pe.x, pe.y);

        switch (pe.type) {
            case MOVE:
            case DRAG:
                setHover(inside);
                break;
            case DOWN:
                if (inside) {
                    pressed = true;
                    redraw();
                    event.consume();
                    event.stopPropagation();
                }
                break;
            case UP:
                if (pressed) {
                    pressed = false;
                    redraw();
                    if (inside && onClick != null) {
                        onClick.onClick();
                        event.consume();
                        event.stopPropagation();
                    }
                }
                break;
            default:
                break;
        }
    }

    private void setHover(boolean now) {
        if (now != hovered) { hovered = now; redraw(); }
    }

    private void redraw() {
        if (context() != null) context().requestRedraw();
    }
}
