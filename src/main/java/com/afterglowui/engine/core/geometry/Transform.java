package com.afterglowui.engine.core.geometry;

/**
 * A 2D affine transform stored as a 2x3 matrix:
 *
 * <pre>
 *   [ a  c  tx ]
 *   [ b  d  ty ]
 * </pre>
 *
 * Maps a point (x, y) to (a*x + c*y + tx, b*x + d*y + ty). Used to express
 * translate/scale/rotate for a widget and — crucially — to invert screen
 * coordinates back into the widget's local space so hit-testing works on
 * rotated/scaled elements (which a plain AABB cannot do).
 */
public final class Transform {
    public static final Transform IDENTITY = new Transform(1f, 0f, 0f, 1f, 0f, 0f);

    public final float a, b, c, d, tx, ty;

    public Transform(float a, float b, float c, float d, float tx, float ty) {
        this.a = a; this.b = b; this.c = c; this.d = d; this.tx = tx; this.ty = ty;
    }

    public boolean isIdentity() {
        return a == 1f && b == 0f && c == 0f && d == 1f && tx == 0f && ty == 0f;
    }

    public static Transform translate(float dx, float dy) {
        return new Transform(1f, 0f, 0f, 1f, dx, dy);
    }

    public static Transform scale(float sx, float sy) {
        return new Transform(sx, 0f, 0f, sy, 0f, 0f);
    }

    public static Transform rotate(float degrees) {
        double r = Math.toRadians(degrees);
        float cos = (float) Math.cos(r);
        float sin = (float) Math.sin(r);
        return new Transform(cos, sin, -sin, cos, 0f, 0f);
    }

    /** Build scale+rotate about pivot (px,py), then translate by (dx,dy):
     *  the composite a widget modifier applies in one shot. */
    public static Transform compose(float dx, float dy, float sx, float sy, float degrees, float px, float py) {
        // T(dx,dy) * T(px,py) * R * S * T(-px,-py)
        Transform t = translate(dx + px, dy + py);
        t = t.then(rotate(degrees));
        t = t.then(scale(sx, sy));
        t = t.then(translate(-px, -py));
        return t;
    }

    /** this * other (apply {@code other} first, then {@code this}). */
    public Transform then(Transform o) {
        return new Transform(
            a * o.a + c * o.b,
            b * o.a + d * o.b,
            a * o.c + c * o.d,
            b * o.c + d * o.d,
            a * o.tx + c * o.ty + tx,
            b * o.tx + d * o.ty + ty);
    }

    public float applyX(float x, float y) { return a * x + c * y + tx; }
    public float applyY(float x, float y) { return b * x + d * y + ty; }

    /** Inverse transform, or IDENTITY if singular (degenerate scale). */
    public Transform invert() {
        float det = a * d - b * c;
        if (Math.abs(det) < 1e-7f) {
            return IDENTITY;
        }
        float inv = 1f / det;
        float ia =  d * inv;
        float ib = -b * inv;
        float ic = -c * inv;
        float id =  a * inv;
        float itx = -(ia * tx + ic * ty);
        float ity = -(ib * tx + id * ty);
        return new Transform(ia, ib, ic, id, itx, ity);
    }

    @Override
    public String toString() {
        return "Transform[" + a + "," + b + "," + c + "," + d + "," + tx + "," + ty + "]";
    }
}
