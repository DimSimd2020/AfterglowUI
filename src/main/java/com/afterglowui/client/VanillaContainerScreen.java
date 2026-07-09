package com.afterglowui.client;

import com.afterglowui.client.mod.ModContainerScreen;
import com.afterglowui.engine.core.graphics.Color;
import net.minecraft.inventory.Container;

/**
 * Shared base for re-skinned <em>vanilla</em> container screens (chest, furnace,
 * crafting table, dispenser/dropper, hopper, brewing stand…). It pins the common
 * "vanila" look so each concrete screen is just its title plus a single
 * {@code buildMachineContent} method:
 *
 * <ul>
 *   <li>the grey {@code "vanila"} theme (shared re-skin of vanilla containers),</li>
 *   <li>the {@code "ОСНОВНОЕ"} section tab baked into the theme's tag sprite,</li>
 *   <li>the {@code "Инвентарь"} caption on the player panel,</li>
 *   <li>the bright pink title bloom (the neutral grey frame alone glows dull).</li>
 * </ul>
 *
 * Anything machine-specific (slot grid, decorative progress icons, an optional
 * toolbar) stays in the subclass. This is the one place the vanilla skin is
 * defined, so adding a new vanilla screen is a handful of lines.
 */
public abstract class VanillaContainerScreen extends ModContainerScreen {

    /** Synthwave pink used for the title bloom across every vanilla screen. */
    protected static final int VANILLA_GLOW = Color.rgb(0xFF, 0x2D, 0x95);

    private final String title;

    protected VanillaContainerScreen(Container container, String title, String fallbackTitle) {
        super(container, "vanila");
        this.title = title != null ? title : fallbackTitle;
    }

    @Override
    protected String getTitle() {
        return title;
    }

    /** The "ОСНОВНОЕ" plaque sits over every vanilla screen's name. */
    @Override
    protected String getSectionLabel() {
        return "ОСНОВНОЕ";
    }

    /** Every vanilla screen captions its player panel "Инвентарь". */
    @Override
    protected String getPlayerInventoryLabel() {
        return "Инвентарь";
    }

    /** The grey "vanila" frame would glow a dull silver; force the vivid pink
     *  bloom the chest already uses so all vanilla screens match. */
    @Override
    protected int titleGlowColor() {
        return VANILLA_GLOW;
    }
}
