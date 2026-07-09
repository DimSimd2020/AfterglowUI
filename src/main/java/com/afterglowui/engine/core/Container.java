package com.afterglowui.engine.core;

import com.afterglowui.engine.core.context.UIContext;
import com.afterglowui.engine.core.event.Event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base for widgets with multiple children. Owns the child list, propagates
 * attach/parent wiring, and dispatches events to children topmost-first
 * (reverse paint order) so the visually-on-top child gets the first chance to
 * consume. Subclasses (layout containers) implement measure/layout/draw.
 */
public abstract class Container extends BaseWidget {
    protected final List<Widget> children = new ArrayList<Widget>();

    public void setChildren(List<? extends Widget> newChildren) {
        for (Widget w : children) {
            w.dispose();
            w.setParent(null);
        }
        children.clear();
        for (Widget w : newChildren) {
            if (w == null || w.isDisposed()) continue;
            children.add(w);
            w.setParent(this);
            if (context() != null) {
                w.attach(context());
            }
        }
        markNeedsMeasure();
    }

    public void addChild(Widget child) {
        if (child.isDisposed()) return;
        if (child.parent() != null && child.parent() != this) return;
        children.add(child);
        child.setParent(this);
        if (context() != null) {
            child.attach(context());
        }
        markNeedsMeasure();
    }

    public void removeChild(Widget child) {
        if (children.contains(child)) {
            child.dispose();
            child.setParent(null);
            children.remove(child);
            markNeedsMeasure();
        }
    }

    public List<Widget> children() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public void attach(UIContext context) {
        super.attach(context);
        for (Widget child : children) {
            if (!child.isDisposed()) {
                child.attach(context);
            }
        }
    }

    @Override
    protected void onDispose() {
        for (Widget child : children) {
            child.dispose();
        }
        children.clear();
    }

    @Override
    public void dispatchEvent(Event event) {
        if (isDisposed()) return;
        if (event.isPropagationStopped()) return;
        // Topmost child first (children are in paint order, so iterate reversed).
        for (int i = children.size() - 1; i >= 0; i--) {
            children.get(i).dispatchEvent(event);
            if (event.isPropagationStopped()) {
                return;
            }
        }
        handleEvent(event);
    }
}
