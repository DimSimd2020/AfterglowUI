package com.afterglowui.engine.core.modal;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.LayoutContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.context.UIContext;
import com.afterglowui.engine.core.event.Event;
import com.afterglowui.engine.core.event.PointerEvent;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Rect;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.layout.Alignment;

import java.util.ArrayList;
import java.util.List;

/**
 * A stack of modal overlays drawn above the main tree. The mount layer calls
 * {@link #measureLayout}/{@link #draw} after the root each frame and routes
 * events through {@link #dispatch} first. The top modal captures all input: a
 * scrim fills the viewport (optionally dismissing on click), and events below
 * it never reach the base tree.
 */
public final class ModalController {
    private final List<Modal> stack = new ArrayList<Modal>();
    private UIContext ui;
    private float viewportW, viewportH;
    private Alignment alignment = Alignment.CENTER;

    public void attach(UIContext ui) {
        this.ui = ui;
    }

    public void setAlignment(Alignment a) {
        this.alignment = a;
    }

    public void push(Modal modal) {
        stack.add(modal);
        if (ui != null && modal.content != null) {
            modal.content.attach(ui);
            ui.requestMeasure();
        }
    }

    public void push(Widget content) {
        push(Modal.of(content));
    }

    public void pop() {
        if (!stack.isEmpty()) {
            stack.remove(stack.size() - 1);
            if (ui != null) ui.requestRedraw();
        }
    }

    public boolean isEmpty() {
        return stack.isEmpty();
    }

    public int depth() {
        return stack.size();
    }

    /** Measure + position every modal's content centered in the viewport. */
    public void measureLayout(float width, float height) {
        this.viewportW = width;
        this.viewportH = height;
        if (stack.isEmpty()) return;

        Constraints loose = Constraints.loose(width, height);
        for (Modal m : stack) {
            if (m.content == null) continue;
            MeasureContext mc = new MeasureContext(ui, loose);
            Size s = m.content.measure(mc);
            float x = alignment.offsetX(width, s.width);
            float y = alignment.offsetY(height, s.height);
            m.content.layout(new LayoutContext(ui, Position.of(x, y)));
        }
    }

    /** Draw each modal: scrim, then its content, bottom to top. */
    public void draw(DrawContext baseCtx) {
        if (stack.isEmpty()) return;
        Rect viewport = new Rect(0, 0, viewportW, viewportH);
        for (Modal m : stack) {
            baseCtx.renderer().fillRect(0, 0, viewportW, viewportH, m.scrimColor);
            if (m.content != null) {
                m.content.draw(baseCtx.withClip(viewport));
            }
        }
    }

    /**
     * Route an event to the top modal only. Returns true if the modal layer
     * consumed it, so the host should not pass it to the base tree.
     */
    public boolean dispatch(Event event) {
        if (stack.isEmpty()) return false;
        Modal top = stack.get(stack.size() - 1);

        if (top.content != null) {
            top.content.dispatchEvent(event);
            if (event.isConsumed() || event.isPropagationStopped()) {
                return true;
            }
        }

        // Click on the scrim (outside content): optionally dismiss; always
        // capture so it never falls through to the base tree.
        if (event instanceof PointerEvent) {
            PointerEvent pe = (PointerEvent) event;
            if (pe.type == PointerEvent.Type.DOWN) {
                boolean insideContent = top.content != null
                        && top.content.bounds().contains(pe.x, pe.y);
                if (!insideContent && top.dismissOnScrim) {
                    pop();
                }
                event.consume();
            }
        }
        // The top modal is exclusive: capture everything while it is open.
        return true;
    }
}
