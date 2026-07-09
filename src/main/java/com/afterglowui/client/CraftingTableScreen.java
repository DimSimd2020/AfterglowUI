package com.afterglowui.client;

import com.afterglowui.client.mod.ModContainerScreen;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.layout.Arrangement;
import com.afterglowui.engine.core.layout.Column;
import com.afterglowui.engine.core.layout.Row;
import com.afterglowui.engine.core.modifier.ModifiedWidget;
import com.afterglowui.engine.core.modifier.Modifier;
import com.afterglowui.engine.core.widget.ImageView;
import com.afterglowui.engine.core.widget.SlotWidget;
import com.afterglowui.engine.dsl.UI;
import net.minecraft.inventory.Container;

import java.util.ArrayList;
import java.util.List;

/**
 * Crafting-table screen rendered on the AfterglowUI engine. It reuses the vanilla
 * {@link net.minecraft.inventory.ContainerWorkbench} handed to it (so the
 * server's window id, clicks, shift-transfer and crafting networking keep
 * working) and only re-skins the visuals.
 *
 * <p>Vanilla {@code ContainerWorkbench} slot layout:
 * <ul>
 *   <li>slot 0 = crafting result</li>
 *   <li>slots 1-9 = 3x3 crafting matrix (row-major)</li>
 *   <li>slots 10-45 = player inventory + hotbar (last 36)</li>
 * </ul>
 * The player block is framed automatically by {@link ModContainerScreen}; this
 * class only lays out the machine content — the 3x3 grid, an arrow, and the
 * result slot.
 */
public final class CraftingTableScreen extends VanillaContainerScreen {

    public CraftingTableScreen(Container container, String title) {
        super(container, title, "Верстак");
        // Size hint keeps vanilla's slot math / centering consistent.
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // 3x3 crafting grid (slots 1-9)
        Column grid = new Column();
        grid.arrangement(Arrangement.spacedBy(getSlotsGap()));
        List<Widget> rows = new ArrayList<Widget>();
        int idx = 1; // crafting matrix starts at slot 1
        for (int r = 0; r < 3; r++) {
            Row row = new Row();
            row.gap(getSlotsGap());
            List<Widget> cells = new ArrayList<Widget>();
            for (int c = 0; c < 3; c++) {
                cells.add(slot(atlas, idx++));
            }
            row.setChildren(cells);
            rows.add(row);
        }
        grid.setChildren(rows);

        // Result slot (slot 0)
        SlotWidget result = slot(atlas, 0);

        // Arrow between grid and result (if available in atlas)
        Widget arrow = null;
        if (atlas != null && atlas.has("widgets/arrow")) {
            arrow = new ImageView(atlas, "widgets/arrow");
        }

        // Layout: [grid] [arrow] [result]
        Row content = new Row();
        content.arrangement(Arrangement.spacedBy(8));
        content.crossAlign(0.5f);
        List<Widget> parts = new ArrayList<Widget>();
        parts.add(grid);
        if (arrow != null) {
            parts.add(arrow);
        } else {
            parts.add(UI.spacer(24, 0));
        }
        parts.add(result);
        content.setChildren(parts);

        // Widen the machine frame ~12px to the right (half a slot + headroom), so
        // the grid→arrow→result row isn't cramped against the right border.
        return new ModifiedWidget(content, Modifier.create().padding(0f, 0f, 12f, 0f));
    }
}
