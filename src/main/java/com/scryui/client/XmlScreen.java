package com.scryui.client;

import com.scryui.engine.core.Widget;
import com.scryui.engine.core.graphics.Color;
import com.scryui.engine.core.graphics.TextStyle;
import com.scryui.engine.core.widget.Text;
import com.scryui.engine.impl.image.RuntimeAtlas;
import com.scryui.engine.impl.mount.ScryScreen;
import com.scryui.engine.xml.ScreenDefinition;
import com.scryui.engine.xml.ScreenXmlParser;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import java.io.InputStream;

/**
 * Loads a screen XML produced by the visual editor and mounts it as a real
 * {@link ScryScreen}. This is the link between the editor's exported
 * {@code screen.xml}, the {@link ScreenXmlParser}, and the engine: it pulls the
 * shared atlases from {@link ScryUIAtlases}, parses the XML against them, and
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
public final class XmlScreen extends ScryScreen {

    private static final String DOMAIN = "scryui";

    private final String xmlPath;
    private ScreenDefinition definition;

    public XmlScreen(String xmlPath) {
        this.xmlPath = xmlPath;
    }

    @Override
    protected Widget buildRoot() {
        RuntimeAtlas atlas = ScryUIAtlases.ui();
        if (!atlas.isBuilt()) {
            return errorLabel("ScryUI: атлас не собрался (см. лог)");
        }

        // Buttons route their action string here; unknown actions just close.
        ScreenXmlParser parser = new ScreenXmlParser(atlas.atlas(), new ScreenXmlParser.ActionBinder() {
            @Override public void run(String action) {
                handleAction(action);
            }
        }).barAtlas(ScryUIAtlases.bars());

        InputStream in = openXml();
        if (in == null) {
            return errorLabel("ScryUI: не найден " + xmlPath);
        }
        try {
            this.definition = parser.parse(in);
        } finally {
            closeQuietly(in);
        }

        if (definition.root == null) {
            return errorLabel("ScryUI: пустой/битый экран " + xmlPath);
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
            System.err.println("[ScryUI] Cannot open screen XML " + xmlPath + ": " + e);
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
