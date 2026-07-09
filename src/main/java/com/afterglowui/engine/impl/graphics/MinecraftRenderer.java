package com.afterglowui.engine.impl.graphics;

import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.graphics.ScissorStack;
import com.afterglowui.engine.core.graphics.Texture;
import com.afterglowui.engine.core.graphics.TextStyle;
import com.afterglowui.engine.core.graphics.TransformStack;
import com.afterglowui.engine.impl.text.BitmapFont;
import com.afterglowui.engine.impl.text.FontRegistry;
import com.afterglowui.client.shader.GLSLShader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/**
 * The only place the engine touches OpenGL/Minecraft drawing. Implements the
 * backend-agnostic {@link Renderer} with 1.7.10's {@link Tessellator} for
 * shapes/textures and {@link FontRenderer} for text. All coordinates are in
 * logical UI pixels (the GUI matrix is already scaled by Minecraft).
 */
public final class MinecraftRenderer implements Renderer {
    private final MinecraftTransformStack transforms = new MinecraftTransformStack();
    private final MinecraftScissorStack scissor = new MinecraftScissorStack();
    private final MinecraftEffects effects = new MinecraftEffects();

    // Pixel-art sharpening shader (sharp-bilinear). Lazily compiled on first use;
    // if compilation fails it stays disabled and texturedRect falls back to plain
    // bilinear, so a driver without GLSL support just loses the AA, not the UI.
    private static GLSLShader sharpShader;
    private static boolean sharpAttempted;

    private static GLSLShader sharpShader() {
        if (!sharpAttempted) {
            sharpAttempted = true;
            GLSLShader s = new GLSLShader();
            s.init("afterglowui:shaders/core/sharp_blit.vsh", "afterglowui:shaders/core/sharp_blit.fsh");
            sharpShader = s.isLoaded() ? s : null;
        }
        return sharpShader;
    }

    // SDF text shader. Our glyph atlas alpha is a signed-distance field, not plain
    // coverage, so the crisp way to draw it (matching LuminousUI) is to threshold
    // the distance with smoothstep in a shader rather than letting bilinear smear
    // the distance ramp. Lazily compiled; if it fails we fall back to drawing the
    // atlas as a normal textured quad (soft, but no crash).
    private static GLSLShader sdfShader;
    private static boolean sdfAttempted;

    private static GLSLShader sdfShader() {
        if (!sdfAttempted) {
            sdfAttempted = true;
            GLSLShader s = new GLSLShader();
            s.init("afterglowui:shaders/core/font_sdf.vsh", "afterglowui:shaders/core/font_sdf.fsh");
            sdfShader = s.isLoaded() ? s : null;
        }
        return sdfShader;
    }

    @Override public TransformStack transforms() { return transforms; }
    @Override public ScissorStack scissor() { return scissor; }
    @Override public com.afterglowui.engine.core.graphics.Effects effects() { return effects; }

