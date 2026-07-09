package com.afterglowui.client;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.image.Atlas;
import net.minecraft.inventory.Container;

/**
 * Re-skinned dispenser / dropper screen on the AfterglowUI engine. Vanilla 1.7.10
 * routes BOTH the dispenser and the dropper through {@code GuiDispenser} +
 * {@code ContainerDispenser}, so this single screen covers "раздатчик" and
 * "выбрасыватель" alike. Slot layout: a 3×3 grid (slots 0-8); the remaining 36
 * slots are the player block, framed by the base class.
 */
public final class DispenserScreen extends VanillaContainerScreen {

    public DispenserScreen(Container container, String title) {
        super(container, title, "Раздатчик");
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // 3×3 inventory, slots 0-8.
        return grid(atlas, 0, 3, 3);
    }
}
