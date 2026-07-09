package com.afterglowui.client;

import com.afterglowui.client.mod.ModContainerScreen;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.layout.Arrangement;
import com.afterglowui.engine.core.layout.Column;
import com.afterglowui.engine.core.layout.Row;
import com.afterglowui.engine.core.modifier.ModifiedWidget;
import com.afterglowui.engine.core.modifier.Modifier;
import com.afterglowui.engine.core.widget.SlotWidget;
import net.minecraft.inventory.Container;

import java.util.ArrayList;
import java.util.List;

/**
 * Vanilla-style furnace screen on the AfterglowUI engine. It reuses the vanilla
 * {@link net.minecraft.inventory.ContainerFurnace} (so smelting, shift-transfer
 * and window-id networking keep working) and only re-skins the visuals. The
 * skeleton — themed banner, nine-slice frame, player inventory — comes from
 * {@link ModContainerScreen}; this class only lays out the three machine slots
 * plus the live burn flame and cook-progress arrow.
 *
 * <p>Slot indices follow the vanilla furnace convention: 0 = input, 1 = fuel,
 * 2 = output; the remaining 36 slots (3..38) are the player block, rendered by
 * the base class. The flame ({@link FurnaceFireWidget}) and arrow
 * ({@link FurnaceArrowWidget}) read the live {@code TileEntityFurnace} progress.
 */
public final class FurnaceScreen extends VanillaContainerScreen {

    public FurnaceScreen(Container container, String title) {
        super(container, title, "Печь");
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // Left stack: input (slot 0) on top, the LIVE burn flame, fuel (slot 1).
        Column left = new Column();
        left.arrangement(Arrangement.spacedBy(4));
        left.crossAlign(0.5f);
        List<Widget> leftWidgets = new ArrayList<Widget>();
        leftWidgets.add(slot(atlas, 0));
        leftWidgets.add(new FurnaceFireWidget(inventorySlots, 0));
        leftWidgets.add(slot(atlas, 1));
        left.setChildren(leftWidgets);

        // Center: the LIVE cook-progress arrow (fills left→right while smelting).
        Widget arrow = new FurnaceArrowWidget(inventorySlots, 0, VANILLA_GLOW);

        // Right: the output slot (slot 2).
        SlotWidget output = slot(atlas, 2);

        // [input+fire+fuel] [arrow] [output]
        Row content = new Row();
        content.arrangement(Arrangement.spacedBy(8));
        content.crossAlign(0.5f);
        List<Widget> parts = new ArrayList<Widget>();
        parts.add(left);
        parts.add(arrow);
        parts.add(output);
        content.setChildren(parts);

        // Widen the machine frame ~12px to the right and ~4px down (half a slot +
        // headroom) so the input/fire/fuel + arrow + output row has breathing room.
        return new ModifiedWidget(content, Modifier.create().padding(0f, 0f, 12f, 4f));
    }
}
