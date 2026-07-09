package com.afterglowui.engine.impl.text;

import com.afterglowui.engine.impl.graphics.MinecraftTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/**
 * An AngelCode BMFont loaded from the LuminousUI font kit: a single-page glyph
 * atlas ({@code texture.png}, white glyphs whose coverage lives in the PNG's
 * indexed alpha) plus a text {@code metadata.fnt} describing each glyph's atlas
 * rect, offsets, advance and pairwise kerning. The atlas glyphs are white, so a
 * draw-time tint colors them directly.
 *
 * <p>Fonts are baked at a large nominal {@link #size} (96px). The renderer
 * scales every glyph down by {@code TARGET_ASCENT_PX / base} per style-scale
 * unit, so {@code TextStyle.scale == 1} lands close to vanilla text size while
 * keeping the crisp Nunito shapes.
 */
public final class BitmapFont {

    /** One glyph's atlas rect (px) and placement metrics (px, in the 96px em). */
    public static final class Glyph {
        public int x, y, w, h;
        public int xoffset, yoffset, xadvance;
    }

    /** Ascent (px) we target at style-scale 1.0, mapping the big baked em down
     *  to roughly vanilla text height. */
    public static final float TARGET_ASCENT_PX = 7.5f;

    public final String name;
    public final MinecraftTexture texture;
    public int size = 96;
    public int lineHeight = 147;
    public int base = 97;
    public int scaleW = 1024;
    public int scaleH = 1024;

    private final Map<Integer, Glyph> glyphs = new HashMap<Integer, Glyph>();
    private final Map<Long, Integer> kernings = new HashMap<Long, Integer>();

    private BitmapFont(String name, MinecraftTexture texture) {
        this.name = name;
        this.texture = texture;
    }

    /**
     * Load {@code ui_kit/fonts/<name>/{metadata.fnt,texture.png}} from the
     * {@code AfterglowUI} resource domain, or return {@code null} if the resources are
     * missing / malformed (callers fall back to the vanilla font).
     */
    public static BitmapFont load(String domain, String name) {
        String dir = "ui_kit/fonts/" + name + "/";
        String fnt = readResource(domain, dir + "metadata.fnt");
        if (fnt == null) {
            return null;
        }
        MinecraftTexture tex = new MinecraftTexture(domain, dir + "texture.png", 1024, 1024);
        BitmapFont font = new BitmapFont(name, tex);
        font.parse(fnt);
        if (font.glyphs.isEmpty()) {
            return null;
        }
        // texture dims may differ from the 1024 default; trust the .fnt.
        font.texture.setSize(font.scaleW, font.scaleH);
        return font;
    }

    private void parse(String text) {
        String[] lines = text.split("\n");
        for (int li = 0; li < lines.length; li++) {
            String line = lines[li].trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("info ")) {
                size = attrInt(line, "size", size);
            } else if (line.startsWith("common ")) {
                lineHeight = attrInt(line, "lineHeight", lineHeight);
                base = attrInt(line, "base", base);
                scaleW = attrInt(line, "scaleW", scaleW);
                scaleH = attrInt(line, "scaleH", scaleH);
            } else if (line.startsWith("char ")) {
                Glyph g = new Glyph();
                int id = attrInt(line, "id", -1);
                g.x = attrInt(line, "x", 0);
                g.y = attrInt(line, "y", 0);
                g.w = attrInt(line, "width", 0);
                g.h = attrInt(line, "height", 0);
                g.xoffset = attrInt(line, "xoffset", 0);
                g.yoffset = attrInt(line, "yoffset", 0);
                g.xadvance = attrInt(line, "xadvance", 0);
                if (id >= 0) glyphs.put(id, g);
            } else if (line.startsWith("kerning ")) {
                int first = attrInt(line, "first", -1);
                int second = attrInt(line, "second", -1);
                int amount = attrInt(line, "amount", 0);
                if (first >= 0 && second >= 0 && amount != 0) {
                    kernings.put(key(first, second), amount);
                }
            }
        }
    }

    /** Glyph for a code point, falling back to space, or null if neither exists. */
    public Glyph glyph(int codePoint) {
        Glyph g = glyphs.get(codePoint);
        if (g != null) return g;
        return glyphs.get(32);
    }

    /** Kerning adjustment (px, in em space) between two code points. */
    public int kerning(int first, int second) {
        Integer k = kernings.get(key(first, second));
        return k != null ? k.intValue() : 0;
    }

    /** px→logical scale for a given style scale. */
    public float scaleFor(float styleScale) {
        return styleScale * TARGET_ASCENT_PX / (base > 0 ? base : 97f);
    }

    /** Text width in em px (multiply by {@link #scaleFor}). */
    public float advanceWidth(CharSequence text) {
        float w = 0f;
        int prev = -1;
        for (int i = 0; i < text.length(); i++) {
            int cp = text.charAt(i);
            Glyph g = glyph(cp);
            if (g == null) continue;
            if (prev != -1) w += kerning(prev, cp);
            w += g.xadvance;
            prev = cp;
        }
        return w;
    }

    private static long key(int first, int second) {
        return (((long) first) << 21) | (second & 0x1FFFFFL);
    }

    private static int attrInt(String line, String attr, int def) {
        // Match "<attr>=" as a whole token so "id" doesn't match inside "width".
        String needle = attr + "=";
        int from = 0;
        while (true) {
            int idx = line.indexOf(needle, from);
            if (idx < 0) return def;
            // Ensure the char before is a space or start (token boundary).
            if (idx == 0 || line.charAt(idx - 1) == ' ') {
                int s = idx + needle.length();
                int e = s;
                if (e < line.length() && (line.charAt(e) == '-' )) e++;
                while (e < line.length() && Character.isDigit(line.charAt(e))) e++;
                if (e > s) {
                    try {
                        return Integer.parseInt(line.substring(s, e));
                    } catch (NumberFormatException ex) {
                        return def;
                    }
                }
                return def;
            }
            from = idx + needle.length();
        }
    }

    private static String readResource(String domain, String path) {
        InputStream in = null;
        try {
            in = Minecraft.getMinecraft().getResourceManager()
                    .getResource(new ResourceLocation(domain, path)).getInputStream();
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) { }
            }
        }
    }
}
