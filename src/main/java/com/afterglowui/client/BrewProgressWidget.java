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
import net.minecraft.tileentity.TileEntityBrewingStand;

/**
 * One live brewing-stand progress element, read straight from the vanilla
 * {@link TileEntityBrewingStand}'s {@code brewTime} every frame (the tree is
 * built once but {@code onDraw} runs per frame, so this animates without a
 * rebuild). Vanilla flanks the ingredient with two separate pieces — rising
 * bubbles on the left, a downward-filling arrow on the right — so this widget
 * draws just ONE of them ({@link Part}) and the screen places two of them.
 *
 * <p>The sprites are white-alpha masks baked from the vanilla
 * {@code brewing_stand.png}, tinted here so they read on the dark themed panel.
 * Mechanics match vanilla {@code GuiBrewingStand}:
 * <ul>
 *   <li>arrow fill height = {@code 28 * (1 - brewTime/400)} (grows downward),</li>
 *   <li>bubble height cycles {@code {29,24,20,16,11,6,0}} by {@code brewTime/2 % 7}.</li>
 * </ul>
 * Both only show while {@code brewTime > 0}.
 */
public final class BrewProgressWidget extends BaseWidget {

    public enum Part { BUBBLES, ARROW }

    private static final int ARROW_W = 9, ARROW_H = 28;
    private static final int BUB_W = 12, BUB_H = 29;
    private static final int[] BUBBLE_HEIGHTS = {29, 24, 20, 16, 11, 6, 0};

    private final Container container;
    private final int ingredientSlot; // slot whose IInventory is the brewing tile
    private final Part part;
    private final int tint;

    public BrewProgressWidget(Container container, int ingredientSlot, Part part, int tint) {
        this.container = container;
        this.ingredientSlot = ingredientSlot;
        this.part = part;
        this.tint = tint;
    }

    private TileEntityBrewingStand tile() {
        if (container == null) return null;
        try {
            Slot s = container.getSlot(ingredientSlot);
            if (s != null && s.inventory instanceof TileEntityBrewingStand) {
                return (TileEntityBrewingStand) s.inventory;
            }
        } catch (Exception ignored) { }
        return null;
    }

    @Override
    protected Size onMeasure(MeasureContext ctx) {
        Constraints c = ctx.constraints();
        return (part == Part.BUBBLES)
                ? c.constrain(new Size(BUB_W, BUB_H))
                : c.constrain(new Size(ARROW_W, ARROW_H));
    }

    @Override
    protected void onDraw(DrawContext ctx) {
        Position p = position();
        Renderer r = ctx.renderer();

        TileEntityBrewingStand t = tile();
        int brewTime = t != null ? t.getBrewTime() : 0;
        if (brewTime <= 0) return; // idle: draw nothing

        int drawTint = Color.multiplyAlpha(tint, ctx.opacity());

        if (part == Part.BUBBLES) {
            MinecraftTexture bub = AfterglowUIAtlases.brewBubbles();
            int idx = (brewTime / 2) % BUBBLE_HEIGHTS.length;
            int bh = BUBBLE_HEIGHTS[idx];
            if (bh <= 0) return;
            // Rise from the base: show the bottom `bh` rows of the mask.
            float v0 = (float) (BUB_H - bh) / BUB_H;
            float byTop = p.y + (BUB_H - bh);
            r.texturedRect(bub, p.x, byTop, BUB_W, bh, 0f, v0, 1f, 1f, drawTint, null);
        } else {
            MinecraftTexture arrow = AfterglowUIAtlases.brewArrow();
            int fill = (int) (ARROW_H * (1f - brewTime / 400f));
            if (fill <= 0) return;
            float v1 = (float) fill / ARROW_H;
            r.texturedRect(arrow, p.x, p.y, ARROW_W, fill, 0f, 0f, 1f, v1, drawTint, null);
        }

        if (context() != null) context().requestRedraw();
    }
}
