package com.afterglowui.engine.core.graphics;

/**
 * Stack of affine transforms applied to subsequent draw calls (translation,
 * scale, rotation about a pivot). Maps onto GL matrix push/pop in the backend.
 * Pushing the identity transform is a no-op for efficiency.
 */
public interface TransformStack {
    /** Translate subsequent drawing by (dx, dy). */
    Scope translate(float dx, float dy);

    /** Scale subsequent drawing about pivot (px, py) in current space. */
    Scope scale(float sx, float sy, float px, float py);

    /** Rotate subsequent drawing (degrees) about pivot (px, py). */
    Scope rotate(float degrees, float px, float py);

    interface Scope extends AutoCloseable {
        @Override void close();
    }
}
