package com.afterglowui;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public class BlockCyberTerminal extends Block {
    protected BlockCyberTerminal() {
        super(Material.iron);
        setHardness(2.0F);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            player.openGui(AfterglowUI.instance, 0, world, x, y, z);
        }
        return true;
    }
}
