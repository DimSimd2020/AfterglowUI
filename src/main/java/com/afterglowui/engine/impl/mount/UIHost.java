package com.afterglowui.engine.impl.mount;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.animation.AnimationManager;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.Environment;
import com.afterglowui.engine.core.context.LayoutContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.context.UIContext;
import com.afterglowui.engine.core.event.Event;
import com.afterglowui.engine.core.event.KeyboardEvent;
import com.afterglowui.engine.core.focus.FocusManager;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.modal.ModalController;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Rect;
import com.afterglowui.engine.core.reactive.Effect;
import com.afterglowui.engine.core.reactive.ReactiveScope;

/**
 * Hosts one widget tree: owns the root, implements {@link UIContext}, coalesces
 * invalidation flags, ticks animations, and runs the per-frame
 * measure→layout→draw pipeline. An {@link Effect} wraps the measure pass so any
 * reactive read during measurement automatically re-flags the tree when a
 * dependency changes — that is the bridge from signals to relayout.
 */
public final class UIHost implements UIContext {
    private final Environment environment;
    private final AnimationManager animations = new AnimationManager();
    private final FocusManager focus = new FocusManager();
    private final ModalController modals = new ModalController();
    private final com.afterglowui.engine.core.cursor.CursorManager cursors =
            new com.afterglowui.engine.core.cursor.CursorManager();
    private Widget root;

    private boolean needsMeasure = true;
    private boolean needsLayout = true;

    private float availableWidth;
    private float availableHeight;
    private float mouseX, mouseY;

    private Effect measureEffect;

    public UIHost(Environment environment) {
        this.environment = environment;
        this.modals.attach(this);
    }

    public void setRoot(Widget root) {
        if (measureEffect != null) {
            measureEffect.dispose();
            measureEffect = null;
        }
        // Discard focus registrations from the previous tree so Tab navigation
        // doesn't walk over Focusables that are no longer mounted.
        focus.reset();
        this.root = root;
        if (root != null) {
            root.attach(this);
        }
        needsMeasure = true;
        needsLayout = true;
    }

    public Widget root() { return root; }

    public AnimationManager animations() { return animations; }

    @Override public Environment environment() { return environment; }
    @Override public FocusManager focus() { return focus; }
    @Override public ModalController modals() { return modals; }
    @Override public com.afterglowui.engine.core.cursor.CursorManager cursors() { return cursors; }

    @Override public void requestMeasure() { needsMeasure = true; needsLayout = true; }
    @Override public void requestLayout() { needsLayout = true; }
    @Override public void requestRedraw() { /* draw happens every frame anyway */ }

    @Override public float mouseX() { return mouseX; }
    @Override public float mouseY() { return mouseY; }

    /** Render one frame at the given viewport size and mouse position. */
    public void render(float width, float height, float mx, float my) {
        this.mouseX = mx;
        this.mouseY = my;
        if (width != availableWidth || height != availableHeight) {
            availableWidth = width;
            availableHeight = height;
            needsMeasure = true;
            needsLayout = true;
        }
        if (root == null) return;

        // Advance animations first; their writes are batched and may set flags.
        animations.tickTo(environment.nowSeconds());

        ReactiveScope.batch(new Runnable() {
            @Override public void run() {
                if (needsMeasure) {
                    runMeasure();
                    needsMeasure = false;
                }
                if (needsLayout) {
                    LayoutContext lc = new LayoutContext(UIHost.this, Position.ZERO);
                    root.layout(lc);
                    needsLayout = false;
                }
                // Modals measure/layout every frame against the viewport (their
                // content is outside the root tree).
                modals.measureLayout(availableWidth, availableHeight);
            }
        });

        Rect viewport = new Rect(0, 0, availableWidth, availableHeight);
        DrawContext dc = new DrawContext(this, environment.renderer(), viewport, 1f, null);
        // Hovered widgets request their cursor during draw; clear last frame's
        // winner first so a stale shape doesn't persist after the mouse moves off.
        cursors.reset();
        root.draw(dc);
        // Modal overlays paint above the base tree.
        modals.draw(dc);
    }

    private void runMeasure() {
        // Wrap the measure pass in an effect so reactive reads during measuring
        // re-flag the tree when they change (signals → relayout bridge).
        if (measureEffect != null) {
            measureEffect.dispose();
        }
        measureEffect = Effect.create(new com.afterglowui.engine.core.reactive.EffectBody() {
            @Override public void run(EffectScope scope) {
                Constraints c = Constraints.loose(availableWidth, availableHeight);
                MeasureContext mc = new MeasureContext(UIHost.this, c);
                root.measure(mc);
            }
        });
    }

    /** Feed a UI event into the tree. Keyboard events route to the focused
     *  widget (with Tab handled as focus navigation); other events traverse the
     *  whole tree from the root. */
    public void dispatch(Event event) {
        if (root == null) return;

        // Modals are exclusive: while any is open it captures all input.
        if (!modals.isEmpty()) {
            modals.dispatch(event);
            return;
        }

        if (event instanceof KeyboardEvent) {
            KeyboardEvent ke = (KeyboardEvent) event;
            // Tab (LWJGL key 15) moves focus instead of being delivered.
            if (ke.keyCode == 15) { // Tab
                boolean shiftDown = org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LSHIFT)
                        || org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RSHIFT);
                if (shiftDown) {
                    focus.movePrevious();
                } else {
                    focus.moveNext();
                }
                event.consume();
                return;
            }
            if (focus.focused() instanceof Widget) {
                ((Widget) focus.focused()).handleEvent(event);
                if (event.isConsumed()) return;
            }
        }
        root.dispatchEvent(event);
    }
}
