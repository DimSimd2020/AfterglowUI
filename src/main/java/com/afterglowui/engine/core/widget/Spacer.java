package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.BaseWidget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.geometry.Size;

/**
 * Empty leaf that occupies a fixed amount of space. Useful as a flexible gap or
 * a sized blank in a layout.
 */
public class Spacer extends BaseWidget {
    private final float width;
    private final float height;

    public Spacer(float width, float height) {
        this.width = width;
        this.height = height;
    }

    public static Spacer of(float width, float height) {
        return new Spacer(width, height);
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        return new Size(width, height);
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        // nothing to draw
    }
}
