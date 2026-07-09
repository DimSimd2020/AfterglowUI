package com.afterglowui.client;

import com.afterglowui.CommonProxy;

public class ClientProxy extends CommonProxy {
    @Override
    public void preInit() {
        super.preInit();
    }

    @Override
    public void init() {
        super.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new GlobalGuiEvents());
        // Client-tick key handler (TickEvent fires on the FML bus in 1.7.10).
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new AfterglowUIKeyHandler());
    }
}
