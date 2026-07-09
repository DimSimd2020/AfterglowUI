package com.scryui.engine.dsl;

import com.scryui.engine.core.Widget;
import com.scryui.engine.core.layout.Alignment;
import com.scryui.engine.core.layout.Arrangement;
import com.scryui.engine.core.layout.Box;
import com.scryui.engine.core.layout.Column;
import com.scryui.engine.core.layout.Row;
import com.scryui.engine.core.modifier.ModifiedWidget;
import com.scryui.engine.core.modifier.Modifier;
import com.scryui.engine.core.reactive.Readable;
import com.scryui.engine.core.image.Atlas;
import com.scryui.engine.core.widget.Button;
import com.scryui.engine.core.widget.ImageView;
import com.scryui.engine.core.widget.Paragraph;
import com.scryui.engine.core.widget.Spacer;
import com.scryui.engine.core.widget.Text;
import com.scryui.engine.core.widget.TextField;

import java.util.Arrays;
import java.util.List;

/**
 * Thin fluent facade over the engine's widget constructors. Deliberately
 * minimal — this is the seam the richer public API will be designed on top of.
 * It provides just enough to compose trees readably:
 *
 * <pre>{@code
 * UI.column(Arrangement.spacedBy(4), Alignment.CENTER,
 *     UI.text("Hello"),
 *     UI.modify(UI.text("Boxed"), Modifier.create().padding(6).background(0xCC101020))
 * );
 * }</pre>
 */
public final class UI {
    private UI() { }

    // ---- Leaves ----

    public static Text text(String content) {
        return new Text(content);
    }

    public static Text text(Readable<String> content) {
        return new Text(content);
    }

    public static Spacer spacer(float w, float h) {
        return Spacer.of(w, h);
    }

    public static Paragraph paragraph(String content) {
        return new Paragraph(content);
    }

    public static Paragraph paragraph(Readable<String> content) {
        return new Paragraph(content);
    }

    public static Button button(String label, Button.OnClick onClick) {
        return new Button(label, onClick);
    }

    public static TextField textField() {
        return new TextField();
    }

    public static ImageView image(com.scryui.engine.core.graphics.Texture texture) {
        return new ImageView(texture);
    }

    public static ImageView image(Atlas atlas, String region) {
        return new ImageView(atlas, region);
    }

    public static ImageView image(Atlas atlas, Readable<String> region) {
        return new ImageView(atlas, region);
    }

    // ---- Containers ----

    public static Box box(Alignment alignment, Widget... children) {
        Box b = new Box();
        b.align(alignment);
        b.setChildren(Arrays.asList(children));
        return b;
    }

    public static Column column(Arrangement arrangement, Alignment crossAlign, Widget... children) {
        Column c = new Column();
        c.arrangement(arrangement);
        c.crossAlign(crossAlign == null ? 0f : crossAlign.biasX);
        c.setChildren(Arrays.asList(children));
        return c;
    }

    public static Column column(Widget... children) {
        Column c = new Column();
        c.setChildren(Arrays.asList(children));
        return c;
    }

    public static Row row(Arrangement arrangement, Alignment crossAlign, Widget... children) {
        Row r = new Row();
        r.arrangement(arrangement);
        r.crossAlign(crossAlign == null ? 0f : crossAlign.biasY);
        r.setChildren(Arrays.asList(children));
        return r;
    }

    public static Row row(Widget... children) {
        Row r = new Row();
        r.setChildren(Arrays.asList(children));
        return r;
    }

    // ---- Modifiers ----

    /** Wrap a widget with a modifier chain (flat: one wrapper node). */
    public static Widget modify(Widget widget, Modifier modifier) {
        return new ModifiedWidget(widget, modifier);
    }

    public static List<Widget> list(Widget... widgets) {
        return Arrays.asList(widgets);
    }
}
