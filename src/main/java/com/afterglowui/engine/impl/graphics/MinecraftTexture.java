package com.afterglowui.engine.impl.graphics;

import com.afterglowui.engine.core.graphics.Texture;
import net.minecraft.util.ResourceLocation;

/**
 * A {@link Texture} backed by a Minecraft {@link ResourceLocation}. Pixel
 * dimensions are supplied by the caller (1.7.10 has no cheap way to query a
 * bound texture's size without GL round-trips), which is also what the
 * pixel-art sharpness math needs.
 */
public final class MinecraftTexture implements Texture {
    public final ResourceLocation location;
    private int width;
    private int height;

    public MinecraftTexture(ResourceLocation location, int width, int height) {
        this.location = location;
        this.width = width;
        this.height = height;
    }

    public MinecraftTexture(String domain, String path, int width, int height) {
        this(new ResourceLocation(domain, path), width, height);
    }

    @Override public int width() { return width; }
    @Override public int height() { return height; }

    /** Update the cached pixel dimensions (e.g. once a font manifest is parsed). */
    public void setSize(int width, int height) {
        this.width = width;
        this.height = height;
    }
}
