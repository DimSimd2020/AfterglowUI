package com.afterglowui.client;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.image.Atlas;
import net.minecraft.inventory.Container;

/**
 * Re-skinned hopper screen on the AfterglowUI engine. Vanilla {@code ContainerHopper}
 * has 5 slots in a single row (slots 0-4); the remaining 36 slots are the player
 * block, framed by the base class.
 */
public final class HopperScreen extends VanillaContainerScreen {

    public HopperScreen(Container container, String title) {
        super(container, title, "Воронка");
        this.xSize = 176;
        this.ySize = 133;
    }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // Single row of 5 slots, slots 0-4.
        return grid(atlas, 0, 1, 5);
    }
}
