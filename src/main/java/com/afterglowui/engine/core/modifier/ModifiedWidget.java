package com.afterglowui.engine.core.modifier;

import com.afterglowui.engine.core.SingleChild;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.LayoutContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.event.Event;
import com.afterglowui.engine.core.event.PointerEvent;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Rect;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.geometry.Transform;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.graphics.ScissorStack;
import com.afterglowui.engine.core.graphics.TransformStack;

/**
 * Realizes a {@link Modifier} chain as a single node wrapping one child. Applies
 * the chain in a fixed canonical order:
 *
 * <ul>
 *   <li><b>measure</b>: explicit size override → deflate by padding → measure
 *       child → add padding back.</li>
 *   <li><b>layout</b>: apply offset, then place the child inside the padded
 *       content box using the alignment bias.</li>
 *   <li><b>draw</b>: background → push clip (optional) → compose opacity →
 *       draw child.</li>
 *   <li><b>events</b>: hit-test click handler after the child has had its
 *       chance (child consumes first).</li>
 * </ul>
 */
public final class ModifiedWidget extends SingleChild {
    private final Modifier mod;
    private Size childSize = Size.ZERO;

    public ModifiedWidget(Widget child, Modifier mod) {
        super(child);
        this.mod = mod;
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();

        // Deflate available space by padding before measuring the child.
        Constraints inner = c.deflate(mod.horizontalPadding(), mod.verticalPadding());
        Size cs = (child != null) ? child.measure(ctx.withConstraints(inner)) : Size.ZERO;
        this.childSize = cs;

        float contentW = cs.width + mod.horizontalPadding();
        float contentH = cs.height + mod.verticalPadding();

        // Explicit size overrides resolve against available space; null = wrap.
        float w = (mod.width != null) ? mod.width.resolve(c.maxWidth, contentW) : contentW;
        float h = (mod.height != null) ? mod.height.resolve(c.maxHeight, contentH) : contentH;
        if (Float.isNaN(w)) w = contentW;
        if (Float.isNaN(h)) h = contentH;

        return new Size(w, h);
    }

    @Override
    protected void onLayout(LayoutContext ctx) {
        if (child == null) return;
        Position origin = ctx.position();
        Size self = size();

        // Content box = self minus padding, plus offset.
        float boxX = origin.x + mod.padLeft + mod.offsetX;
        float boxY = origin.y + mod.padTop + mod.offsetY;
        float boxW = self.width - mod.horizontalPadding();
        float boxH = self.height - mod.verticalPadding();

        // Align the child within the content box.
        float cx = boxX + mod.alignment.offsetX(boxW, childSize.width);
        float cy = boxY + mod.alignment.offsetY(boxH, childSize.height);
        child.layout(ctx.withPosition(cx, cy));
    }

    /** The drawn rectangle in parent space (own bounds shifted by offset). */
    private Rect visualRect() {
        Position p = position();
        Size self = size();
        return new Rect(p.x + mod.offsetX, p.y + mod.offsetY, self.width, self.height);
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Renderer r = ctx.renderer();
        Rect vis = visualRect();

        // Request this widget's cursor while the pointer is over it. Done in draw
        // (not events) so it tracks plain mouse movement without extra plumbing.
        if (mod.cursor != null && context() != null) {
            float mx = context().mouseX();
            float my = context().mouseY();
            if (vis.contains(mx, my)) {
                context().cursors().request(mod.cursor);
            }
        }

        DrawContext effective = ctx;
        if (mod.opacity < 1f) {
            effective = effective.withOpacity(mod.opacity);
        }

        // Clip in screen space BEFORE the transform: GL scissor ignores the
        // modelview matrix, so pushing it inside a scale/rotate scope would
        // misalign the box with the drawn (transformed) content.
        ScissorStack.Scope clipScope = null;
        if (mod.clip) {
            clipScope = r.scissor().push(vis);
        }

        // Apply scale/rotation about the visual center via the GL transform
        // stack, so both background and child are transformed together.
        TransformStack.Scope scaleScope = null;
        TransformStack.Scope rotateScope = null;
        if (mod.hasTransform()) {
            float px = vis.x + vis.width / 2f;
            float py = vis.y + vis.height / 2f;
            if (mod.scaleX != 1f || mod.scaleY != 1f) {
                scaleScope = r.transforms().scale(mod.scaleX, mod.scaleY, px, py);
            }
            if (mod.rotationDeg != 0f) {
                rotateScope = r.transforms().rotate(mod.rotationDeg, px, py);
            }
        }
        try {
            // Backdrop blur: blur whatever is already drawn behind this rect
            // before painting our (usually translucent) surface over it.
            if (mod.blur != null) {
                float radius = 3f + mod.blur * 6f; // sharpness→radius mapping
                r.effects().backdropBlur(vis.x, vis.y, vis.width, vis.height, radius, 2);
            }
            if (mod.hasBackground) {
                int bg = Color.multiplyAlpha(mod.backgroundColor, effective.opacity());
                r.fillRect(vis.x, vis.y, vis.width, vis.height, bg);
            }
            if (child != null) {
                child.draw(mod.clip ? effective.withClip(vis) : effective);
            }
        } finally {
            if (rotateScope != null) rotateScope.close();
            if (scaleScope != null) scaleScope.close();
            if (clipScope != null) clipScope.close();
        }
    }

    /**
     * Builds the affine transform that maps local (untransformed) space to the
     * on-screen shape, about the visual center. Inverting it maps a screen
     * click back into local space for hit-testing.
     */
    private Transform localTransform() {
        Rect vis = visualRect();
        float px = vis.x + vis.width / 2f;
        float py = vis.y + vis.height / 2f;
        return Transform.compose(0f, 0f, mod.scaleX, mod.scaleY, mod.rotationDeg, px, py);
    }

    @Override
    public void dispatchEvent(Event event) {
        if (isDisposed()) return;
        if (event.isPropagationStopped()) return;

        // Untransformed: delegate to the standard single-child path.
        if (!mod.hasTransform() || !(event instanceof PointerEvent)) {
            super.dispatchEvent(event);
            return;
        }

        // Transformed: map the pointer into local space, dispatch a mapped copy
        // to the child, then propagate its flags back to the real event.
        PointerEvent pe = (PointerEvent) event;
        Transform inv = localTransform().invert();
        float lx = inv.applyX(pe.x, pe.y);
        float ly = inv.applyY(pe.x, pe.y);
        PointerEvent mapped = new PointerEvent(pe.type, lx, ly, pe.button, pe.scroll);

        if (child != null) {
            child.dispatchEvent(mapped);
            if (mapped.isConsumed()) event.consume();
            if (mapped.isPropagationStopped()) { event.stopPropagation(); return; }
        }
        handleClick(mapped, event);
    }

    @Override
    public void handleEvent(Event event) {
        if (!(event instanceof PointerEvent)) return;
        handleClick((PointerEvent) event, event);
    }

    /** Hit-test the click against the (local) visual rect and fire the handler. */
    private void handleClick(PointerEvent local, Event original) {
        if (mod.clickHandler == null) return;
        if (local.type != PointerEvent.Type.DOWN) return;
        if (original.isConsumed()) return;
        if (visualRect().contains(local.x, local.y)) {
            mod.clickHandler.onClick(local);
            original.consume();
            original.stopPropagation();
        }
    }
}
