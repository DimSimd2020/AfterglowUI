package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.BaseWidget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.graphics.TextStyle;
import com.afterglowui.engine.core.reactive.Constant;
import com.afterglowui.engine.core.reactive.Readable;

/**
 * Single-line text leaf. The content is a {@link Readable}, so binding a signal
 * makes the label update reactively; pass a plain string for a constant. The
 * label measures to the rendered text extent and applies inherited draw
 * opacity to its color.
 */
public class Text extends BaseWidget {
    private Readable<String> content;
    private TextStyle style = TextStyle.DEFAULT;

    public Text(Readable<String> content) {
        this.content = content;
    }

    public Text(String content) {
        this.content = Constant.of(content);
    }

    public Text style(TextStyle style) {
        this.style = style;
        markNeedsMeasure();
        return this;
    }

    public Text color(int argb) {
        this.style = this.style.withColor(argb);
        markNeedsMeasure();
        return this;
    }

    public Text scale(float scale) {
        this.style = this.style.withScale(scale);
        markNeedsMeasure();
        return this;
    }

    public void setContent(Readable<String> content) {
        this.content = content;
        markNeedsMeasure();
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Renderer r = ctx.ui().environment().renderer();
        String s = content.get(); // tracked read → relayout when it changes
        return new Size(r.textWidth(s, style), r.textHeight(style));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Renderer r = ctx.renderer();
        Position p = position();
        // Compose inherited opacity into the text color.
        TextStyle drawStyle = style.withColor(Color.multiplyAlpha(style.color, ctx.opacity()));
        r.drawText(content.peek(), p.x, p.y, drawStyle);
    }
}
