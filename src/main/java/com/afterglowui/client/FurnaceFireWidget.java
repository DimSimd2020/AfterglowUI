package com.afterglowui.client;

import com.afterglowui.engine.core.BaseWidget;
import com.afterglowui.engine.core.context.DrawContext;
import com.afterglowui.engine.core.context.MeasureContext;
import com.afterglowui.engine.core.geometry.Constraints;
import com.afterglowui.engine.core.geometry.Position;
import com.afterglowui.engine.core.geometry.Size;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.impl.graphics.MinecraftTexture;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.tileentity.TileEntityFurnace;

/**
 * Live furnace burn flame, read straight from the vanilla
 * {@link TileEntityFurnace} every frame. The flame is a 14×14 sprite (its
 * natural colour) clipped to {@code getBurnTimeRemainingScaled(13)} rows so it
 * burns down from the top, matching vanilla {@code GuiFurnace}. Shows nothing
 * while the furnace isn't burning.
 */
public final class FurnaceFireWidget extends BaseWidget {

    private static final int W = 14, H = 14;

    private final Container container;
    private final int slot; // any furnace slot — its IInventory is the tile

    public FurnaceFireWidget(Container container, int slot) {
        this.container = container;
        this.slot = slot;
    }

    private TileEntityFurnace tile() {
        if (container == null) return null;
        try {
            Slot s = container.getSlot(slot);
            if (s != null && s.inventory instanceof TileEntityFurnace) {
                return (TileEntityFurnace) s.inventory;
            }
        } catch (Exception ignored) { }
        return null;
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        return c.constrain(new Size(W, H));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Position p = position();
        Size s = size();
        Renderer r = ctx.renderer();

        TileEntityFurnace t = tile();
        if (t == null || !t.isBurning()) return;

        int lit = t.getBurnTimeRemainingScaled(H);    // 0..14, full when freshly fueled
        if (lit <= 0) return;

        MinecraftTexture fire = AfterglowUIAtlases.furnaceFire();
        int tint = Color.multiplyAlpha(Color.WHITE, ctx.opacity()); // natural flame colour
        // Burn down from the top: show the bottom `lit` rows of the sprite.
        float v0 = (float) (H - lit) / H;
        float x = p.x + (s.width - W) * 0.5f;
        float yBottom = p.y + (s.height + H) * 0.5f;
        float yTop = yBottom - lit;
        r.texturedRect(fire, x, yTop, W, lit, 0f, v0, 1f, 1f, tint, null);

        if (context() != null) context().requestRedraw();
    }
}
