package com.afterglowui.engine.impl.graphics;

import com.afterglowui.engine.core.graphics.TransformStack;
import org.lwjgl.opengl.GL11;

/**
 * GL matrix-stack implementation of {@link TransformStack}. Each push wraps a
 * {@code glPushMatrix}/{@code glPopMatrix} pair. Rotation/scale about a pivot is
 * expressed as translate→op→translate-back so the pivot stays fixed.
 */
public final class MinecraftTransformStack implements TransformStack {

    @Override
    public Scope translate(float dx, float dy) {
        if (dx == 0f && dy == 0f) {
            return NOOP;
        }
        GL11.glPushMatrix();
        GL11.glTranslatef(dx, dy, 0f);
        return new PopScope();
    }

    @Override
    public Scope scale(float sx, float sy, float px, float py) {
        if (sx == 1f && sy == 1f) {
            return NOOP;
        }
        GL11.glPushMatrix();
        GL11.glTranslatef(px, py, 0f);
        GL11.glScalef(sx, sy, 1f);
        GL11.glTranslatef(-px, -py, 0f);
        return new PopScope();
    }

    @Override
    public Scope rotate(float degrees, float px, float py) {
        if (degrees == 0f) {
            return NOOP;
        }
        GL11.glPushMatrix();
        GL11.glTranslatef(px, py, 0f);
        GL11.glRotatef(degrees, 0f, 0f, 1f);
        GL11.glTranslatef(-px, -py, 0f);
        return new PopScope();
    }

    private static final Scope NOOP = new Scope() {
        @Override public void close() { }
    };

    private static final class PopScope implements Scope {
        private boolean popped;
        @Override public void close() {
            if (!popped) {
                popped = true;
                GL11.glPopMatrix();
            }
        }
    }
}
