package com.afterglowui.engine.impl.graphics;

import com.afterglowui.engine.core.geometry.Rect;
import com.afterglowui.engine.core.graphics.ScissorStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * GL scissor implementation. Logical UI pixels are converted to physical
 * framebuffer pixels using the Minecraft GUI scale factor, with the Y axis
 * flipped (GL scissor origin is bottom-left, UI origin is top-left). Pushing a
 * clip intersects it with the current one so children can only shrink the
 * visible region.
 */
public final class MinecraftScissorStack implements ScissorStack {
    private final Deque<Rect> stack = new ArrayDeque<Rect>();

    private int cachedScale = -1;
    private int cachedDisplayW = -1;
    private int cachedDisplayH = -1;

    @Override
    public Scope push(Rect clip) {
        Rect effective = stack.isEmpty() ? clip : stack.peek().intersect(clip);
        stack.push(effective);
        apply(effective);
        return new Scope() {
            @Override public void close() {
                stack.pop();
                if (stack.isEmpty()) {
                    GL11.glDisable(GL11.GL_SCISSOR_TEST);
                } else {
                    apply(stack.peek());
                }
            }
        };
    }

    @Override
    public Rect current() {
        return stack.isEmpty() ? null : stack.peek();
    }

    private int scaleFactor() {
        Minecraft mc = Minecraft.getMinecraft();
        if (cachedScale == -1 || cachedDisplayW != mc.displayWidth || cachedDisplayH != mc.displayHeight) {
            ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
            cachedScale = res.getScaleFactor();
            cachedDisplayW = mc.displayWidth;
            cachedDisplayH = mc.displayHeight;
        }
        return cachedScale;
    }

    private void apply(Rect r) {
        Minecraft mc = Minecraft.getMinecraft();
        int scale = scaleFactor();
        int fbHeight = mc.displayHeight;

        int sx = (int) Math.floor(r.x * scale);
        int sw = (int) Math.ceil(r.width * scale);
        int sh = (int) Math.ceil(r.height * scale);
        // Flip Y: GL scissor measures from the bottom of the framebuffer.
        int sy = (int) Math.floor(fbHeight - (r.y + r.height) * scale);

        if (sw <= 0 || sh <= 0) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            return;
        }
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(sx, sy, sw, sh);
    }
}
