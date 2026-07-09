package com.afterglowui.nei;

import codechicken.nei.VisiblityData;
import codechicken.nei.api.INEIGuiAdapter;
import codechicken.nei.api.TaggedInventoryArea;
import com.afterglowui.engine.impl.mount.AfterglowContainerScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Teaches NEI about AfterglowUI's engine-driven container screens. Because AfterglowUI
 * lays slots out itself (the engine writes each {@code Slot.xDisplayPosition}),
 * the slots <em>are</em> real vanilla slots — NEI's recipe viewer (R / U) and
 * drag-and-drop just need to know which slots belong to which area. This adapter
 * reports those areas and routes NEI's "drop item here" gesture onto the right
 * slot, which is the whole gap the report flagged as missing.
 *
 * <p>It only engages for {@link AfterglowContainerScreen}; every other GUI is left to
 * NEI's defaults.
 */
public class AfterglowUINeiGuiHandler extends INEIGuiAdapter {

    /**
     * Trim NEI's chrome on AfterglowUI screens. The utility/state button cluster
     * (day/night, rain, heal, creative/gamemode, magnet, …) clutters the custom
     * UI, so it goes, along with the item subset dropdown button. The bottom
     * search field stays (it works and is useful). The non-functional
     * "Одна стопка" quantity field on the right is removed globally at config
     * load instead (see {@link NEIAfterglowUIConfig}) — it is gated by
     * {@code showItemPanel}, which we must keep on for the item panel itself.
     * Only affects our screens; other GUIs keep NEI's normal chrome.
     */
    @Override
    public VisiblityData modifyVisiblity(GuiContainer gui, VisiblityData data) {
        if (gui instanceof AfterglowContainerScreen) {
            data.showUtilityButtons = false;
            data.showStateButtons = false;
            data.showSubsetDropdown = false;
        }
        return data;
    }

    @Override
    public List<TaggedInventoryArea> getInventoryAreas(GuiContainer gui) {
        if (!(gui instanceof AfterglowContainerScreen)) {
            return null; // not ours — let NEI use its defaults
        }
        Container c = gui.inventorySlots;
        int total = c.inventorySlots.size();
        int playerStart = Math.max(0, total - 36);

        List<TaggedInventoryArea> areas = new ArrayList<TaggedInventoryArea>();
        // Player block (last 36 slots): inventory + hotbar.
        if (total >= 36) {
            areas.add(new TaggedInventoryArea("inventory", playerStart, 36, c));
        }
        // Machine block (everything before the player block), if any.
        if (playerStart > 0) {
            areas.add(new TaggedInventoryArea("machine", 0, playerStart, c));
        }
        return areas;
    }

    /**
     * NEI can spawn (R/U recipe overlay item placement) into the player slots.
     * Returning the player inventory range lets "move ingredients here" land in a
     * sane place for our screens.
     */
    @Override
    public Iterable<Integer> getItemSpawnSlots(GuiContainer gui, ItemStack item) {
        if (!(gui instanceof AfterglowContainerScreen)) {
            return null;
        }
        Container c = gui.inventorySlots;
        int total = c.inventorySlots.size();
        int playerStart = Math.max(0, total - 36);
        List<Integer> slots = new ArrayList<Integer>();
        for (int i = playerStart; i < total; i++) {
            slots.add(i);
        }
        return slots;
    }

    /**
     * Drag-and-drop from the NEI item panel onto a AfterglowUI slot. NEI gives us the
     * cursor position and the dragged stack; we find the slot under the cursor
     * (its display position was set by the engine this frame) and, in creative,
     * place a copy there. Outside creative we report "not handled" so NEI shows
     * its normal behavior rather than us faking a server transfer.
     *
     * <p><b>Critical:</b> NEI's {@code PanelWidget.handleClickExt} routes EVERY
     * click through this hook while the player holds an item on the cursor — not
     * just genuine drags off the NEI panel. If we "placed" a copy then, an
     * ordinary left-click to drop a held stack back into the inventory would
     * instead stamp a full creative stack (64 on left, 1 on right) and the real
     * held item could never be put down. So we only act when the cursor is empty
     * (a true NEI-panel drag); when the player is holding something we return
     * {@code false} and let vanilla's slot click place the real stack.
     *
     * @return true if we consumed the drop
     */
    @Override
    public boolean handleDragNDrop(GuiContainer gui, int mousex, int mousey,
                                   ItemStack draggedStack, int button) {
        if (!(gui instanceof AfterglowContainerScreen) || draggedStack == null) {
            return false;
        }
        net.minecraft.entity.player.EntityPlayer player =
                net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        if (player == null || !player.capabilities.isCreativeMode) {
            return false; // only safe to place items directly in creative
        }
        // Holding an item already? Then this is a normal click, not a NEI-panel
        // drag — let vanilla handle it so the held stack moves/places correctly.
        if (player.inventory.getItemStack() != null) {
            return false;
        }

        Slot slot = findSlotUnder(gui, mousex, mousey);
        if (slot == null) {
            return false;
        }
        ItemStack copy = draggedStack.copy();
        copy.stackSize = button == 1 ? 1 : copy.getMaxStackSize();
        slot.putStack(copy);
        // Tell NEI we took the whole dragged stack (creative is infinite anyway).
        draggedStack.stackSize = 0;
        return true;
    }

    /** The slot whose engine-synced display rect contains the cursor, or null. */
    private static Slot findSlotUnder(GuiContainer gui, int mx, int my) {
        int left = guiLeft(gui);
        int top = guiTop(gui);
        Container c = gui.inventorySlots;
        for (int i = 0; i < c.inventorySlots.size(); i++) {
            Slot s = (Slot) c.inventorySlots.get(i);
            int sx = left + s.xDisplayPosition;
            int sy = top + s.yDisplayPosition;
            if (mx >= sx && mx < sx + 16 && my >= sy && my < sy + 16) {
                return s;
            }
        }
        return null;
    }

    // guiLeft / guiTop are protected on GuiContainer; AfterglowContainerScreen exposes
    // its size but not the origin, so read them reflectively (cached fields).
    private static java.lang.reflect.Field fLeft, fTop;

    private static int guiLeft(GuiContainer gui) { return readInt(gui, "field_147003_i", "guiLeft", true); }
    private static int guiTop(GuiContainer gui)  { return readInt(gui, "field_147009_r", "guiTop", false); }

    private static int readInt(GuiContainer gui, String srg, String mcp, boolean left) {
        try {
            java.lang.reflect.Field f = left ? fLeft : fTop;
            if (f == null) {
                try { f = GuiContainer.class.getDeclaredField(srg); }
                catch (NoSuchFieldException e) { f = GuiContainer.class.getDeclaredField(mcp); }
                f.setAccessible(true);
                if (left) fLeft = f; else fTop = f;
            }
            return f.getInt(gui);
        } catch (Throwable t) {
            return 0;
        }
    }
}
