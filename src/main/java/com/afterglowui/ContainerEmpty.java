package com.afterglowui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;

public class ContainerEmpty extends Container {
    public ContainerEmpty() {
    }

    public ContainerEmpty(InventoryPlayer playerInv) {
        if (playerInv != null) {
            // Player Inventory (3 rows of 9)
            for (int i = 0; i < 3; ++i) {
                for (int j = 0; j < 9; ++j) {
                    this.addSlotToContainer(new Slot(playerInv, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
                }
            }
            // Player Hotbar (9 slots)
            for (int i = 0; i < 9; ++i) {
                this.addSlotToContainer(new Slot(playerInv, i, 8 + i * 18, 142));
            }
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return true;
    }
}
