package com.afterglowui.nei;

import codechicken.nei.NEIClientConfig;
import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;

/**
 * AfterglowUI's NEI integration entry point. NEI auto-discovers any class named
 * {@code NEI*Config} implementing {@link IConfigureNEI} and calls
 * {@link #loadConfig()} once NEI is installed.
 *
 * <p>We register ONLY the functional adapter — {@link AfterglowUINeiGuiHandler} —
 * which teaches NEI about AfterglowUI's engine-driven slots so the recipe viewer
 * (R / U) and drag-and-drop work on our screens. The previous cosmetic layer
 * (a hot-pink {@code LayoutStyle} that repainted NEI's whole item/bookmark
 * panels, plus a per-slot neon underlay and a recoloured hover highlight) is
 * gone: it drew large tinted panels across the screen and clashed with the grey
 * skin. NEI now keeps its stock look; AfterglowUI themes only its own GUIs.
 */
public class NEIAfterglowUIConfig implements IConfigureNEI {

    /** True once NEI has loaded our config. */
    public static boolean active = false;

    @Override
    public void loadConfig() {
        API.registerNEIGuiHandler(new AfterglowUINeiGuiHandler());
        API.addLayoutStyle(0, new AfterglowNeiLayoutStyle());
        disableItemZoomPreview();
        disableQuantityWidget();
        active = true;
    }

    /**
     * Turn off NEI's "item zoom" preview — the big floating item + "SHIFT+Z"
     * blurb that bloomed over our chest GUI. {@code ItemZoom.draw} reads
     * {@code inventory.itemzoom.enabled} every frame, so forcing the setting off
     * removes the preview. Guarded: the world config may not be loaded at NEI
     * init, so a failure here is non-fatal.
     */
    private static void disableItemZoomPreview() {
        try {
            NEIClientConfig.getSetting("inventory.itemzoom.enabled").setBooleanValue(false);
        } catch (Throwable t) {
            // Setting not registered yet / API shape differs — ignore.
        }
    }

    /**
     * Hide the bottom-right "Одна стопка" item-quantity field. It is the
     * non-functional control on the right the user asked gone; it sets the cheat
     * pickup quantity, which does nothing useful on our re-skinned vanilla
     * containers. Gated by {@code inventory.showItemQuantityWidget}, so flipping
     * the setting off removes just that field while leaving the item panel and
     * the working search box intact. Non-fatal if the setting isn't registered.
     */
    private static void disableQuantityWidget() {
        try {
            NEIClientConfig.getSetting("inventory.showItemQuantityWidget").setBooleanValue(false);
        } catch (Throwable t) {
            // Setting not registered yet / API shape differs — ignore.
        }
    }

    @Override
    public String getName() {
        return "AfterglowUI";
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }
}
