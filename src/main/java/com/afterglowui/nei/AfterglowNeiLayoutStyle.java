package com.afterglowui.nei;

import codechicken.nei.ItemPanel;
import codechicken.nei.ItemPanels;
import codechicken.nei.ItemsGrid;
import codechicken.nei.LayoutManager;
import codechicken.nei.LayoutStyleMinecraft;
import codechicken.nei.SearchField;
import codechicken.nei.VisiblityData;
import com.afterglowui.engine.impl.mount.AfterglowContainerScreen;
import net.minecraft.client.gui.inventory.GuiContainer;

import java.lang.reflect.Field;

/**
 * NEI layout style that keeps NEI's stock behavior everywhere except AfterglowUI
 * screens, where it moves the item-panel search field to the TOP of the panel,
 * above the page-navigation row (the user wanted it "вверх вправо над
 * страницами" instead of the default bottom-centre bar).
 *
 * <p>It registers as layout style id 0 (NEI's default slot) from
 * {@link NEIAfterglowUIConfig}, replacing {@code LayoutStyleMinecraft}. Because it
 * <em>extends</em> that class and only adds a post-pass for our own screens
 * (delegating to {@code super} for everything else), all other GUIs render
 * exactly as before.
 *
 * <p>The reposition reads NEI's freshly-computed geometry each frame and shifts
 * it, so it never drifts, and the whole pass is wrapped in a {@code try/catch}:
 * if any NEI-internal field/method differs from the build we compiled against,
 * the screen silently falls back to NEI's normal bottom layout rather than
 * breaking.
 */
public class AfterglowNeiLayoutStyle extends LayoutStyleMinecraft {

    @Override
    public void layout(GuiContainer gui, VisiblityData visiblity) {
        super.layout(gui, visiblity);
        if (!(gui instanceof AfterglowContainerScreen)) {
            return;
        }
        try {
            relocateSearchToTop(gui);
        } catch (Throwable t) {
            // NEI internals differ from expectations — keep the default layout.
        }
    }

    /**
     * Place the search bar across the top of the item panel and push the page
     * nav + item grid down by its height, so search sits in a new row above the
     * "1/12" page row.
     */
    private void relocateSearchToTop(GuiContainer gui) throws Exception {
        ItemPanel panel = ItemPanels.itemPanel;
        SearchField sf = LayoutManager.searchField;
        if (panel == null || sf == null) {
            return;
        }

        int searchH = sf.h > 0 ? sf.h : 16;
        int shift = searchH + 2;

        // Search bar across the panel top.
        sf.x = panel.x;
        sf.y = panel.y;
        sf.w = panel.w;
        sf.h = searchH;
        sf.setVisible(true);

        // Page nav row drops below the search bar.
        if (panel.pagePrev != null) panel.pagePrev.y += shift;
        if (panel.pageNext != null) panel.pageNext.y += shift;
        if (panel.pageLabel != null) panel.pageLabel.y += shift;

        // Item grid drops by the same amount (and loses that height) so it never
        // overlaps the new search row.
        ItemsGrid grid = panel.getGrid();
        if (grid != null) {
            int mleft = intField(grid, "marginLeft");
            int mtop = intField(grid, "marginTop");
            int w = intField(grid, "width");
            int h = intField(grid, "height");
            grid.setGridSize(mleft, mtop + shift, w, Math.max(0, h - shift));
            grid.refresh(gui);
        }
    }

    /** Read a (possibly inherited) int field by name. */
    private static int intField(Object obj, String name) throws Exception {
        Class<?> c = obj.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.getInt(obj);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}
