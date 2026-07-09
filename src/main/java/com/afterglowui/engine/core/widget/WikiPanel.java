package com.afterglowui.engine.core.widget;

import com.afterglowui.engine.core.SingleChild;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.TextStyle;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.layout.Arrangement;
import com.afterglowui.engine.core.layout.Column;
import com.afterglowui.engine.core.modifier.ModifiedWidget;
import com.afterglowui.engine.core.modifier.Modifier;

import java.util.ArrayList;
import java.util.List;

/**
 * A themed side panel that shows a short "wiki" blurb next to a container screen
 * — a heading plus a list of text lines, wrapped to a fixed width and wrapped in
 * the same nine-slice frame the screen uses. This is the mechanism Luminous's
 * wiki panel is built on; supplying the actual article text is left to the
 * screen (there is no bundled content database).
 *
 * <p>It is a thin composition over {@link NineSlice} + {@link Paragraph}, exposed
 * as one widget so a screen can drop it beside its root with a single call.
 */
public final class WikiPanel extends SingleChild {

    private WikiPanel(Widget content) {
        super(content);
    }

    /**
     * Build a wiki panel.
     *
     * @param atlas    UI atlas (may be null → flat fallback frame)
     * @param themeKey nine-slice theme key (e.g. the screen's assetsKey)
     * @param title    heading text
     * @param lines    body lines (each wrapped to {@code width})
     * @param width    panel content width in logical px
     * @param accent   heading color
     */
    public static WikiPanel of(Atlas atlas, String themeKey, String title,
                               List<String> lines, float width, int accent) {
        Column col = new Column();
        col.arrangement(Arrangement.spacedBy(4));
        col.crossAlign(0f); // left-align text

        List<Widget> kids = new ArrayList<Widget>();
        if (title != null && !title.isEmpty()) {
            kids.add(new Text(title).style(new TextStyle(accent, 1.0f, true, false)));
        }
        if (lines != null) {
            for (String line : lines) {
                Paragraph para = new Paragraph(line)
                        .style(new TextStyle(Color.argb(0xFF, 0xD0, 0xC0, 0xD0), 1.0f, true, false));
                // Constrain each paragraph to the panel width so it wraps.
                kids.add(new ModifiedWidget(para,
                        Modifier.create().width(com.afterglowui.engine.core.geometry.Measure.px(width))));
            }
        }
        col.setChildren(kids);

        // Pad the content, then frame it with the theme's nine-slice (or a flat
        // translucent panel when the atlas/frame is unavailable).
        Widget padded = new ModifiedWidget(col, Modifier.create().padding(8));
        Widget framed;
        if (atlas != null
                && atlas.has("container/" + themeKey + "/frame/corner")
                && atlas.has("container/" + themeKey + "/frame/horizontal")
                && atlas.has("container/" + themeKey + "/frame/vertical")) {
            NineSlice ns = new NineSlice(atlas, themeKey, padded);
            ns.center(Color.argb(0xC0, 0x10, 0x0C, 0x1A));
            framed = ns;
        } else {
            framed = new ModifiedWidget(padded,
                    Modifier.create().background(Color.argb(0xC0, 0x10, 0x0C, 0x1A)));
        }
        return new WikiPanel(framed);
    }
}
