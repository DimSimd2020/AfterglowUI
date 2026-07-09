package com.afterglowui.client;

import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.impl.graphics.MinecraftTexture;
import com.afterglowui.engine.impl.image.RuntimeAtlas;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * Lazily builds and caches the shared AfterglowUI atlases. Both {@link XmlScreen} and
 * engine-based container screens use these, and building the runtime atlas
 * (decode + pack every UI PNG) is expensive, so it is done once per game session.
 */
public final class AfterglowUIAtlases {
    private static final String DOMAIN = "afterglowui";

    private static RuntimeAtlas uiAtlas;     // all UI element PNGs, packed at runtime
    private static Atlas barAtlas;           // bar_assets.png sub-regions
    private static MinecraftTexture titleGlowTex; // title banner glow (too wide for the atlas)
    private static MinecraftTexture brewArrowTex;   // brewing-stand progress arrow mask
    private static MinecraftTexture brewBubblesTex; // brewing-stand bubbles mask
    private static MinecraftTexture furnaceFireTex;  // furnace burn flame (natural colour)
    private static MinecraftTexture furnaceArrowTex; // furnace cook arrow mask

    private AfterglowUIAtlases() { }

    /** The packed UI element atlas (slots, frames, icons…). May be unbuilt if
     *  resources are missing — check {@link RuntimeAtlas#isBuilt()}. */
    public static RuntimeAtlas ui() {
        if (uiAtlas == null) {
            uiAtlas = new RuntimeAtlas(DOMAIN, "ui_kit/ui_kit.index");
            uiAtlas.build();
        }
        return uiAtlas;
    }

    /** The bar-fill atlas built from bar_assets.png + its .regions manifest. */
    public static Atlas bars() {
        if (barAtlas == null) {
            MinecraftTexture tex = new MinecraftTexture(
                    DOMAIN, "ui_kit/textures/widgets/bar_assets.png", 256, 256);
            Atlas a = new Atlas(tex);
            String manifest = readResource("ui_kit/textures/widgets/bar_assets.png.regions");
            if (manifest != null) {
                a.defineFromManifest(manifest);
            }
            barAtlas = a;
        }
        return barAtlas;
    }

    /** The title banner glow (640×156), loaded as its own texture because it is
     *  wider than the packed UI atlas. Drawn behind the title plaque. */
    public static MinecraftTexture titleGlow() {
        if (titleGlowTex == null) {
            titleGlowTex = new MinecraftTexture(
                    DOMAIN, "ui_kit/textures/container/title/glow.png", 640, 156);
        }
        return titleGlowTex;
    }

    /** White-alpha mask of the brewing-stand progress arrow (9×28), tinted at
     *  draw time and clipped by height to show brew progress. */
    public static MinecraftTexture brewArrow() {
        if (brewArrowTex == null) {
            brewArrowTex = new MinecraftTexture(
                    DOMAIN, "ui_kit/textures/widgets/brew/arrow.png", 9, 28);
        }
        return brewArrowTex;
    }

    /** White-alpha mask of the brewing-stand bubbles (12×29), tinted at draw time
     *  and animated by cycling its visible height. */
    public static MinecraftTexture brewBubbles() {
        if (brewBubblesTex == null) {
            brewBubblesTex = new MinecraftTexture(
                    DOMAIN, "ui_kit/textures/widgets/brew/bubbles.png", 12, 29);
        }
        return brewBubblesTex;
    }

    /** Furnace burn flame (14×14), kept in its natural colour and clipped to
     *  height to show remaining burn time. */
    public static MinecraftTexture furnaceFire() {
        if (furnaceFireTex == null) {
            furnaceFireTex = new MinecraftTexture(
                    DOMAIN, "ui_kit/textures/widgets/furnace/fire.png", 14, 14);
        }
        return furnaceFireTex;
    }

    /** White-alpha mask of the furnace cook arrow (24×16), tinted at draw time and
     *  clipped by width to show cook progress. */
    public static MinecraftTexture furnaceArrow() {
        if (furnaceArrowTex == null) {
            furnaceArrowTex = new MinecraftTexture(
                    DOMAIN, "ui_kit/textures/widgets/furnace/arrow.png", 24, 16);
        }
        return furnaceArrowTex;
    }

    static String readResource(String path) {
        InputStream in = null;
        try {
            in = Minecraft.getMinecraft().getResourceManager()
                    .getResource(new ResourceLocation(DOMAIN, path)).getInputStream();
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            System.err.println("[AfterglowUI] Cannot read resource " + path + ": " + e);
            return null;
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) { }
            }
        }
    }
}