    @Override
    public void fillRect(float x, float y, float w, float h, int argb) {
        float x2 = x + w, y2 = y + h;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(Color.redF(argb), Color.greenF(argb), Color.blueF(argb), Color.alphaF(argb));
        t.addVertex(x,  y2, 0);
        t.addVertex(x2, y2, 0);
        t.addVertex(x2, y,  0);
        t.addVertex(x,  y,  0);
        t.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    @Override
    public void strokeRect(float x, float y, float w, float h, int argb, float thickness) {
        fillRect(x, y, w, thickness, argb);                       // top
        fillRect(x, y + h - thickness, w, thickness, argb);       // bottom
        fillRect(x, y, thickness, h, argb);                       // left
        fillRect(x + w - thickness, y, thickness, h, argb);       // right
    }

    @Override
    public void line(float x1, float y1, float x2, float y2, int argb, float thickness) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.hypot(dx, dy);
        if (len <= 0f) return;
        float nx = -dy / len, ny = dx / len;
        float h = thickness * 0.5f;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(Color.redF(argb), Color.greenF(argb), Color.blueF(argb), Color.alphaF(argb));
        t.addVertex(x1 + nx * h, y1 + ny * h, 0);
        t.addVertex(x2 + nx * h, y2 + ny * h, 0);
        t.addVertex(x2 - nx * h, y2 - ny * h, 0);
        t.addVertex(x1 - nx * h, y1 - ny * h, 0);
        t.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    @Override
    public void texturedRect(Texture texture,
                             float x, float y, float w, float h,
                             float u0, float v0, float u1, float v1,
                             int tint, Float sharpness) {
        if (!(texture instanceof MinecraftTexture)) {
            return;
        }
        ResourceLocation loc = ((MinecraftTexture) texture).location;
        Minecraft.getMinecraft().getTextureManager().bindTexture(loc);

        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        // Pixel-art sharpening: when a sharpness hint is present (and the shader
        // compiled), drive the sharp-bilinear program so upscaled sprite edges
        // stay crisp without shimmering. Null hint = no shader.
        GLSLShader sharp = null;
        if (sharpness != null) {
            sharp = sharpShader();
            if (sharp != null) {
                int tw = texture.width(), th = texture.height();
                sharp.bind();
                sharp.setUniform1i("u_texture", 0);
                sharp.setUniform2f("u_texel",
                        tw > 0 ? 1f / tw : 0f, th > 0 ? 1f / th : 0f);
                float s = sharpness < 0f ? 0f : (sharpness > 1f ? 1f : sharpness);
                sharp.setUniform1f("u_sharpness", s);
            }
        }

        // Choose the texture filter for THIS draw, every frame. Two reasons it
        // must be pinned here: (1) on minimize/restore Minecraft re-uploads its
        // textures with a mipmap min-filter, whose mip chain averages our packed
        // sprites into mush; (2) plain GL_LINEAR bilinear smears upscaled pixel
        // art (the "blurry frame / baked caption" the user saw). So: when the
        // sharp shader is active it needs GL_LINEAR to sample the ramp it then
        // re-sharpens; otherwise use GL_NEAREST for crisp, un-anti-aliased pixels
        // (this covers both null-sharpness draws like the nine-slice frame AND the
        // fallback when the shader failed to compile).
        int filter = (sharp != null) ? GL11.GL_LINEAR : GL11.GL_NEAREST;
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);

        float x2 = x + w, y2 = y + h;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(Color.redF(tint), Color.greenF(tint), Color.blueF(tint), Color.alphaF(tint));
        t.addVertexWithUV(x,  y2, 0, u0, v1);
        t.addVertexWithUV(x2, y2, 0, u1, v1);
        t.addVertexWithUV(x2, y,  0, u1, v0);
        t.addVertexWithUV(x,  y,  0, u0, v0);
        t.draw();

        if (sharp != null) {
            sharp.unbind();
        }
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    @Override
    public void texturedRectAdditive(Texture texture,
                                     float x, float y, float w, float h,
                                     float u0, float v0, float u1, float v1,
                                     int tint) {
        if (!(texture instanceof MinecraftTexture)) {
            return;
        }
        ResourceLocation loc = ((MinecraftTexture) texture).location;
        Minecraft.getMinecraft().getTextureManager().bindTexture(loc);

        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        // Additive: result = src*srcAlpha + dst. White glyph pixels (mask) tinted
        // by `tint` add colored light; alpha-0 pixels add nothing — so the bloom
        // fades smoothly into the background instead of painting a grey oval.
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        // Smooth (no pixel-art shader); glows are gradients, sharpening would band.
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

        float x2 = x + w, y2 = y + h;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(Color.redF(tint), Color.greenF(tint), Color.blueF(tint), Color.alphaF(tint));
        t.addVertexWithUV(x,  y2, 0, u0, v1);
        t.addVertexWithUV(x2, y2, 0, u1, v1);
        t.addVertexWithUV(x2, y,  0, u1, v0);
        t.addVertexWithUV(x,  y,  0, u0, v0);
        t.draw();

        // Restore the normal alpha-over blend so subsequent UI draws composite
        // correctly.
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    @Override
    public float textWidth(CharSequence text, TextStyle style) {
        BitmapFont bf = FontRegistry.get(style.font);
        if (bf != null) {
            return bf.advanceWidth(text) * bf.scaleFor(style.scale);
        }
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        return fr.getStringWidth(text.toString()) * style.scale;
    }

    @Override
    public float textHeight(TextStyle style) {
        BitmapFont bf = FontRegistry.get(style.font);
        if (bf != null) {
            return bf.lineHeight * bf.scaleFor(style.scale);
        }
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        return fr.FONT_HEIGHT * style.scale;
    }

    @Override
    public void drawText(CharSequence text, float x, float y, TextStyle style) {
        BitmapFont bf = FontRegistry.get(style.font);
        if (bf != null) {
            drawBitmapText(bf, text, x, y, style);
            GL11.glColor4f(1f, 1f, 1f, 1f);
            return;
        }
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        String s = text.toString();
        if (style.scale == 1f) {
            float dx = style.centered ? x - fr.getStringWidth(s) / 2f : x;
            fr.drawString(s, (int) dx, (int) y, style.color, style.shadow);
        } else {
            GL11.glPushMatrix();
            GL11.glTranslatef(x, y, 0f);
            GL11.glScalef(style.scale, style.scale, 1f);
            float dx = style.centered ? -fr.getStringWidth(s) / 2f : 0f;
            fr.drawString(s, (int) dx, 0, style.color, style.shadow);
            GL11.glPopMatrix();
        }
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    /**
     * Render one line with a {@link BitmapFont}: each glyph is a textured quad
     * from the shared atlas (white glyphs, so the style color tints them), all
     * emitted in a single tessellator pass. An optional 1px drop shadow is drawn
     * first in a darkened copy of the color, matching vanilla's shadow look.
     */
    private void drawBitmapText(BitmapFont bf, CharSequence text, float x, float y, TextStyle style) {
        float scale = bf.scaleFor(style.scale);
        float penX = x;
        if (style.centered) {
            penX -= bf.advanceWidth(text) * scale * 0.5f;
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(bf.texture.location);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        // The atlas alpha is a SIGNED-DISTANCE FIELD (a smooth ~9-texel ramp per
        // edge, ~0.5 on the contour), not coverage. GL_LINEAR is required so the
        // field interpolates smoothly for the shader to threshold; NO mipmaps —
        // a mip chain averages the field and rounds off the very edges we want to
        // reconstruct crisply. (This is exactly how LuminousUI draws it.)
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

        // Reconstruct sharp glyph edges from the distance field with the SDF
        // shader (smoothstep with a 1-screen-pixel AA band from fwidth). If it
        // failed to compile, fall back to drawing the field as a plain quad —
        // softer, but never a crash.
        GLSLShader sdf = sdfShader();
        if (sdf != null) {
            sdf.bind();
            sdf.setUniform1i("u_texture", 0);
            sdf.setUniform1f("u_boost", 0.35f);
        }
        try {
            if (style.shadow) {
                int a = (style.color >> 24) & 0xFF;
                if (a == 0) a = 0xFF;
                // Vanilla-style shadow: same hue at ~25% brightness.
                int sr = (int) (((style.color >> 16) & 0xFF) * 0.25f);
                int sg = (int) (((style.color >> 8) & 0xFF) * 0.25f);
                int sb = (int) ((style.color & 0xFF) * 0.25f);
                int shadow = (a << 24) | (sr << 16) | (sg << 8) | sb;
                // ~1 logical px drop, scaled with the text so big titles cast a
                // proportional shadow.
                float off = Math.max(1f, style.scale);
                emitGlyphs(bf, text, penX + off, y + off, scale, shadow);
            }
            emitGlyphs(bf, text, penX, y, scale, style.color);
        } finally {
            if (sdf != null) {
                sdf.unbind();
            }
        }
    }

    /** Emit every glyph quad of {@code text} in one tessellator batch. */
    private void emitGlyphs(BitmapFont bf, CharSequence text, float penX, float y,
                            float scale, int tint) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(Color.redF(tint), Color.greenF(tint), Color.blueF(tint), Color.alphaF(tint));
        float invW = 1f / bf.scaleW, invH = 1f / bf.scaleH;
        int prev = -1;
        float cursor = penX;
        for (int i = 0; i < text.length(); i++) {
            int cp = text.charAt(i);
            BitmapFont.Glyph g = bf.glyph(cp);
            if (g == null) { prev = -1; continue; }
            if (prev != -1) cursor += bf.kerning(prev, cp) * scale;
            if (g.w > 0 && g.h > 0) {
                float gx = cursor + g.xoffset * scale;
                float gy = y + g.yoffset * scale;
                float gw = g.w * scale;
                float gh = g.h * scale;
                float u0 = g.x * invW, v0 = g.y * invH;
                float u1 = (g.x + g.w) * invW, v1 = (g.y + g.h) * invH;
                t.addVertexWithUV(gx,      gy + gh, 0, u0, v1);
                t.addVertexWithUV(gx + gw, gy + gh, 0, u1, v1);
                t.addVertexWithUV(gx + gw, gy,      0, u1, v0);
                t.addVertexWithUV(gx,      gy,      0, u0, v0);
            }
            cursor += g.xadvance * scale;
            prev = cp;
        }
        t.draw();
    }

    @Override
    public java.util.List<String> wrapText(CharSequence text, float maxWidth, TextStyle style) {
        java.util.List<String> lines = new java.util.ArrayList<String>();
        String content = text.toString();
        if (content.isEmpty()) {
            lines.add("");
            return lines;
        }
        // maxWidth is in logical px; font measures in unscaled px, so divide.
        float widthInFontPx = style.scale > 0f ? maxWidth / style.scale : maxWidth;

        // Honor explicit newlines first, then word-wrap each paragraph.
        for (String paragraph : content.split("\n", -1)) {
            wrapParagraph(paragraph, widthInFontPx, lines);
        }
        return lines;
    }

    private void wrapParagraph(String paragraph, float maxFontPx, java.util.List<String> out) {
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        if (paragraph.isEmpty()) {
            out.add("");
            return;
        }
        StringBuilder line = new StringBuilder();
        String[] words = paragraph.split(" ", -1);
        for (int w = 0; w < words.length; w++) {
            String word = words[w];
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fr.getStringWidth(candidate) <= maxFontPx) {
                line.setLength(0);
                line.append(candidate);
            } else {
                if (line.length() > 0) {
                    out.add(line.toString());
                    line.setLength(0);
                }
                // Hard-split a word that is itself wider than the line.
                if (fr.getStringWidth(word) > maxFontPx) {
                    StringBuilder chunk = new StringBuilder();
                    for (int i = 0; i < word.length(); i++) {
                        char ch = word.charAt(i);
                        if (fr.getStringWidth(chunk.toString() + ch) > maxFontPx && chunk.length() > 0) {
                            out.add(chunk.toString());
                            chunk.setLength(0);
                        }
                        chunk.append(ch);
                    }
                    line.append(chunk);
                } else {
                    line.append(word);
                }
            }
        }
        out.add(line.toString());
    }
}
