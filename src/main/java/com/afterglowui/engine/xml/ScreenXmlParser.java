package com.afterglowui.engine.xml;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.TextStyle;
import com.afterglowui.engine.core.geometry.Measure;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.layout.Alignment;
import com.afterglowui.engine.core.layout.Arrangement;
import com.afterglowui.engine.core.layout.Box;
import com.afterglowui.engine.core.layout.Column;
import com.afterglowui.engine.core.layout.Row;
import com.afterglowui.engine.core.modifier.ModifiedWidget;
import com.afterglowui.engine.core.modifier.Modifier;
import com.afterglowui.engine.core.widget.Bar;
import com.afterglowui.engine.core.widget.Button;
import com.afterglowui.engine.core.widget.ImageView;
import com.afterglowui.engine.core.widget.NineSlice;
import com.afterglowui.engine.core.widget.Text;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses a screen XML (the format the HTML editor exports) into a
 * {@link ScreenDefinition} with a built widget tree. Images/bars/slots resolve
 * against a runtime {@link Atlas}. Button {@code action="..."} attributes are
 * dispatched through a pluggable {@link ActionBinder} so game code can wire
 * behavior without the parser knowing about it.
 *
 * <p>Uses the JDK's built-in DOM parser — no external XML dependency.
 */
public final class ScreenXmlParser {

    /** Maps an {@code action} string from a button to a runnable behavior. */
    public interface ActionBinder {
        void run(String action);
    }

    private final Atlas atlas;
    private final ActionBinder actions;

    // Bars live in a separate pre-packed sheet (bar_assets.png) with sub-regions
    // like "energy_fill"; the main runtime atlas can't express those. When set,
    // <bar> resolves against this atlas instead of the main one.
    private Atlas barAtlas;

    public ScreenXmlParser(Atlas atlas, ActionBinder actions) {
        this.atlas = atlas;
        this.actions = actions;
    }

    /** Supply the dedicated bar-fill atlas (built from bar_assets.png.regions).
     *  Returns this for chaining. */
    public ScreenXmlParser barAtlas(Atlas barAtlas) {
        this.barAtlas = barAtlas;
        return this;
    }

