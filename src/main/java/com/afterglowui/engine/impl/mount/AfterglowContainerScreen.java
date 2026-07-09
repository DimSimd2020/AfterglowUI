package com.afterglowui.engine.impl.mount;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.event.PointerEvent;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.core.widget.SlotWidget;
import com.afterglowui.engine.impl.graphics.MinecraftRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import org.lwjgl.input.Mouse;

/**
 * Bridges a AfterglowUI widget tree onto a Minecraft {@link GuiContainer}, so engine
 * UIs can host real inventory slots. The engine owns slot <em>positions</em>:
 * each {@link SlotWidget} reports its laid-out coordinates through the
 * {@link SlotWidget.SlotSink} this screen implements, and we write them back
 * into the vanilla {@link Slot#xDisplayPosition}/{@link Slot#yDisplayPosition}.
 *
 * <p>That single sync is the whole trick — vanilla then draws the {@code
 * ItemStack}s and handles clicks/drag at exactly the spot the engine drew the
 * slot, so the engine never re-implements item rendering or inventory logic.
 *
 * <p>The widget tree is measured/laid-out/drawn inside
 * {@link #drawGuiContainerBackgroundLayer}, which vanilla calls in screen space
 * before it paints items — so positions are always synced one step ahead of the
 * item pass.
 */
