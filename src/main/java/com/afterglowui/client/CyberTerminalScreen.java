package com.afterglowui.client;

import com.afterglowui.ContainerEmpty;
import com.afterglowui.client.mod.ModContainerScreen;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.widget.SlotWidget;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The Cyber Terminal inventory screen, rebuilt on the AfterglowUI engine and the
 * themed {@link ModContainerScreen} layer. Vanilla still owns item rendering and
 * click handling (synced through {@link SlotWidget}); the engine owns layout and
 * the themed skin.
 *
 * <p>The backing {@link ContainerEmpty} holds only the 36-slot player block, so
 * there is no machine area — {@code buildMachineContent} is never called, and the
 * base layer renders just the themed title banner over the player inventory.
 */
public final class CyberTerminalScreen extends ModContainerScreen {

    public CyberTerminalScreen(EntityPlayer player) {
        super(new ContainerEmpty(player.inventory), "base");
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected String getTitle() {
        return "Afterglow Cyber Terminal";
    }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // No machine slots in this container; base layer skips the machine frame.
        return null;
    }
}