    public ScreenDefinition parse(InputStream xml) {
        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            // Harden against XXE: this is local content, but be safe by default.
            dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            dbf.setExpandEntityReferences(false);
            DocumentBuilder db = dbf.newDocumentBuilder();
            Document doc = db.parse(xml);
            Element screen = doc.getDocumentElement();
            return parseScreen(screen);
        } catch (Exception e) {
            System.err.println("[AfterglowUI] Failed to parse screen XML: " + e);
            return ScreenDefinition.empty();
        }
    }

    private ScreenDefinition parseScreen(Element screen) {
        int width = intAttr(screen, "width", 200);
        int height = intAttr(screen, "height", 180);

        float blur = 0f;
        int glow = Color.rgb(0xFF, 0x2D, 0x95);
        float glowAlpha = 0f;

        Widget root = null;
        for (Element child : childElements(screen)) {
            String tag = child.getTagName();
            if ("backdrop".equals(tag)) {
                blur = floatAttr(child, "blur", 0f);
                glow = colorAttr(child, "glow", glow);
                glowAlpha = floatAttr(child, "glowAlpha", 0f);
            } else if (root == null) {
                root = buildWidget(child);
            }
        }
        return new ScreenDefinition(width, height, blur, glow, glowAlpha, root);
    }

    /** Build a widget from one element node, recursing into children. */
    private Widget buildWidget(Element el) {
        String tag = el.getTagName();
        if ("panel".equals(tag)) {
            return buildContainerWithModifier(el, new Box());
        } else if ("column".equals(tag)) {
            Column c = new Column();
            applyLinear(el, c);
            c.setChildren(buildChildren(el));
            return wrapModifiers(el, c);
        } else if ("row".equals(tag)) {
            Row r = new Row();
            applyLinear(el, r);
            r.setChildren(buildChildren(el));
            return wrapModifiers(el, r);
        } else if ("box".equals(tag)) {
            Box b = new Box();
            b.align(alignAttr(el, "align", Alignment.TOP_LEFT));
            b.setChildren(buildChildren(el));
            return wrapModifiers(el, b);
        } else if ("text".equals(tag)) {
            return buildText(el);
        } else if ("image".equals(tag)) {
            return buildImage(el);
        } else if ("bar".equals(tag)) {
            return buildBar(el);
        } else if ("slot".equals(tag)) {
            return buildSlot(el);
        } else if ("button".equals(tag)) {
            return buildButton(el);
        }
        return null;
    }

    private Widget buildContainerWithModifier(Element el, Box box) {
        box.align(alignAttr(el, "align", Alignment.CENTER));
        box.setChildren(buildChildren(el));

        // A panel with a known theme draws a real nine-slice frame around its
        // content (Luminous-style), instead of just a flat background rectangle.
        String theme = attr(el, "theme", null);
        if (theme != null && atlas.has("container/" + theme + "/frame/corner")) {
            NineSlice framed = new NineSlice(atlas, theme, box);
            if (el.hasAttribute("background")) {
                framed.center(colorAttr(el, "background", 0));
            }
            // The frame itself supplies padding+background, so don't re-apply
            // those via wrapModifiers — only pass through positional/size attrs.
            return wrapModifiersExcept(el, framed, "background", "padding");
        }
        return wrapModifiers(el, box);
    }

    private List<Widget> buildChildren(Element el) {
        List<Widget> out = new ArrayList<Widget>();
        for (Element child : childElements(el)) {
            Widget w = buildWidget(child);
            if (w != null) out.add(w);
        }
        return out;
    }

    private void applyLinear(Element el, com.afterglowui.engine.core.layout.LinearContainer c) {
        float gap = floatAttr(el, "gap", 0f);
        if (gap > 0f) c.gap(gap);
        c.arrangement(arrangementAttr(el, "arrange", Arrangement.start()));
        Alignment a = alignAttr(el, "align", Alignment.TOP_LEFT);
        // For a column the cross axis is horizontal → use biasX; row → biasY.
        c.crossAlign(c instanceof Column ? a.biasX : a.biasY);
    }

    private Widget buildText(Element el) {
        String content = attr(el, "content", "");
        int color = colorAttr(el, "color", Color.WHITE);
        float scale = floatAttr(el, "scale", 1f);
        boolean shadow = boolAttr(el, "shadow", true);
        boolean centered = boolAttr(el, "centered", false);
        Text t = new Text(content).style(new TextStyle(color, scale, shadow, centered));
        return wrapModifiers(el, t);
    }

    private Widget buildImage(Element el) {
        String element = attr(el, "element", null);
        if (element == null || !atlas.has(element)) {
            return null;
        }
        ImageView iv = new ImageView(atlas, element);
        String size = attr(el, "size", null);
        if (size != null) {
            float[] wh = parseFloats(size, 2);
            if (wh != null) iv.size(wh[0], wh[1]);
        }
        iv.tint(colorAttr(el, "tint", Color.WHITE));
        return wrapModifiers(el, iv);
    }

    private Widget buildBar(Element el) {
        String name = attr(el, "element", "energy");
        // bar_assets.png.regions names fills exactly "<name>_fill".
        String fillRegion = name.endsWith("_fill") ? name : name + "_fill";
        float progress = floatAttr(el, "progress", 0f);
        Atlas a = barAtlas != null ? barAtlas : atlas;
        Bar bar = new Bar(a, fillRegion, progress);
        float w = floatAttr(el, "width", 129f);
        float h = floatAttr(el, "height", 5f);
        bar.size(w, h);
        bar.direction(directionAttr(el, "direction", Bar.Direction.L2R));
        return wrapModifiers(el, bar);
    }

    private Widget buildSlot(Element el) {
        String kind = attr(el, "kind", "default");
        String region = "ui/container/slot/" + kind;
        if (!atlas.has(region)) {
            region = "ui/container/slot/default";
        }
        ImageView iv = new ImageView(atlas, region);
        float s = floatAttr(el, "size", 18f);
        iv.size(s, s);
        return wrapModifiers(el, iv);
    }

    private Widget buildButton(Element el) {
        final String action = attr(el, "action", "");
        String label = attr(el, "label", "");
        Button b = new Button(label, new Button.OnClick() {
            @Override public void onClick() {
                if (actions != null) actions.run(action);
            }
        });
        b.textColor(colorAttr(el, "color", Color.WHITE));
        return wrapModifiers(el, b);
    }

    /**
     * Apply universal layout/visual attributes (padding, background, opacity,
     * width/height, offset, blur) present on any element as a modifier wrapper.
     */
    private Widget wrapModifiers(Element el, Widget inner) {
        return wrapModifiersExcept(el, inner);
    }

    /**
     * Apply universal layout/visual attributes (padding, background, opacity,
     * width/height, offset, blur) as a modifier wrapper, skipping any attribute
     * named in {@code skip} (used when a frame already owns background/padding).
     */
    private Widget wrapModifiersExcept(Element el, Widget inner, String... skip) {
        Modifier m = Modifier.create();
        boolean any = false;

        if (allow("padding", skip) && el.hasAttribute("padding")) { m = m.padding(floatAttr(el, "padding", 0f)); any = true; }
        if (allow("background", skip) && el.hasAttribute("background")) { m = m.background(colorAttr(el, "background", 0)); any = true; }
        if (allow("opacity", skip) && el.hasAttribute("opacity")) { m = m.opacity(floatAttr(el, "opacity", 1f)); any = true; }
        if (allow("blur", skip) && el.hasAttribute("blur")) { m = m.blur(floatAttr(el, "blur", 0f)); any = true; }
        if (allow("width", skip) && el.hasAttribute("width")) { m = m.width(Measure.px(floatAttr(el, "width", 0f))); any = true; }
        if (allow("height", skip) && el.hasAttribute("height")) { m = m.height(Measure.px(floatAttr(el, "height", 0f))); any = true; }
        if (el.hasAttribute("offsetX") || el.hasAttribute("offsetY")) {
            m = m.offset(floatAttr(el, "offsetX", 0f), floatAttr(el, "offsetY", 0f)); any = true;
        }
        return any ? new ModifiedWidget(inner, m) : inner;
    }

    private static boolean allow(String name, String[] skip) {
        for (String s : skip) if (s.equals(name)) return false;
        return true;
    }

    // ---- attribute helpers ----

    private static List<Element> childElements(Element parent) {
        List<Element> out = new ArrayList<Element>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node n = nodes.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE) {
                out.add((Element) n);
            }
        }
        return out;
    }

    private static String attr(Element el, String name, String def) {
        return el.hasAttribute(name) ? el.getAttribute(name) : def;
    }

    private static int intAttr(Element el, String name, int def) {
        try { return Integer.parseInt(el.getAttribute(name).trim()); }
        catch (Exception e) { return def; }
    }

    private static float floatAttr(Element el, String name, float def) {
        try { return Float.parseFloat(el.getAttribute(name).trim()); }
        catch (Exception e) { return def; }
    }

    private static boolean boolAttr(Element el, String name, boolean def) {
        if (!el.hasAttribute(name)) return def;
        return "true".equalsIgnoreCase(el.getAttribute(name).trim());
    }

    /** Parse {@code #AARRGGBB} or {@code #RRGGBB} into a packed ARGB int. */
    private static int colorAttr(Element el, String name, int def) {
        if (!el.hasAttribute(name)) return def;
        String v = el.getAttribute(name).trim();
        if (v.startsWith("#")) v = v.substring(1);
        try {
            long raw = Long.parseLong(v, 16);
            if (v.length() <= 6) {
                return Color.rgb((int) ((raw >> 16) & 0xFF), (int) ((raw >> 8) & 0xFF), (int) (raw & 0xFF));
            }
            return (int) (raw & 0xFFFFFFFFL);
        } catch (Exception e) {
            return def;
        }
    }

    private static float[] parseFloats(String csv, int count) {
        String[] parts = csv.split(",");
        if (parts.length != count) return null;
        float[] out = new float[count];
        try {
            for (int i = 0; i < count; i++) out[i] = Float.parseFloat(parts[i].trim());
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    private static Alignment alignAttr(Element el, String name, Alignment def) {
        String v = attr(el, name, null);
        if (v == null) return def;
        Map<String, Alignment> map = ALIGNMENTS;
        Alignment a = map.get(v.toLowerCase());
        return a != null ? a : def;
    }

    private static Arrangement arrangementAttr(Element el, String name, Arrangement def) {
        String v = attr(el, name, null);
        if (v == null) return def;
        v = v.toLowerCase();
        if ("center".equals(v)) return Arrangement.center();
        if ("end".equals(v)) return Arrangement.end();
        if ("spacebetween".equals(v)) return Arrangement.spaceBetween();
        if ("spacearound".equals(v)) return Arrangement.spaceAround();
        if ("spaceevenly".equals(v)) return Arrangement.spaceEvenly();
        return Arrangement.start();
    }

    private static Bar.Direction directionAttr(Element el, String name, Bar.Direction def) {
        String v = attr(el, name, null);
        if (v == null) return def;
        try { return Bar.Direction.valueOf(v.toUpperCase()); }
        catch (Exception e) { return def; }
    }

    private static final Map<String, Alignment> ALIGNMENTS = new HashMap<String, Alignment>();
    static {
        ALIGNMENTS.put("topleft", Alignment.TOP_LEFT);
        ALIGNMENTS.put("topcenter", Alignment.TOP_CENTER);
        ALIGNMENTS.put("topright", Alignment.TOP_RIGHT);
        ALIGNMENTS.put("centerleft", Alignment.CENTER_LEFT);
        ALIGNMENTS.put("center", Alignment.CENTER);
        ALIGNMENTS.put("centerright", Alignment.CENTER_RIGHT);
        ALIGNMENTS.put("bottomleft", Alignment.BOTTOM_LEFT);
        ALIGNMENTS.put("bottomcenter", Alignment.BOTTOM_CENTER);
        ALIGNMENTS.put("bottomright", Alignment.BOTTOM_RIGHT);
    }
}
