package com.afterglowui.client;

import com.afterglowui.ContainerEmpty;
import com.afterglowui.client.shader.GLSLShader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class GuiCyberInventory extends GuiContainer {
    private static final ResourceLocation GUI_TEXTURE = new ResourceLocation("AfterglowUI", "textures/gui/cyber_frame.png");
    private long openTime;
    private final GLSLShader grayShader = new GLSLShader();
    private boolean shadersLoaded = false;
    
    public int lastMouseX;
    public int lastMouseY;
    private RenderItem originalRenderItem;

    public GuiCyberInventory(EntityPlayer player) {
        super(new ContainerEmpty(player.inventory));
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.openTime = System.currentTimeMillis();
        
        if (!shadersLoaded) {
            grayShader.init("afterglowui:shaders/core/grayscale_item.vsh", "afterglowui:shaders/core/grayscale_item.fsh");
            shadersLoaded = true;
        }
        
        // Swap with CyberRenderItem to intercept item rendering
        if (!(itemRender instanceof CyberRenderItem)) {
            this.originalRenderItem = itemRender;
            itemRender = new CyberRenderItem();
        }
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        // Restore original RenderItem
        if (this.originalRenderItem != null) {
            itemRender = this.originalRenderItem;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        
        long elapsed = System.currentTimeMillis() - openTime;
        float t = Math.min(1.0F, elapsed / 150.0F);
        
        // Scale opening animation S(t) = 3t^2 - 2t^3 (Smoothstep)
        float scale = 3.0F * t * t - 2.0F * t * t * t;
        
        GL11.glPushMatrix();
        
        // Translate to screen center and apply scale
        float cx = this.width / 2.0F;
        float cy = this.height / 2.0F;
        GL11.glTranslatef(cx, cy, 0.0F);
        GL11.glScalef(scale, scale, 1.0F);
        GL11.glTranslatef(-cx, -cy, 0.0F);
        
        // Parallax Displacement Matrix: Max 5px opposite to mouse movement
        float dx = -((mouseX - cx) / cx) * 5.0F;
        float dy = -((mouseY - cy) / cy) * 5.0F;
        GL11.glTranslatef(dx, dy, 0.0F);

        super.drawScreen(mouseX, mouseY, partialTicks);
        
        GL11.glPopMatrix();
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int sx = (this.width - this.xSize) / 2;
        int sy = (this.height - this.ySize) / 2;

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(GUI_TEXTURE);
        this.drawTexturedModalRect(sx, sy, 0, 0, this.xSize, this.ySize);
        GL11.glDisable(GL11.GL_BLEND);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = "Afterglow Cyber Terminal";
        this.fontRendererObj.drawString(title, this.xSize / 2 - this.fontRendererObj.getStringWidth(title) / 2, 6, 0xFF2D95);

        // Mouse is in screen space; foreground layer is translated to guiLeft/guiTop.
        int localMouseX = mouseX - this.guiLeft;
        int localMouseY = mouseY - this.guiTop;

        float time = (float) (System.currentTimeMillis() % 1000000L);
        float pulse = 0.62F + 0.38F * (float) Math.sin(time * 0.0042);

        // Animated neon rounded rings on EVERY slot (synthwave pink -> red drift).
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LINE_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);

        for (Object obj : this.inventorySlots.inventorySlots) {
            Slot slot = (Slot) obj;
            boolean hovered = localMouseX >= slot.xDisplayPosition - 1
                    && localMouseX < slot.xDisplayPosition + 17
                    && localMouseY >= slot.yDisplayPosition - 1
                    && localMouseY < slot.yDisplayPosition + 17;
            drawNeonRing(slot.xDisplayPosition, slot.yDisplayPosition, pulse, hovered);
        }

        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glPopAttrib();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    // Rounded (octagon) neon halo + ring around one 16x16 slot, in local coords.
    private void drawNeonRing(int sx, int sy, float pulse, boolean hovered) {
        float x0 = sx - 1, y0 = sy - 1, x1 = sx + 17, y1 = sy + 17;
        float c = 4.0F;

        float redMix = 0.5F + 0.5F * (float) Math.sin((sx + sy) * 0.05 + pulse * 1.7);
        redMix *= redMix * 0.6F;
        float er = 1.0F;                       // hot pink R == neon red R
        float eg = 0.176F + (0.05F - 0.176F) * redMix;
        float eb = 0.584F + (0.18F - 0.584F) * redMix;

        // Soft outer halo.
        float haloA = (hovered ? 0.30F : 0.12F) * (0.7F + 0.3F * pulse);
        GL11.glColor4f(er, eg, eb, haloA);
        GL11.glLineWidth(hovered ? 5.0F : 3.0F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        octagon(x0 - 1, y0 - 1, x1 + 1, y1 + 1, c + 1.0F);
        GL11.glEnd();

        // Hovered inner fill.
        if (hovered) {
            float cx = (x0 + x1) * 0.5F, cy = (y0 + y1) * 0.5F;
            GL11.glColor4f(er, eg, eb, 0.18F * (0.75F + 0.25F * pulse));
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(cx, cy);
            octagon(x0, y0, x1, y1, c);
            GL11.glVertex2f(x0 + c, y0); // close fan
            GL11.glEnd();
        }

        // Crisp neon ring.
        float lineA = (hovered ? 1.0F : 0.55F) * (0.7F + 0.3F * pulse);
        GL11.glColor4f(er, eg, eb, lineA);
        GL11.glLineWidth(hovered ? 2.0F : 1.0F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        octagon(x0, y0, x1, y1, c);
        GL11.glEnd();
    }

    private static void octagon(float x0, float y0, float x1, float y1, float c) {
        GL11.glVertex2f(x0 + c, y0);
        GL11.glVertex2f(x1 - c, y0);
        GL11.glVertex2f(x1, y0 + c);
        GL11.glVertex2f(x1, y1 - c);
        GL11.glVertex2f(x1 - c, y1);
        GL11.glVertex2f(x0 + c, y1);
        GL11.glVertex2f(x0, y1 - c);
        GL11.glVertex2f(x0, y0 + c);
    }

    public boolean isMouseOverSlot(Slot slot, int mouseX, int mouseY) {
        int x = this.guiLeft + slot.xDisplayPosition;
        int y = this.guiTop + slot.yDisplayPosition;
        return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
    }

    public Slot getSlotAtCoords(int x, int y) {
        for (Object obj : this.inventorySlots.inventorySlots) {
            Slot slot = (Slot) obj;
            if (slot.xDisplayPosition == x && slot.yDisplayPosition == y) {
                return slot;
            }
        }
        return null;
    }

    private static class CyberRenderItem extends RenderItem {
        @Override
        public void renderItemAndEffectIntoGUI(FontRenderer fontRenderer, TextureManager textureManager, ItemStack stack, int x, int y) {
            if (stack == null) return;
            GuiScreen current = Minecraft.getMinecraft().currentScreen;
            if (current instanceof GuiCyberInventory) {
                GuiCyberInventory gui = (GuiCyberInventory) current;
                Slot slot = gui.getSlotAtCoords(x, y);
                if (slot != null) {
                    boolean isHovered = gui.isMouseOverSlot(slot, gui.lastMouseX, gui.lastMouseY);
                    if (isHovered) {
                        GL11.glPushMatrix();
                        GL11.glTranslatef(x + 8, y + 8, 0.0F);
                        GL11.glScalef(1.1F, 1.1F, 1.0F);
                        GL11.glTranslatef(-(x + 8), -(y + 8), 0.0F);
                        
                        GL11.glFlush();
                        gui.grayShader.bind();
                        gui.grayShader.setUniform1i("texture", 0);
                        gui.grayShader.setUniform1f("u_gray_active", 0.0F);
                        gui.grayShader.setUniform1f("u_chromatic_active", 1.0F);
                        
                        super.renderItemAndEffectIntoGUI(fontRenderer, textureManager, stack, x, y);
                        
                        GL11.glFlush();
                        gui.grayShader.unbind();
                        
                        GL11.glPopMatrix();
                        return;
                    } else {
                        GL11.glFlush();
                        gui.grayShader.bind();
                        gui.grayShader.setUniform1i("texture", 0);
                        gui.grayShader.setUniform1f("u_gray_active", 1.0F);
                        gui.grayShader.setUniform1f("u_chromatic_active", 0.0F);
                        
                        super.renderItemAndEffectIntoGUI(fontRenderer, textureManager, stack, x, y);
                        
                        GL11.glFlush();
                        gui.grayShader.unbind();
                        return;
                    }
                }
            }
            super.renderItemAndEffectIntoGUI(fontRenderer, textureManager, stack, x, y);
        }

        @Override
        public void renderItemOverlayIntoGUI(FontRenderer fontRenderer, TextureManager textureManager, ItemStack stack, int x, int y, String text) {
            if (stack == null) return;
            GuiScreen current = Minecraft.getMinecraft().currentScreen;
            if (current instanceof GuiCyberInventory) {
                GuiCyberInventory gui = (GuiCyberInventory) current;
                Slot slot = gui.getSlotAtCoords(x, y);
                if (slot != null) {
                    boolean isHovered = gui.isMouseOverSlot(slot, gui.lastMouseX, gui.lastMouseY);
                    if (isHovered) {
                        GL11.glPushMatrix();
                        GL11.glTranslatef(x + 8, y + 8, 0.0F);
                        GL11.glScalef(1.1F, 1.1F, 1.0F);
                        GL11.glTranslatef(-(x + 8), -(y + 8), 0.0F);
                        
                        super.renderItemOverlayIntoGUI(fontRenderer, textureManager, stack, x, y, text);
                        
                        GL11.glPopMatrix();
                        return;
                    } else {
                        super.renderItemOverlayIntoGUI(fontRenderer, textureManager, stack, x, y, text);
                        return;
                    }
                }
            }
            super.renderItemOverlayIntoGUI(fontRenderer, textureManager, stack, x, y, text);
        }
    }
}
