package com.afterglowui.client;

import com.afterglowui.client.shader.GLSLShader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.inventory.Container;
import net.minecraftforge.client.event.GuiScreenEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public class GlobalGuiEvents {
    // Two-pass separable Gaussian blur (LuminosUI-style) + top/bottom pink glow.
    private static final GLSLShader blurH = new GLSLShader();
    private static final GLSLShader blurV = new GLSLShader();
    private static final int FADE_IN_MS = 180;

    // Base LuminosUI kernel reaches ~25px; 1.0 keeps the clean Luminous blur
    // strength (no extra amplification).
    private static final float BLUR_SCALE = 1.0F;

    private static boolean shaderLoadAttempted = false;
    private static boolean shaderLoaded = false;
    private static GuiScreen lastScreen = null;
    private static long openTime = 0L;

    private static int framebufferCopyTexture = -1;
    private static int framebufferCopyWidth = -1;
    private static int framebufferCopyHeight = -1;

    /**
     * Re-skin vanilla chests: when the game is about to open a {@link net.minecraft.client.gui.inventory.GuiChest},
     * swap in our engine-based {@link ChestScreen} built on the SAME container
     * instance. The window id is assigned to {@code openContainer} after the
     * screen's initGui runs, and since we reuse the container, clicks and
     * networking keep working. Re-entry is guarded (our screen isn't a GuiChest).
     */
    @SubscribeEvent
    public void onGuiOpen(net.minecraftforge.client.event.GuiOpenEvent event) {
        if (event.gui == null) return;

        GuiScreen reskin = reskinVanilla(event.gui);
        if (reskin != null) {
            event.gui = reskin;
        }
    }

    /**
     * Map a vanilla container GUI to its AfterglowUI re-skin, reusing the SAME
     * container instance (so window id, clicks, shift-transfer and networking all
     * keep working). Returns null when the GUI isn't a vanilla container we skin
     * (re-entry is safe — our screens aren't vanilla GUI classes). Matched by
     * exact class so a mod subclass of a vanilla GUI keeps its own look.
     */
    private static GuiScreen reskinVanilla(GuiScreen gui) {
        Class<?> c = gui.getClass();
        Container container = (gui instanceof GuiContainer)
                ? ((GuiContainer) gui).inventorySlots : null;
        if (container == null) return null;

        if (c == net.minecraft.client.gui.inventory.GuiChest.class) {
            return new ChestScreen(container, "Сундук");
        }
        if (c == net.minecraft.client.gui.inventory.GuiCrafting.class) {
            return new CraftingTableScreen(container, "Верстак");
        }
        if (c == net.minecraft.client.gui.inventory.GuiFurnace.class) {
            return new FurnaceScreen(container, "Печь");
        }
        if (c == net.minecraft.client.gui.inventory.GuiDispenser.class) {
            // Vanilla routes both the dispenser and the dropper through this GUI.
            return new DispenserScreen(container, "Раздатчик");
        }
        if (c == net.minecraft.client.gui.GuiHopper.class) {
            return new HopperScreen(container, "Воронка");
        }
        if (c == net.minecraft.client.gui.inventory.GuiBrewingStand.class) {
            return new BrewingStandScreen(container, "Варочная стойка");
        }
        return null;
    }

    @SubscribeEvent
    public void onDrawScreenPre(GuiScreenEvent.DrawScreenEvent.Pre event) {
        GuiScreen screen = event.gui;
        Minecraft mc = Minecraft.getMinecraft();
        if (screen == null || mc == null || mc.theWorld == null) {
            return;
        }

        updateOpenTimer(screen);
        if (!ensureShaderLoaded()) {
            drawFallbackDim(screen);
            return;
        }

        drawBlurredWorld(mc);
    }

    private static void updateOpenTimer(GuiScreen screen) {
        if (screen != lastScreen) {
            lastScreen = screen;
            openTime = System.currentTimeMillis();
        }
    }

    private static boolean ensureShaderLoaded() {
        if (shaderLoaded) {
            return true;
        }
        if (shaderLoadAttempted) {
            return false;
        }

        shaderLoadAttempted = true;
        try {
            blurH.init("afterglowui:shaders/core/cyber_back.vsh", "afterglowui:shaders/core/screen_blur_h.fsh");
            blurV.init("afterglowui:shaders/core/cyber_back.vsh", "afterglowui:shaders/core/screen_blur_v.fsh");
            shaderLoaded = blurH.isLoaded() && blurV.isLoaded();
        } catch (Throwable t) {
            shaderLoaded = false;
            t.printStackTrace();
        }
        return shaderLoaded;
    }

    private static float fadeProgress() {
        long elapsed = System.currentTimeMillis() - openTime;
        float t = Math.min(1.0F, elapsed / (float) FADE_IN_MS);
        return 3.0F * t * t - 2.0F * t * t * t;
    }

    private static void drawBlurredWorld(Minecraft mc) {
        int displayWidth = Math.max(1, mc.displayWidth);
        int displayHeight = Math.max(1, mc.displayHeight);
        float fade = fadeProgress();
        float time = (float) (System.currentTimeMillis() % 1000000L);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_TEXTURE_2D);

            // --- Pass 1: horizontal blur, drawn straight to the screen ---
            int texId = copyCurrentFramebuffer(displayWidth, displayHeight);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
            blurH.bind();
            blurH.setUniform1i("u_framebuffer", 0);
            blurH.setUniform2f("u_resolution", (float) displayWidth, (float) displayHeight);
            blurH.setUniform1f("u_fade", fade);
            blurH.setUniform1f("u_blurScale", BLUR_SCALE);
            GLSLShader.drawFullscreenQuad();
            blurH.unbind();

            // --- Pass 2: vertical blur + top/bottom pink glow over pass 1 ---
            texId = copyCurrentFramebuffer(displayWidth, displayHeight);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
            blurV.bind();
            blurV.setUniform1i("u_framebuffer", 0);
            blurV.setUniform2f("u_resolution", (float) displayWidth, (float) displayHeight);
            blurV.setUniform1f("u_fade", fade);
            blurV.setUniform1f("u_blurScale", BLUR_SCALE);
            blurV.setUniform1f("u_time", time);
            GLSLShader.drawFullscreenQuad();
            blurV.unbind();
        } finally {
            blurH.unbind();
            blurV.unbind();
            GL11.glDepthMask(true);
            GL11.glPopAttrib();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static int copyCurrentFramebuffer(int width, int height) {
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);

        if (framebufferCopyTexture == -1) {
            framebufferCopyTexture = GL11.glGenTextures();
        }

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, framebufferCopyTexture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);

        if (framebufferCopyWidth != width || framebufferCopyHeight != height) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
            framebufferCopyWidth = width;
            framebufferCopyHeight = height;
        }

        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
        return framebufferCopyTexture;
    }

    private static void drawFallbackDim(GuiScreen screen) {
        float fade = fadeProgress();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(0.0F, 0.0F, 0.0F, 0.42F * fade);
            drawQuad(0.0F, 0.0F, (float) screen.width, (float) screen.height);
        } finally {
            GL11.glDepthMask(true);
            GL11.glPopAttrib();
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static void drawQuad(float x0, float y0, float x1, float y1) {
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x0, y0);
        GL11.glVertex2f(x1, y0);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x0, y1);
        GL11.glEnd();
    }
}
