package com.afterglowui.client;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.TextStyle;
import com.afterglowui.engine.core.widget.Text;
import com.afterglowui.engine.impl.image.RuntimeAtlas;
import com.afterglowui.engine.impl.mount.AfterglowScreen;
import com.afterglowui.engine.xml.ScreenDefinition;
import com.afterglowui.engine.xml.ScreenXmlParser;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import java.io.InputStream;

/**
 * Loads a screen XML produced by the visual editor and mounts it as a real
 * {@link AfterglowScreen}. This is the link between the editor's exported
 * {@code screen.xml}, the {@link ScreenXmlParser}, and the engine: it pulls the
 * shared atlases from {@link AfterglowUIAtlases}, parses the XML against them, and
 * draws the parsed widget tree.
 *
 * <p>The world-blur and the top/bottom pink-wave glow are <b>not</b> done here:
 * {@link GlobalGuiEvents#onDrawScreenPre} already blurs the whole framebuffer
 * (and draws the wave glow) before any in-world {@link net.minecraft.client.gui.GuiScreen}
 * paints, so the panel ends up crisp on top of the blurred world automatically.
 *
 * <p>Open with
 * {@code Minecraft.getMinecraft().displayGuiScreen(new XmlScreen("ui_kit/examples/demo_screen.xml"));}
 */
public final class XmlScreen extends AfterglowScreen {

    private static final String DOMAIN = "AfterglowUI";

    private final String xmlPath;
    private ScreenDefinition definition;

    public XmlScreen(String xmlPath) {
        this.xmlPath = xmlPath;
    }

    @Override
    protected Widget buildRoot() {
        RuntimeAtlas atlas = AfterglowUIAtlases.ui();
        if (!atlas.isBuilt()) {
            return errorLabel("AfterglowUI: атлас не собрался (см. лог)");
        }

        // Buttons route their action string here; unknown actions just close.
        ScreenXmlParser parser = new ScreenXmlParser(atlas.atlas(), new ScreenXmlParser.ActionBinder() {
            @Override public void run(String action) {
                handleAction(action);
            }
        }).barAtlas(AfterglowUIAtlases.bars());

        InputStream in = openXml();
        if (in == null) {
            return errorLabel("AfterglowUI: не найден " + xmlPath);
        }
        try {
            this.definition = parser.parse(in);
        } finally {
            closeQuietly(in);
        }

        if (definition.root == null) {
            return errorLabel("AfterglowUI: пустой/битый экран " + xmlPath);
        }
        // No per-panel blur/glow here: GlobalGuiEvents blurs the world and draws
        // the wave glow behind every in-world GUI, so the panel stays crisp.
        return definition.root;
    }

    /** Handle a button {@code action}. Override-friendly; defaults cover close. */
    protected void handleAction(String action) {
        if (action == null || action.isEmpty()
                || "close".equals(action) || "cancel".equals(action) || "confirm".equals(action)) {
            Minecraft.getMinecraft().displayGuiScreen(null);
        }
        // Unknown actions are ignored (left for game code to extend).
    }

    private InputStream openXml() {
        try {
            return Minecraft.getMinecraft().getResourceManager()
                    .getResource(new ResourceLocation(DOMAIN, xmlPath)).getInputStream();
        } catch (Exception e) {
            System.err.println("[AfterglowUI] Cannot open screen XML " + xmlPath + ": " + e);
            return null;
        }
    }

    private static Widget errorLabel(String message) {
        return new Text(message).style(new TextStyle(Color.rgb(0xFF, 0x55, 0x77), 1f, true, true));
    }

    private static void closeQuietly(InputStream in) {
        if (in != null) {
            try { in.close(); } catch (Exception ignored) { }
        }
    }
}
