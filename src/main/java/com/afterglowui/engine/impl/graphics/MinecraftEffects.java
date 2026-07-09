package com.afterglowui.engine.impl.graphics;

import com.afterglowui.engine.core.graphics.Effects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;

/**
 * Backdrop blur via framebuffer capture. Mirrors the technique the AfterglowUI theme
 * already uses successfully on 1.7.10: copy the current framebuffer into a
 * texture with {@code glCopyTexSubImage2D}, then re-draw that texture over the
 * target region offset by small sample taps to approximate a box/gaussian blur.
 * Avoids EXT FBO binding (fragile across the 1.7.10 + OptiFine matrix) in favor
 * of the copy path that is known to work here.
 *
 * <p>Logical UI pixels are converted to physical framebuffer pixels via the GUI
 * scale factor. Y is flipped because the framebuffer origin is bottom-left.
 */
public final class MinecraftEffects implements Effects {
    private int captureTexture = -1;
    private int captureWidth = -1;
    private int captureHeight = -1;

    @Override
    public void backdropBlur(float x, float y, float w, float h, float radius, int passes) {
        Minecraft mc = Minecraft.getMinecraft();
        int fbW = Math.max(1, mc.displayWidth);
        int fbH = Math.max(1, mc.displayHeight);
        ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        int scale = res.getScaleFactor();

        // Logical rect → physical pixels (top-left origin in logical space).
        float px = x * scale;
        float py = y * scale;
        float pw = w * scale;
        float ph = h * scale;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            int p = Math.max(1, passes);
            for (int i = 0; i < p; i++) {
                captureFramebuffer(fbW, fbH);
                // Each pass blends a few offset samples of the captured frame
                // back over the region; offsets grow with radius and pass index.
                float spread = radius * (i + 1) / p;
                drawBlurredRegion(px, py, pw, ph, fbW, fbH, spread, scale);
            }
        } finally {
            GL11.glDepthMask(true);
            GL11.glPopAttrib();
            GL11.glColor4f(1f, 1f, 1f, 1f);
        }
    }

    public void dispose() {
        if (captureTexture != -1) {
            GL11.glDeleteTextures(captureTexture);
            captureTexture = -1;
            captureWidth = -1;
            captureHeight = -1;
        }
    }

    private void captureFramebuffer(int width, int height) {
        int prevUnit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        if (captureTexture == -1) {
            captureTexture = GL11.glGenTextures();
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, captureTexture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        if (captureWidth != width || captureHeight != height) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, width, height, 0,
                    GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
            captureWidth = width;
            captureHeight = height;
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        OpenGlHelper.setActiveTexture(prevUnit);
    }

    /**
     * Re-draw the captured framebuffer over the region, averaging a small cross
     * of taps. We draw in the GUI's logical coordinate space (the modelview is
     * already scaled by Minecraft), so the region is given in physical px but
     * vertices use logical px — hence we divide back by {@code scale}.
     */
    private void drawBlurredRegion(float px, float py, float pw, float ph,
                                   int fbW, int fbH, float spreadPx, int scale) {
        // UV rect of the region within the full framebuffer (Y flipped).
        float u0 = px / fbW;
        float u1 = (px + pw) / fbW;
        float v0 = 1f - py / fbH;            // top
        float v1 = 1f - (py + ph) / fbH;     // bottom

        // Logical-space vertices.
        float lx = px / scale;
        float ly = py / scale;
        float lw = pw / scale;
        float lh = ph / scale;

        float du = spreadPx / fbW;
        float dv = spreadPx / fbH;

        // 5-tap cross (center + 4 neighbors), each at 1/5 weight via alpha.
        float[][] taps = {
            {0f, 0f}, {du, 0f}, {-du, 0f}, {0f, dv}, {0f, -dv}
        };
        float weight = 1f / taps.length;

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, captureTexture);
        for (float[] tap : taps) {
            float ou = tap[0];
            float ov = tap[1];
            GL11.glColor4f(1f, 1f, 1f, weight);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2f(u0 + ou, v1 + ov); GL11.glVertex2f(lx,      ly + lh);
            GL11.glTexCoord2f(u1 + ou, v1 + ov); GL11.glVertex2f(lx + lw, ly + lh);
            GL11.glTexCoord2f(u1 + ou, v0 + ov); GL11.glVertex2f(lx + lw, ly);
            GL11.glTexCoord2f(u0 + ou, v0 + ov); GL11.glVertex2f(lx,      ly);
            GL11.glEnd();
        }
    }
}
