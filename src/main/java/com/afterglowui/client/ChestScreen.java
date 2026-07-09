package com.afterglowui.client;

import com.afterglowui.client.mod.ModContainerScreen;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.layout.Arrangement;
import com.afterglowui.engine.core.layout.Row;
import com.afterglowui.engine.core.widget.ImageButton;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;

import java.util.ArrayList;
import java.util.List;

/**
 * Luminous "decorative" chest screen, rendered on the AfterglowUI engine. It reuses
 * the vanilla {@link net.minecraft.inventory.ContainerChest} handed to it (so the
 * server's window id, clicks, shift-transfer and networking keep working) and
 * only re-skins the visuals to match the brown/gold decorative reference: a
 * section tab + chest name on the banner, a gold-hairlined slot grid, a clustered
 * action toolbar on the top-right of the frame, and an "Инвентарь" caption on the
 * player panel.
 *
 * <p>All the skeleton — banner, nine-slice frame, player inventory — is provided
 * by {@link ModContainerScreen}; this screen only declares its theme, its title
 * text, the chest slot grid, and the toolbar.
 */
public final class ChestScreen extends VanillaContainerScreen {

    public ChestScreen(Container container, String title) {
        // The grey "vanila" theme + "ОСНОВНОЕ"/"Инвентарь"/pink glow all come
        // from VanillaContainerScreen; this screen only adds the slot grid and
        // the action toolbar.
        super(container, title, "Сундук");
        // Size hint keeps vanilla's slot math / centering consistent.
        this.xSize = 9 * 18 + 24;
        this.ySize = (machineSlots / 9 + 4) * 18 + 60;
    }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // Chest slots are N×9, indices 0 .. machineSlots (27 for a single chest).
        int rows = machineSlots / 9;
        // No extra per-side padding: the uniform getContentInset() strip applied
        // by ModContainerScreen is the only gap, so the grid sits with even
        // insets from all four frame edges (the asymmetric 1/4px headroom that
        // pushed the grid off-center is gone).
        return grid(atlas, 0, rows, 9);
    }

    /**
     * The toolbar straddling the top-right of the frame — a clustered row of
     * themed buttons in the {@code container_sort} sprite set. Vanilla
     * {@link net.minecraft.inventory.ContainerChest} has no server-side sort, so
     * instead of faking one the buttons drive real, network-safe shift-transfer
     * actions (each is a genuine {@code windowClick} the server validates):
     *
     * <ul>
     *   <li><b>Забрать всё</b> — shift every filled chest slot into the player
     *       inventory.</li>
     *   <li><b>Сложить всё</b> — shift the 27 main-inventory slots into the
     *       chest.</li>
     *   <li><b>Сложить из хотбара</b> — shift the 9 hotbar slots into the
     *       chest.</li>
     * </ul>
     */
    @Override
    protected Widget buildToolbar(Atlas atlas) {
        if (atlas == null) return null;

        // Small toolbar: each button is the arrow-less rounded "default" face
        // (the baked-in pixel arrows of left/between/right blur when downscaled),
        // with a crisp VECTOR arrow stroked on top — symmetric by construction and
        // free of extra texture binds. Drawn at ~11px so the cluster reads as a
        // neat row, not three chunky tiles.
        float bw = 11f, bh = 11f;
        ImageButton withdraw = new ImageButton(atlas,
                "widgets/button/container_sort/default",
                new ImageButton.OnClick() {
                    @Override public void onClick() { shiftAll(0, machineSlots); }
                }).size(bw, bh).sharpness(null).arrow(ImageButton.Arrow.DOWN).arrowNudgeY(-2f)
                  .hoverAura(true);
        ImageButton depositInv = new ImageButton(atlas,
                "widgets/button/container_sort/default",
                new ImageButton.OnClick() {
                    @Override public void onClick() { shiftAll(playerStart, playerStart + 27); }
                }).size(bw, bh).sharpness(null).arrow(ImageButton.Arrow.UP).arrowNudgeY(2f)
                  .hoverAura(true);
        ImageButton depositHotbar = new ImageButton(atlas,
                "widgets/button/container_sort/default",
                new ImageButton.OnClick() {
                    @Override public void onClick() { shiftAll(playerStart + 27, playerStart + 36); }
                }).size(bw, bh).sharpness(null).arrow(ImageButton.Arrow.UP_BAR).arrowNudgeY(-2f)
                  .hoverAura(true);

        Row bar = new Row();
        bar.arrangement(Arrangement.spacedBy(1));
        List<Widget> buttons = new ArrayList<Widget>();
        buttons.add(withdraw);
        buttons.add(depositInv);
        buttons.add(depositHotbar);
        bar.setChildren(buttons);
        return bar;
    }

    /**
     * Shift-transfer every filled slot in {@code [from, toExclusive)} out of its
     * grid via a real vanilla shift-click (windowClick mode 1). The server runs
     * {@code Container.transferStackInSlot} for each, so this moves stacks exactly
     * as a manual shift-click would — no custom packet, fully network-safe.
     */
    private void shiftAll(int from, int toExclusive) {
        int size = inventorySlots.inventorySlots.size();
        for (int i = from; i < toExclusive && i < size; i++) {
            Slot s = (Slot) inventorySlots.inventorySlots.get(i);
            if (s != null && s.getHasStack()) {
                // button 0, mode 1 = shift-click.
                mc.playerController.windowClick(
                        inventorySlots.windowId, i, 0, 1, mc.thePlayer);
            }
        }
    }
}
