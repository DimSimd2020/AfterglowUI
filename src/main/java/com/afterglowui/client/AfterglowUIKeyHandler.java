package com.afterglowui.client;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

/**
 * Registers a keybind (default: U) that opens the editor-authored
 * {@code demo_screen.xml} through {@link XmlScreen}. This is purely a dev/demo
 * entry point so the editor → XML → engine path can be exercised in-game; real
 * mods would open their own {@link XmlScreen} from a block/item instead.
 */
public final class AfterglowUIKeyHandler {

    private final KeyBinding openEditorScreen =
            new KeyBinding("key.AfterglowUI.open_xml", Keyboard.KEY_U, "key.categories.AfterglowUI");

    public AfterglowUIKeyHandler() {
        ClientRegistry.registerKeyBinding(openEditorScreen);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.theWorld == null || mc.currentScreen != null) return;
        if (openEditorScreen.isPressed()) {
            mc.displayGuiScreen(new XmlScreen("ui_kit/examples/demo_screen.xml"));
        }
    }
}