public abstract class AfterglowContainerScreen extends GuiContainer
        implements SlotWidget.SlotSink {

    private final Renderer renderer = new MinecraftRenderer();
    private final MinecraftEnvironment environment = new MinecraftEnvironment(renderer);
    private final UIHost host = new UIHost(environment);

    protected AfterglowContainerScreen(Container container) {
        super(container);
    }

    protected UIHost host() { return host; }

    /** Build the root widget. Bind slots with {@link #slot(int)}. */
    protected abstract Widget buildRoot();

    @Override
    public void initGui() {
        super.initGui();
        host.setRoot(buildRoot());
    }

    /**
     * Create a slot widget bound to the container slot at {@code index}, using
     * the given atlas. Position sync flows back here via {@link #place}.
     */
    protected SlotWidget slot(com.afterglowui.engine.core.image.Atlas atlas, int index) {
        return new SlotWidget(atlas, index, this);
    }

    // ---- SlotSink: engine layout → vanilla slot position ----
    @Override
    public void place(int slotIndex, float absX, float absY) {
        if (slotIndex < 0 || slotIndex >= inventorySlots.inventorySlots.size()) return;
        Slot s = (Slot) inventorySlots.inventorySlots.get(slotIndex);
        // Vanilla draws items at guiLeft + xDisplayPosition; we positioned the
        // slot in absolute screen px, so subtract the container origin.
        s.xDisplayPosition = Math.round(absX) - guiLeft;
        s.yDisplayPosition = Math.round(absY) - guiTop;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        // Screen space here (before vanilla's guiLeft/guiTop translate). Running
        // the engine now both draws the panel/slot backgrounds and syncs slot
        // positions for the upcoming item pass.
        host.render(this.width, this.height, mouseX, mouseY);
        // Feed a per-frame MOVE so engine widgets (e.g. toolbar buttons) update
        // their hover state. Vanilla GuiScreen has no reliable per-move callback,
        // and slots derive hover from the shared mouse position instead — only the
        // event-driven widgets need this. Slots/leaves ignore pointer events, so
        // this never disturbs inventory handling.
        host.dispatch(PointerEvent.move(mouseX, mouseY));
        NativeCursors.apply(host.cursors().resolved());
    }

    @Override
    public void drawDefaultBackground() {
        // The engine paints its own translucent panels over the blurred world
        // background (GlobalGuiEvents renders the backdrop). Suppress vanilla's
        // opaque dark gradient so that world stays visible through the UI.
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        // Give engine widgets (e.g. the toolbar buttons overlaid on the frame)
        // the first crack at the click. If one consumes it, skip vanilla entirely
        // so the press doesn't also fall through to slot handling. Slots and other
        // leaves ignore pointer events, so a click on empty space / a slot is not
        // consumed and flows on to the vanilla path below unchanged.
        PointerEvent down = PointerEvent.down(mouseX, mouseY, mouseButton);
        host.dispatch(down);
        if (down.isConsumed()) {
            return;
        }
        int[] saved = expandHitBox();
        try {
            super.mouseClicked(mouseX, mouseY, mouseButton);
        } finally {
            restoreHitBox(saved);
        }
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int which) {
        // `which` is the released button (>=0) or -1 for plain movement. Forward
        // releases so an engine button completes its click; movement hover is
        // handled per-frame in drawGuiContainerBackgroundLayer.
        if (which >= 0) {
            host.dispatch(PointerEvent.up(mouseX, mouseY, which));
        }
        int[] saved = expandHitBox();
        try {
            super.mouseMovedOrUp(mouseX, mouseY, which);
        } finally {
            restoreHitBox(saved);
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        // Left-/right-drag distribution also hit-tests slots through guiLeft, so
        // it needs the same widened box to reach slots laid out past the vanilla
        // rectangle.
        int[] saved = expandHitBox();
        try {
            super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        } finally {
            restoreHitBox(saved);
        }
    }

    /**
     * Temporarily widen the inventory hit-test box to the whole screen and
     * return the saved {@code [guiLeft, guiTop, xSize, ySize]}.
     *
     * <p>Vanilla {@link GuiContainer#mouseClicked} / {@link #mouseMovedOrUp}
     * treat any click whose coordinates land outside the
     * {@code guiLeft..guiLeft+xSize} / {@code guiTop..guiTop+ySize} rectangle as
     * a "drop item outside" gesture — slot id {@code -999}, click mode 4/6 —
     * <em>even when the cursor sits squarely on a real slot</em>. Our engine
     * lays slots out across the entire screen, far beyond that small vanilla
     * rectangle, so an ordinary left-click on a slot was being rewritten into an
     * item-drop. Widening the box to the full screen makes the "outside" test
     * fire only for genuinely off-screen clicks, so each slot click resolves to
     * its real slot number and behaves exactly like a vanilla slot click (fully
     * server-validated — no duplication).
     *
     * <p>Vanilla's hit-test ({@code func_146978_c}) subtracts {@code guiLeft},
     * and the engine stores {@link Slot#xDisplayPosition} relative to the real
     * {@code guiLeft}; so we also rebase the slots to absolute screen space here
     * and undo it in {@link #restoreHitBox}. The next render frame re-syncs slot
     * positions anyway, so the mutation is purely transient.
     */
    private int[] expandHitBox() {
        int[] saved = { guiLeft, guiTop, xSize, ySize };
        java.util.List slots = inventorySlots.inventorySlots;
        for (int i = 0; i < slots.size(); i++) {
            Slot s = (Slot) slots.get(i);
            s.xDisplayPosition += saved[0];
            s.yDisplayPosition += saved[1];
        }
        guiLeft = 0;
        guiTop = 0;
        xSize = this.width;
        ySize = this.height;
        return saved;
    }

    /** Restore the box and slot positions saved by {@link #expandHitBox}. */
    private void restoreHitBox(int[] saved) {
        guiLeft = saved[0];
        guiTop = saved[1];
        xSize = saved[2];
        ySize = saved[3];
        java.util.List slots = inventorySlots.inventorySlots;
        for (int i = 0; i < slots.size(); i++) {
            Slot s = (Slot) slots.get(i);
            s.xDisplayPosition -= saved[0];
            s.yDisplayPosition -= saved[1];
        }
    }

    @Override
    protected void drawGradientRect(int left, int top, int right, int bottom, int startColor, int endColor) {
        // Suppress vanilla's white slot-hover wash — the 0x80FFFFFF gradient
        // GuiContainer.drawScreen paints over the hovered slot. The engine draws
        // its own soft hover bloom per slot, so the vanilla overlay is redundant
        // and only washes out the skin. Every other gradient (tooltips, etc.)
        // still draws normally.
        if (startColor == 0x80FFFFFF && endColor == 0x80FFFFFF) {
            return;
        }
        super.drawGradientRect(left, top, right, bottom, startColor, endColor);
    }

    @Override
    protected void handleMouseClick(Slot slot, int slotId, int clickedButton, int clickType) {
        // Our custom layout has gaps between panels. Releasing the mouse on such
        // a gap inside the gui box yields slotId == -1 with slot == null, which
        // would make the server's Container.slotClick do inventorySlots.get(-1)
        // and throw. Vanilla never has inside-box gaps so this never happens
        // there; here we just swallow it so the held item stays on the cursor.
        // slotId == -999 (a real "drop outside" click) is still forwarded.
        if (slot == null && slotId == -1) {
            return;
        }
        // Subclass interception point (e.g. right-click a slot to sort). When the
        // hook consumes the click, vanilla's slotClick is skipped entirely.
        if (onSlotClick(slot, slotId, clickedButton, clickType)) {
            return;
        }
        super.handleMouseClick(slot, slotId, clickedButton, clickType);
    }

    /**
     * Custom slot-click hook, called before vanilla's {@code slotClick}. Override
     * to add screen-specific behavior (the Luminous chest, for instance, sorts on
     * a right-click). Return {@code true} to consume the click and skip vanilla
     * handling; {@code false} (the default) to let it proceed normally.
     *
     * @param slot         the clicked {@link Slot}, or null for an out-of-slot click
     * @param slotId       container slot index, {@code -999} for "drop outside"
     * @param clickedButton mouse button (0=left, 1=right)
     * @param clickType    vanilla click mode (0=normal, 1=shift, etc.)
     */
    protected boolean onSlotClick(Slot slot, int slotId, int clickedButton, int clickType) {
        return false;
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dWheel = Mouse.getEventDWheel();
        if (dWheel != 0) {
            host.dispatch(com.afterglowui.engine.core.event.PointerEvent.scroll(
                    lastMouseX(), lastMouseY(), Math.signum(dWheel)));
        }
    }

    private int lastMouseX() {
        return Mouse.getEventX() * this.width / this.mc.displayWidth;
    }

    private int lastMouseY() {
        return this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        // Restore the OS arrow so a custom cursor doesn't persist after close.
        NativeCursors.apply(com.afterglowui.engine.core.cursor.Cursor.DEFAULT);
    }
}
