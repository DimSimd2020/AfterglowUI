package com.afterglowui.engine.core.image;

/**
 * A named sub-rectangle within a texture atlas, stored in pixel coordinates and
 * precomputed into normalized UVs. Drawing an atlas region issues a textured
 * quad against the shared atlas texture, so many icons render without texture
 * switches.
 */
public final class AtlasRegion {
    public final String name;
    public final int px, py, pw, ph;     // pixel rect within the atlas
    public final float u0, v0, u1, v1;   // normalized UVs

    public AtlasRegion(String name, int px, int py, int pw, int ph,
                       int atlasWidth, int atlasHeight) {
        this.name = name;
        this.px = px;
        this.py = py;
        this.pw = pw;
        this.ph = ph;
        this.u0 = px / (float) atlasWidth;
        this.v0 = py / (float) atlasHeight;
        this.u1 = (px + pw) / (float) atlasWidth;
        this.v1 = (py + ph) / (float) atlasHeight;
    }

    public float aspect() {
        return ph == 0 ? 1f : (pw / (float) ph);
    }
}
