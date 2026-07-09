package com.afterglowui.engine.core.modifier;

import com.afterglowui.engine.core.event.PointerEvent;
import com.afterglowui.engine.core.geometry.Measure;
import com.afterglowui.engine.core.layout.Alignment;

/**
 * An immutable, fluent chain of visual/layout adjustments applied to a single
 * widget — the flat-chain model (one accumulating value) rather than Luminous's
 * tree of wrapper widgets. Each builder method returns a derived copy, so a
 * chain reads declaratively:
 *
 * <pre>{@code
 * Modifier.create()
 *     .size(120, Measure.wrapContent())
 *     .padding(6)
 *     .background(0xCC101020)
 *     .onClick(e -> ...)
 * }</pre>
 *
 * The whole chain is realized by exactly one {@link ModifiedWidget} node,
 * applied in a fixed canonical order (size → padding → align/offset for
 * layout; transform → background → clip/opacity → child for draw). Builder
 * methods clone-then-set a single field, so the chain stays cheap and adding
 * new properties does not disturb existing ones.
 */
public final class Modifier {
    public interface ClickHandler {
        void onClick(PointerEvent event);
    }

    // Sizing (null = wrap content on that axis)
    Measure width;
    Measure height;

    // Insets
    float padLeft, padTop, padRight, padBottom;

    // Translation applied at layout time
    float offsetX, offsetY;

    // Affine transform (scale about center + rotation); applied at draw and
    // inverted for hit-testing so clicks land on the visually-transformed shape.
    float scaleX = 1f, scaleY = 1f;
    float rotationDeg = 0f;

    // Child alignment within the (possibly larger) content box
    Alignment alignment = Alignment.TOP_LEFT;

    // Visuals
    int backgroundColor;       // 0 = none
    boolean hasBackground;
    float opacity = 1f;        // 1 = opaque
    boolean clip;

    // Offscreen blur: sharpness of the backdrop blur applied behind this widget.
    // null = no blur. 0..1 = soft..crisp (passed to the blur backend).
    Float blur;

    // Interaction
    ClickHandler clickHandler;

    // Cursor shape requested while the pointer is over this widget (null = none).
    com.afterglowui.engine.core.cursor.Cursor cursor;

    private Modifier() { }

    private Modifier(Modifier src) {
        this.width = src.width;
        this.height = src.height;
        this.padLeft = src.padLeft;
        this.padTop = src.padTop;
        this.padRight = src.padRight;
        this.padBottom = src.padBottom;
        this.offsetX = src.offsetX;
        this.offsetY = src.offsetY;
        this.scaleX = src.scaleX;
        this.scaleY = src.scaleY;
        this.rotationDeg = src.rotationDeg;
        this.alignment = src.alignment;
        this.backgroundColor = src.backgroundColor;
        this.hasBackground = src.hasBackground;
        this.opacity = src.opacity;
        this.clip = src.clip;
        this.blur = src.blur;
        this.clickHandler = src.clickHandler;
        this.cursor = src.cursor;
    }

    public static Modifier create() {
        return new Modifier();
    }

    private Modifier copy() {
        return new Modifier(this);
    }

    public Modifier width(Measure w)  { Modifier m = copy(); m.width = w; return m; }
    public Modifier height(Measure h) { Modifier m = copy(); m.height = h; return m; }

    public Modifier size(Measure w, Measure h) {
        Modifier m = copy(); m.width = w; m.height = h; return m;
    }

    public Modifier size(float w, float h) {
        return size(Measure.px(w), Measure.px(h));
    }

    public Modifier fillWidth()  { return width(Measure.fill()); }
    public Modifier fillHeight() { return height(Measure.fill()); }

    public Modifier padding(float all) {
        Modifier m = copy();
        m.padLeft = m.padTop = m.padRight = m.padBottom = all;
        return m;
    }

    public Modifier padding(float horizontal, float vertical) {
        Modifier m = copy();
        m.padLeft = m.padRight = horizontal;
        m.padTop = m.padBottom = vertical;
        return m;
    }

    public Modifier padding(float left, float top, float right, float bottom) {
        Modifier m = copy();
        m.padLeft = left; m.padTop = top; m.padRight = right; m.padBottom = bottom;
        return m;
    }

    public Modifier offset(float dx, float dy) {
        Modifier m = copy(); m.offsetX = dx; m.offsetY = dy; return m;
    }

    public Modifier scale(float s) {
        Modifier m = copy(); m.scaleX = s; m.scaleY = s; return m;
    }

    public Modifier scale(float sx, float sy) {
        Modifier m = copy(); m.scaleX = sx; m.scaleY = sy; return m;
    }

    public Modifier rotate(float degrees) {
        Modifier m = copy(); m.rotationDeg = degrees; return m;
    }

    public Modifier align(Alignment a) {
        Modifier m = copy(); m.alignment = a; return m;
    }

    public Modifier background(int argb) {
        Modifier m = copy(); m.backgroundColor = argb; m.hasBackground = true; return m;
    }

    public Modifier opacity(float o) {
        Modifier m = copy();
        m.opacity = o < 0f ? 0f : (o > 1f ? 1f : o);
        return m;
    }

    public Modifier clip() {
        Modifier m = copy(); m.clip = true; return m;
    }

    public Modifier blur(float sharpness) {
        Modifier m = copy(); m.blur = sharpness; return m;
    }

    public Modifier onClick(ClickHandler handler) {
        Modifier m = copy(); m.clickHandler = handler; return m;
    }

    /** Request a pointer shape while the mouse is over this widget. */
    public Modifier cursor(com.afterglowui.engine.core.cursor.Cursor c) {
        Modifier m = copy(); m.cursor = c; return m;
    }

    float horizontalPadding() { return padLeft + padRight; }
    float verticalPadding()   { return padTop + padBottom; }

    boolean hasTransform() {
        return scaleX != 1f || scaleY != 1f || rotationDeg != 0f;
    }
}
