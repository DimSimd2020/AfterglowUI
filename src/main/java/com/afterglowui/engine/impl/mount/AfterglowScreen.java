package com.afterglowui.engine.impl.mount;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.event.KeyboardEvent;
import com.afterglowui.engine.core.event.PointerEvent;
import com.afterglowui.engine.core.graphics.Renderer;
import com.afterglowui.engine.impl.graphics.MinecraftRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Mouse;

/**
 * Bridges a AfterglowUI widget tree onto a Minecraft {@link GuiScreen}. Subclass it
 * and return your root widget from {@link #buildRoot()}; the base wires up the
 * per-frame render pipeline and translates Minecraft input callbacks into the
 * engine's event types.
 *
 * <p>Every frame: {@link #drawScreen} runs the host's measure→layout→draw at
 * the scaled GUI resolution. Mouse/keyboard callbacks are mapped to
 * {@link PointerEvent}/{@link KeyboardEvent} and dispatched into the tree.
 */
public abstract class AfterglowScreen extends GuiScreen {
    private final Renderer renderer = new MinecraftRenderer();
    private final MinecraftEnvironment environment = new MinecraftEnvironment(renderer);
    private final UIHost host = new UIHost(environment);

    protected UIHost host() { return host; }

    /** Build the root widget for this screen. Called once in {@link #initGui}. */
    protected abstract Widget buildRoot();

    @Override
    public void initGui() {
        super.initGui();
        host.setRoot(buildRoot());
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        float w = res.getScaledWidth();
        float h = res.getScaledHeight();
        host.render(w, h, mouseX, mouseY);
        NativeCursors.apply(host.cursors().resolved());
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        // Restore the OS arrow so a custom cursor doesn't persist after close.
        NativeCursors.apply(com.afterglowui.engine.core.cursor.Cursor.DEFAULT);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        host.dispatch(PointerEvent.down(mouseX, mouseY, mouseButton));
    }

    @Override
    protected void mouseMovedOrUp(int mouseX, int mouseY, int which) {
        super.mouseMovedOrUp(mouseX, mouseY, which);
        // `which` is the released button (>=0) or -1 for plain movement.
        if (which >= 0) {
            host.dispatch(PointerEvent.up(mouseX, mouseY, which));
        } else {
            int held = -1;
            if (Mouse.isButtonDown(0)) held = 0;
            else if (Mouse.isButtonDown(1)) held = 1;
            else if (Mouse.isButtonDown(2)) held = 2;
            if (held >= 0) {
                host.dispatch(PointerEvent.drag(mouseX, mouseY, held));
            } else {
                host.dispatch(PointerEvent.move(mouseX, mouseY));
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        KeyboardEvent ke = KeyboardEvent.keyDown(typedChar, keyCode);
        host.dispatch(ke);
        if (ke.isConsumed()) {
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int dWheel = Mouse.getEventDWheel();
        if (dWheel != 0) {
            ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
            int mx = Mouse.getEventX() * res.getScaledWidth() / mc.displayWidth;
            int my = res.getScaledHeight() - Mouse.getEventY() * res.getScaledHeight() / mc.displayHeight - 1;
            host.dispatch(PointerEvent.scroll(mx, my, Math.signum(dWheel)));
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
