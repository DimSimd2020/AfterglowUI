package com.afterglowui.engine.core.modal;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.graphics.Color;

/**
 * One entry on the modal stack: the overlay widget plus how its backdrop scrim
 * should look and whether clicking the scrim dismisses it.
 */
public final class Modal {
    public final Widget content;
    public final int scrimColor;        // ARGB backdrop behind the content
    public final boolean dismissOnScrim;

    public Modal(Widget content, int scrimColor, boolean dismissOnScrim) {
        this.content = content;
        this.scrimColor = scrimColor;
        this.dismissOnScrim = dismissOnScrim;
    }

    public static Modal of(Widget content) {
        return new Modal(content, Color.argb(0xB0, 0, 0, 0), true);
    }

    public Modal scrim(int argb) {
        return new Modal(content, argb, dismissOnScrim);
    }

    public Modal dismissOnScrim(boolean v) {
        return new Modal(content, scrimColor, v);
    }
}
