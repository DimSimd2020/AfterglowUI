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
 * Live furnace cook-progress arrow, read straight from the vanilla
 * {@link TileEntityFurnace} every frame. The arrow is a 24×16 white-alpha mask
 * (tinted to the theme) revealed left→right by {@code getCookProgressScaled(24)},
 * matching vanilla {@code GuiFurnace}. The empty arrow track is the static
 * decoration drawn elsewhere; this widget only paints the filled portion.
 */
public final class FurnaceArrowWidget extends BaseWidget {

    private static final int W = 24, H = 16;

    private final Container container;
    private final int slot;
    private final int tint;

    public FurnaceArrowWidget(Container container, int slot, int tint) {
        this.container = container;
        this.slot = slot;
        this.tint = tint;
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
        if (t == null) return;

        int prog = t.getCookProgressScaled(W);   // 0..24
        if (prog <= 0) return;

        MinecraftTexture arrow = AfterglowUIAtlases.furnaceArrow();
        int drawTint = Color.multiplyAlpha(tint, ctx.opacity());
        // Reveal left→right: show the left `prog` columns of the mask.
        float u1 = (float) prog / W;
        float x = p.x + (s.width - W) * 0.5f;
        float y = p.y + (s.height - H) * 0.5f;
        r.texturedRect(arrow, x, y, prog, H, 0f, 0f, u1, 1f, drawTint, null);

        if (context() != null) context().requestRedraw();
    }
}
