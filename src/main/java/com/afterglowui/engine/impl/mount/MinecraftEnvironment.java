package com.afterglowui.engine.impl.mount;

import com.afterglowui.engine.core.context.Environment;
import com.afterglowui.engine.core.graphics.Renderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;

/**
 * Minecraft-backed {@link Environment}. Supplies the GL renderer, a monotonic
 * clock derived from {@link System#nanoTime()} (independent of game ticks, so
 * animations stay smooth), and the current GUI scale factor.
 */
public final class MinecraftEnvironment implements Environment {
    private final Renderer renderer;
    private final long startNanos;

    public MinecraftEnvironment(Renderer renderer) {
        this.renderer = renderer;
        this.startNanos = System.nanoTime();
    }

    @Override
    public Renderer renderer() {
        return renderer;
    }

    @Override
    public float nowSeconds() {
        return (System.nanoTime() - startNanos) / 1_000_000_000f;
    }

    @Override
    public int scaleFactor() {
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        return res.getScaleFactor();
    }
}
