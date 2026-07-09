package com.afterglowui;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.world.World;
import cpw.mods.fml.common.network.IGuiHandler;

@Mod(modid = AfterglowUI.MODID, name = AfterglowUI.NAME, version = AfterglowUI.VERSION)
public class AfterglowUI {
    public static final String MODID = "afterglowui";
    public static final String NAME = "AfterglowUI";
    public static final String VERSION = "1.0.0";

    @Mod.Instance(MODID)
    public static AfterglowUI instance;

    @SidedProxy(clientSide = "com.afterglowui.client.ClientProxy", serverSide = "com.afterglowui.CommonProxy")
    public static CommonProxy proxy;

    public static Block cyberTerminal;
    public static Item cyberChip;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        cyberTerminal = new BlockCyberTerminal().setBlockName("cyberTerminal").setCreativeTab(CreativeTabs.tabDecorations);
        GameRegistry.registerBlock(cyberTerminal, "cyber_terminal");
        
        cyberChip = new Item().setUnlocalizedName("cyberChip").setTextureName("afterglowui:cyber_chip").setCreativeTab(CreativeTabs.tabMisc);
        GameRegistry.registerItem(cyberChip, "cyber_chip");
        
        proxy.preInit();
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new IGuiHandler() {
            @Override
            public Object getServerGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
                return new ContainerEmpty(player.inventory);
            }

            @Override
            public Object getClientGuiElement(int ID, EntityPlayer player, World world, int x, int y, int z) {
                return new com.afterglowui.client.CyberTerminalScreen(player);
            }
        });
        proxy.init();
    }
}
