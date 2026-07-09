package com.afterglowui.engine.core.graphics;

/**
 * Opaque handle to a bindable texture. The core treats it as a black box with
 * known pixel dimensions; the backend knows how to bind it for drawing. For
 * Minecraft this wraps a {@code ResourceLocation} or a dynamic GL texture id.
 */
public interface Texture {
    int width();
    int height();
}
