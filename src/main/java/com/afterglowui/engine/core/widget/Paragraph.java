package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.BaseWidget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.graphics.TextStyle;
import com.afterglowui.engine.core.reactive.Constant;
import com.afterglowui.engine.core.reactive.Readable;

import java.util.List;

/**
 * Multi-line text leaf. Wraps its content to the available width during measure
 * (honoring explicit newlines), reports the wrapped block size, and draws line
 * by line. Content is a {@link Readable} so it can be bound to a signal.
 */
public class Paragraph extends BaseWidget {
    private Readable<String> content;
    private TextStyle style = TextStyle.DEFAULT;
    private float lineSpacing = 1f;       // extra px between lines
    private List<String> wrapped;          // cached from last measure

    public Paragraph(Readable<String> content) {
        this.content = content;
    }

    public Paragraph(String content) {
        this.content = Constant.of(content);
    }

    public Paragraph style(TextStyle style) {
        this.style = style;
        markNeedsMeasure();
        return this;
    }

    public Paragraph color(int argb) {
        this.style = this.style.withColor(argb);
        markNeedsMeasure();
        return this;
    }

    public Paragraph lineSpacing(float px) {
        this.lineSpacing = px;
        markNeedsMeasure();
        return this;
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Renderer r = ctx.ui().environment().renderer();
        Constraints c = ctx.constraints();
        String text = content.get(); // tracked → re-wrap on change

        float maxWidth = c.hasBoundedWidth() ? c.maxWidth : Float.MAX_VALUE;
        this.wrapped = r.wrapText(text, maxWidth, style);

        float lineH = r.textHeight(style);
        float widest = 0f;
        for (String line : wrapped) {
            float w = r.textWidth(line, style);
            if (w > widest) widest = w;
        }
        int n = wrapped.size();
        float totalH = n * lineH + Math.max(0, n - 1) * lineSpacing;
        return new Size(widest, totalH);
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        if (wrapped == null) return;
        Renderer r = ctx.renderer();
        Position p = position();
        float lineH = r.textHeight(style);
        TextStyle drawStyle = style.withColor(Color.multiplyAlpha(style.color, ctx.opacity()));

        float y = p.y;
        for (String line : wrapped) {
            float x = drawStyle.centered ? p.x + size().width / 2f : p.x;
            r.drawText(line, x, y, drawStyle);
            y += lineH + lineSpacing;
        }
    }
}
