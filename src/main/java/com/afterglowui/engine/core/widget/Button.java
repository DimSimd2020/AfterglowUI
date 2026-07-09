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
import com.afterglowui.engine.core.graphics.TextStyle;

/**
 * A clickable button with hover / pressed / normal visual states. Self-contained
 * leaf: it measures to its label plus padding, paints a state-colored
 * background, and fires {@link OnClick} when a press is released inside its
 * bounds. State changes mark a redraw via the context.
 */
public class Button extends BaseWidget {
    public interface OnClick {
        void onClick();
    }

    private final String label;
    private OnClick onClick;

    private int bgNormal  = Color.argb(0xCC, 0x10, 0x10, 0x20);
    private int bgHover   = Color.argb(0xEE, 0x20, 0x18, 0x30);
    private int bgPressed = Color.argb(0xFF, 0x30, 0x10, 0x28);
    private int textColor = Color.rgb(0xFF, 0x2D, 0x95);
    private float padH = 10f, padV = 6f;
    private float textScale = 1f;

    private boolean hovered = false;
    private boolean pressed = false;

    public Button(String label, OnClick onClick) {
        this.label = label;
        this.onClick = onClick;
    }

    public Button colors(int normal, int hover, int pressed) {
        this.bgNormal = normal;
        this.bgHover = hover;
        this.bgPressed = pressed;
        return this;
    }

    public Button textColor(int argb) { this.textColor = argb; return this; }
    public Button padding(float h, float v) { this.padH = h; this.padV = v; markNeedsMeasure(); return this; }
    public Button textScale(float s) { this.textScale = s; markNeedsMeasure(); return this; }

    private TextStyle textStyle() {
        return new TextStyle(textColor, textScale, true, true);
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Renderer r = ctx.ui().environment().renderer();
        TextStyle st = textStyle();
        float w = r.textWidth(label, st) + padH * 2f;
        float h = r.textHeight(st) + padV * 2f;
        Constraints c = ctx.constraints();
        return c.constrain(new Size(w, h));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Renderer r = ctx.renderer();
        Position p = position();
        Size s = size();

        // Clickable → request the hand cursor while hovered.
        if (hovered && context() != null) {
            context().cursors().request(com.afterglowui.engine.core.cursor.Cursor.POINTER);
        }

        int bg = pressed ? bgPressed : (hovered ? bgHover : bgNormal);
        r.fillRect(p.x, p.y, s.width, s.height, Color.multiplyAlpha(bg, ctx.opacity()));

        TextStyle st = textStyle().withColor(Color.multiplyAlpha(textColor, ctx.opacity()));
        float cx = p.x + s.width / 2f;
        float cy = p.y + (s.height - r.textHeight(st)) / 2f;
        r.drawText(label, cx, cy, st);
    }

    @Override
    public void handleEvent(Event event) {
        if (!(event instanceof PointerEvent)) return;
        PointerEvent pe = (PointerEvent) event;
        boolean inside = bounds().contains(pe.x, pe.y);

        switch (pe.type) {
            case MOVE:
            case DRAG:
                updateHover(inside);
                break;
            case DOWN:
                if (inside) {
                    pressed = true;
                    requestRedraw();
                    event.consume();
                    event.stopPropagation();
                }
                break;
            case UP:
                if (pressed) {
                    pressed = false;
                    requestRedraw();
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

    private void updateHover(boolean now) {
        if (now != hovered) {
            hovered = now;
            requestRedraw();
        }
    }

    private void requestRedraw() {
        if (context() != null) context().requestRedraw();
    }
}
