package com.afterglowui.client;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.layout.Arrangement;
import com.afterglowui.engine.core.layout.Column;
import com.afterglowui.engine.core.layout.Row;
import com.afterglowui.engine.core.modifier.ModifiedWidget;
import com.afterglowui.engine.core.modifier.Modifier;
import com.afterglowui.engine.core.widget.SlotWidget;
import net.minecraft.inventory.Container;

import java.util.ArrayList;
import java.util.List;

/**
 * Re-skinned brewing-stand screen on the AfterglowUI engine. Vanilla
 * {@code ContainerBrewingStand} slot layout (and on-screen arrangement):
 * <ul>
 *   <li>slot 3 = ingredient, top-center,</li>
 *   <li>slots 0-2 = the three potion bottles, fanned in an arc below — the two
 *       outer bottles sit higher, the middle one drops ~7px (matching the real
 *       vanilla GUI, not a flat row).</li>
 * </ul>
 * The remaining 36 slots are the player block, framed by the base class.
 */
public final class BrewingStandScreen extends VanillaContainerScreen {

    public BrewingStandScreen(Container container, String title) {
        super(container, title, "Варочная стойка");
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // Top row, like vanilla: rising bubbles on the left, the ingredient slot
        // (3) in the middle, the downward cook arrow on the right. Center-aligned
        // so the ingredient stays put and the progress pieces flank it (instead of
        // a centered block that shoved the bottle arc off, the old bug).
        Widget bubbles = new BrewProgressWidget(
                inventorySlots, 3, BrewProgressWidget.Part.BUBBLES, VANILLA_GLOW);
        SlotWidget ingredient = slot(atlas, 3);
        Widget arrow = new BrewProgressWidget(
                inventorySlots, 3, BrewProgressWidget.Part.ARROW, VANILLA_GLOW);

        Row top = new Row();
        top.arrangement(Arrangement.spacedBy(6));
        top.crossAlign(0.5f);
        List<Widget> topParts = new ArrayList<Widget>();
        topParts.add(bubbles);
        topParts.add(ingredient);
        topParts.add(arrow);
        top.setChildren(topParts);

        // Three bottles (0,1,2) fanned in an arc: outer two raised, middle dropped
        // ~7px — the vanilla brewing-stand shape.
        Widget left   = slot(atlas, 0);
        Widget middle = new ModifiedWidget(slot(atlas, 1), Modifier.create().offset(0f, 7f));
        Widget right  = slot(atlas, 2);

        Row bottles = new Row();
        bottles.arrangement(Arrangement.spacedBy(6));
        bottles.crossAlign(0f); // top-align so the offset middle drops below
        List<Widget> cells = new ArrayList<Widget>();
        cells.add(left);
        cells.add(middle);
        cells.add(right);
        bottles.setChildren(cells);

        Column content = new Column();
        content.arrangement(Arrangement.spacedBy(8));
        content.crossAlign(0.5f);
        List<Widget> parts = new ArrayList<Widget>();
        parts.add(top);
        parts.add(bottles);
        content.setChildren(parts);

        // Grow the machine frame ~12px right and ~12px down for breathing room.
        return new ModifiedWidget(content, Modifier.create().padding(0f, 0f, 12f, 12f));
    }

    /** Push the player inventory ~6px further down on the brewing stand (extra
     *  separation below the taller machine frame). */
    @Override
    protected Widget buildPlayerInventory(Atlas atlas) {
        return new ModifiedWidget(super.buildPlayerInventory(atlas),
                Modifier.create().offset(0f, 6f));
    }
}
