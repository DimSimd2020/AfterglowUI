package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.BaseWidget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.context.UIContext;
import com.afterglowui.engine.core.event.Event;
import com.afterglowui.engine.core.event.KeyboardEvent;
import com.afterglowui.engine.core.event.PointerEvent;
import com.afterglowui.engine.core.focus.Focusable;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.graphics.TextStyle;
import com.afterglowui.engine.core.reactive.Signal;
import com.afterglowui.engine.core.reactive.Writable;

/**
 * Single-line editable text field. Implements {@link Focusable} so the
 * {@link com.afterglowui.engine.core.focus.FocusManager} routes keyboard events here
 * when active; clicking it requests focus. Its text is exposed as a reactive
 * {@link Writable} so other widgets can observe edits. Draws a caret while
 * focused and a placeholder while empty.
 */
public class TextField extends BaseWidget implements Focusable {
    private final Signal<String> text = Signal.of("");
    private String placeholder = "";
    private int tabIndex = 0;
    private boolean enabled = true;

    private int textColor = Color.WHITE;
    private int placeholderColor = Color.argb(0xFF, 0x80, 0x80, 0x90);
    private int caretColor = Color.rgb(0xFF, 0x2D, 0x95);
    private int bgColor = Color.argb(0xCC, 0x08, 0x08, 0x12);
    private int borderColor = Color.argb(0xFF, 0x40, 0x20, 0x38);
    private float padH = 4f, padV = 3f;
    private float minWidth = 80f;

    private boolean focused = false;
    private int caret = 0;

    public TextField() { }

    public TextField placeholder(String text) { this.placeholder = text; return this; }
    public TextField tabIndex(int i) { this.tabIndex = i; return this; }
    public TextField enabled(boolean e) { this.enabled = e; return this; }
    public TextField minWidth(float w) { this.minWidth = w; markNeedsMeasure(); return this; }
    public TextField colors(int bg, int border, int text) {
        this.bgColor = bg; this.borderColor = border; this.textColor = text; return this;
    }

    /** Reactive text value: observe or set externally. */
    public Writable<String> value() {
        return text;
    }

    public String getText() {
        return text.peek();
    }

    public void setText(String s) {
        text.set(s == null ? "" : s);
        caret = text.peek().length();
        markNeedsMeasure();
    }

    @Override
    public void attach(UIContext context) {
        super.attach(context);
        context.focus().register(this);
    }

    // ---- Focusable ----

    @Override public int tabIndex() { return tabIndex; }
    @Override public boolean focusable() { return enabled; }
    @Override public void onFocusGained() { focused = true; redraw(); }
    @Override public void onFocusLost() { focused = false; redraw(); }

    // ---- Layout ----

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Renderer r = ctx.ui().environment().renderer();
        TextStyle st = TextStyle.DEFAULT;
        float h = r.textHeight(st) + padV * 2f;
        Constraints c = ctx.constraints();
        float w = c.hasBoundedWidth() ? Math.max(minWidth, c.maxWidth) : minWidth;
        return c.constrain(new Size(w, h));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Renderer r = ctx.renderer();
        Position p = position();
        Size s = size();
        float op = ctx.opacity();

        r.fillRect(p.x, p.y, s.width, s.height, Color.multiplyAlpha(bgColor, op));
        int border = focused ? caretColor : borderColor;
        r.strokeRect(p.x, p.y, s.width, s.height, Color.multiplyAlpha(border, op), 1f);

        // Editable text → request the I-beam cursor while hovered.
        if (enabled && context() != null) {
            float mx = context().mouseX(), my = context().mouseY();
            if (mx >= p.x && mx < p.x + s.width && my >= p.y && my < p.y + s.height) {
                context().cursors().request(com.afterglowui.engine.core.cursor.Cursor.TEXT);
            }
        }

        String content = text.peek();
        TextStyle st = TextStyle.DEFAULT;
        float tx = p.x + padH;
        float ty = p.y + (s.height - r.textHeight(st)) / 2f;

        if (content.isEmpty() && !focused) {
            r.drawText(placeholder, tx, ty,
                    st.withColor(Color.multiplyAlpha(placeholderColor, op)));
        } else {
            r.drawText(content, tx, ty, st.withColor(Color.multiplyAlpha(textColor, op)));
        }

        // Blinking caret while focused.
        if (focused) {
            boolean on = (System.currentTimeMillis() / 500L) % 2L == 0L;
            if (on) {
                String beforeCaret = content.substring(0, Math.min(caret, content.length()));
                float caretX = tx + r.textWidth(beforeCaret, st);
                r.fillRect(caretX, ty, 1f, r.textHeight(st), Color.multiplyAlpha(caretColor, op));
            }
        }
    }

    // ---- Input ----

    @Override
    public void handleEvent(Event event) {
        if (!enabled) return;
        if (event instanceof PointerEvent) {
            PointerEvent pe = (PointerEvent) event;
            if (pe.type == PointerEvent.Type.DOWN && bounds().contains(pe.x, pe.y)) {
                if (context() != null) context().focus().requestFocus(this);
                caret = text.peek().length();
                event.consume();
                event.stopPropagation();
            }
            return;
        }
        if (event instanceof KeyboardEvent && focused) {
            handleKey((KeyboardEvent) event);
        }
    }

    private void handleKey(KeyboardEvent ke) {
        String content = text.peek();
        switch (ke.keyCode) {
            case 14: // Backspace
                if (caret > 0) {
                    text.set(content.substring(0, caret - 1) + content.substring(caret));
                    caret--;
                }
                break;
            case 211: // Delete
                if (caret < content.length()) {
                    text.set(content.substring(0, caret) + content.substring(caret + 1));
                }
                break;
            case 203: // Left arrow
                if (caret > 0) caret--;
                break;
            case 205: // Right arrow
                if (caret < content.length()) caret++;
                break;
            case 199: // Home
                caret = 0;
                break;
            case 207: // End
                caret = content.length();
                break;
            default:
                // Printable character.
                char ch = ke.character;
                if (ch >= 32 && ch != 127) {
                    text.set(content.substring(0, caret) + ch + content.substring(caret));
                    caret++;
                }
                break;
        }
        ke.consume();
        markNeedsMeasure();
    }

    private void redraw() {
        if (context() != null) context().requestRedraw();
    }
}
