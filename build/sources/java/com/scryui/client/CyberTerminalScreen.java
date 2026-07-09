package com.scryui.client;

import com.scryui.ContainerEmpty;
import com.scryui.client.mod.ModContainerScreen;
import com.scryui.engine.core.Widget;
import com.scryui.engine.core.image.Atlas;
import com.scryui.engine.core.widget.SlotWidget;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The Cyber Terminal inventory screen, rebuilt on the ScryUI engine and the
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
        return "Scry Cyber Terminal";
    }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // No machine slots in this container; base layer skips the machine frame.
        return null;
    }
}
