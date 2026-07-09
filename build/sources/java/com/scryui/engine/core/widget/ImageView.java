package com.scryui.engine.core.widget;

import com.scryui.engine.core.BaseWidget;
import com.scryui.engine.core.context.DrawContext;
import com.scryui.engine.core.context.MeasureContext;
import com.scryui.engine.core.geometry.Constraints;
import com.scryui.engine.core.geometry.Position;
import com.scryui.engine.core.geometry.Size;
import com.scryui.engine.core.graphics.Color;
import com.scryui.engine.core.graphics.Renderer;
import com.scryui.engine.core.graphics.Texture;
import com.scryui.engine.core.image.Atlas;
import com.scryui.engine.core.image.AtlasRegion;
import com.scryui.engine.core.reactive.Constant;
import com.scryui.engine.core.reactive.Readable;

/**
 * Draws an image: either a whole {@link Texture} or a named {@link AtlasRegion}
 * from an {@link Atlas}. Supports a reactive region name (so the displayed icon
 * can follow a signal), a tint, an explicit size, and the pixel-art sharpness
 * hint that flows to the textured-quad shader.
 */
public class ImageView extends BaseWidget {
    private final Texture texture;       // direct texture, or atlas backing
    private final Atlas atlas;            // null when drawing a whole texture
    private Readable<String> regionName;  // used when atlas != null

    private float fixedWidth = Float.NaN;
    private float fixedHeight = Float.NaN;
    private int tint = Color.WHITE;
    private Float sharpness = 0.5f;       // pixel-art AA by default
    private boolean additive = false;     // draw as emitted light (glow)

    /** Draw a whole texture. */
    public ImageView(Texture texture) {
        this.texture = texture;
        this.atlas = null;
    }

    /** Draw a named region from an atlas (reactive). */
    public ImageView(Atlas atlas, Readable<String> regionName) {
        this.texture = atlas.texture();
        this.atlas = atlas;
        this.regionName = regionName;
    }

    /** Draw a named region from an atlas (constant). */
    public ImageView(Atlas atlas, String regionName) {
        this(atlas, Constant.of(regionName));
    }

    public ImageView size(float w, float h) {
        this.fixedWidth = w;
        this.fixedHeight = h;
        markNeedsMeasure();
        return this;
    }

    public ImageView tint(int argb) {
        this.tint = argb;
        return this;
    }

    public ImageView sharpness(Float s) {
        this.sharpness = s;
        return this;
    }

    /** Draw with additive blending (emitted light), for soft glows/blooms. */
    public ImageView additive(boolean a) {
        this.additive = a;
        return this;
    }

    private AtlasRegion currentRegion() {
        if (atlas == null || regionName == null) return null;
        return atlas.region(regionName.get()); // tracked read
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        float natW, natH;
        AtlasRegion region = currentRegion();
        if (region != null) {
            natW = region.pw;
            natH = region.ph;
        } else {
            natW = texture.width();
            natH = texture.height();
        }
        float w = Float.isNaN(fixedWidth) ? natW : fixedWidth;
        float h = Float.isNaN(fixedHeight) ? natH : fixedHeight;
        return c.constrain(new Size(w, h));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Renderer r = ctx.renderer();
        Position p = position();
        Size s = size();
        int drawTint = Color.multiplyAlpha(tint, ctx.opacity());
        Float sharp = ctx.sharpness() != null ? ctx.sharpness() : sharpness;

        AtlasRegion region = currentRegion();
        float u0 = 0f, v0 = 0f, u1 = 1f, v1 = 1f;
        if (region != null) {
            u0 = region.u0; v0 = region.v0; u1 = region.u1; v1 = region.v1;
        }
        if (additive) {
            r.texturedRectAdditive(texture, p.x, p.y, s.width, s.height, u0, v0, u1, v1, drawTint);
        } else {
            r.texturedRect(texture, p.x, p.y, s.width, s.height, u0, v0, u1, v1, drawTint, sharp);
        }
    }
}
