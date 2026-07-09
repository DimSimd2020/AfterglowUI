package com.afterglowui.engine.core.context;

import com.afterglowui.engine.core.graphics.Renderer;

/**
 * Platform abstraction handed to the engine at mount time. Everything the core
 * needs from the host (drawing, time) is reached through here, so the core
 * never references Minecraft directly. The MC backend supplies the concrete
 * implementation.
 */
public interface Environment {
    Renderer renderer();

    /** Monotonic time in seconds, used to advance animations. */
    float nowSeconds();

    /** Logical-to-physical pixel scale (Minecraft GUI scale factor). */
    int scaleFactor();
}
