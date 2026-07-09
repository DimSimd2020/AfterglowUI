package com.afterglowui.engine.impl.image;

import com.afterglowui.engine.core.graphics.Texture;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.impl.graphics.MinecraftTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Builds one GPU sprite sheet at runtime from many individual element PNGs.
 *
 * <p>Workflow: read an index manifest ({@code name=texturePath} per line),
 * decode every PNG via the Minecraft resource manager into a {@link BufferedImage},
 * shelf-pack them into a single power-of-two {@link BufferedImage}, upload it as
 * one {@link DynamicTexture}, and expose the packed rectangles as an
 * {@link Atlas} (name → UV region). Drawing any element then needs zero texture
 * switches — this is the "keep elements as separate textures for convenience,
 * merge into one sprite at runtime" workflow.
 */
public final class RuntimeAtlas {
    private final ResourceLocation indexLocation;
    private final String domain;

    private Atlas atlas;
    private DynamicTexture dynamicTexture;
    private ResourceLocation dynamicLocation;
    private MinecraftTexture backingTexture;
    private int width;
    private int height;

    /**
     * @param domain        resource domain (e.g. "AfterglowUI")
     * @param indexPath     path within the domain to the index manifest
     *                      (e.g. "ui_kit/ui_kit.index")
     */
    public RuntimeAtlas(String domain, String indexPath) {
        this.domain = domain;
        this.indexLocation = new ResourceLocation(domain, indexPath);
    }

    public Atlas atlas() {
        return atlas;
    }

    public Texture texture() {
        return backingTexture;
    }

    public boolean isBuilt() {
        return atlas != null;
    }

    /** One entry to pack. */
    private static final class Entry {
        final String name;
        final BufferedImage image;
        int x, y;
        Entry(String name, BufferedImage image) {
            this.name = name;
            this.image = image;
        }
        int w() { return image.getWidth(); }
        int h() { return image.getHeight(); }
    }

    /**
     * Load every element listed in the manifest and pack them. Safe to call on
     * the client thread during init or first GUI open. Throws nothing fatal:
     * missing elements are skipped with a logged warning.
     */
    public void build() {
        List<Entry> entries = loadEntries();
        if (entries.isEmpty()) {
            return;
        }
        // Shelf-pack: sort tallest-first, lay rows left to right wrapping at maxW.
        Collections.sort(entries, new Comparator<Entry>() {
            @Override public int compare(Entry a, Entry b) {
                return Integer.compare(b.h(), a.h());
            }
        });

        int maxW = 512;
        int pad = 1;
        int cursorX = 0, cursorY = 0, rowH = 0, usedW = 0;
        for (Entry e : entries) {
            if (cursorX + e.w() + pad > maxW) {
                cursorX = 0;
                cursorY += rowH + pad;
                rowH = 0;
            }
            e.x = cursorX;
            e.y = cursorY;
            cursorX += e.w() + pad;
            if (e.w() > usedW) usedW = Math.min(maxW, cursorX);
            if (e.h() > rowH) rowH = e.h();
        }
        int totalH = cursorY + rowH;

        this.width = nextPow2(Math.max(usedW, maxW));
        this.height = nextPow2(totalH);

        BufferedImage sheet = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        for (Entry e : entries) {
            g.drawImage(e.image, e.x, e.y, null);
        }
        g.dispose();

        if (this.dynamicTexture != null) {
            this.dynamicTexture.deleteGlTexture();
            this.dynamicTexture = null;
        }
        if (this.dynamicLocation != null) {
            Minecraft.getMinecraft().getTextureManager().deleteTexture(this.dynamicLocation);
            this.dynamicLocation = null;
        }

        this.dynamicTexture = new DynamicTexture(sheet);
        this.dynamicLocation = Minecraft.getMinecraft().getTextureManager()
                .getDynamicTextureLocation(domain + "_runtime_atlas", dynamicTexture);
        this.backingTexture = new MinecraftTexture(this.dynamicLocation, width, height);

        Atlas built = new Atlas(backingTexture);
        for (Entry e : entries) {
            built.define(e.name, e.x, e.y, e.w(), e.h());
        }
        this.atlas = built;
    }

    public void dispose() {
        if (dynamicTexture != null) {
            dynamicTexture.deleteGlTexture();
            dynamicTexture = null;
        }
        if (dynamicLocation != null) {
            Minecraft.getMinecraft().getTextureManager().deleteTexture(dynamicLocation);
            dynamicLocation = null;
        }
        this.atlas = null;
    }

    private List<Entry> loadEntries() {
        List<Entry> entries = new ArrayList<Entry>();
        List<String[]> lines = readManifest();
        // Manifest paths are written relative to the index file's own directory
        // (e.g. the index at "ui_kit/ui_kit.index" lists "textures/..."), so
        // resolve them against that directory rather than the domain root.
        String baseDir = indexDir();
        for (String[] kv : lines) {
            String name = kv[0];
            String path = kv[1];
            BufferedImage img = decode(new ResourceLocation(domain, baseDir + path));
            if (img != null) {
                entries.add(new Entry(name, img));
            }
        }
        return entries;
    }

    /** Directory of the index file within the domain (with trailing slash), or
     *  "" when the index sits at the domain root. */
    private String indexDir() {
        String p = indexLocation.getResourcePath();
        int slash = p.lastIndexOf('/');
        return slash < 0 ? "" : p.substring(0, slash + 1);
    }

    private List<String[]> readManifest() {
        List<String[]> out = new ArrayList<String[]>();
        InputStream in = null;
        try {
            in = Minecraft.getMinecraft().getResourceManager()
                    .getResource(indexLocation).getInputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                int eq = trimmed.indexOf('=');
                if (eq < 0) continue;
                out.add(new String[]{ trimmed.substring(0, eq).trim(),
                                      trimmed.substring(eq + 1).trim() });
            }
        } catch (Exception e) {
            System.err.println("[AfterglowUI] Failed to read atlas index " + indexLocation + ": " + e);
        } finally {
            closeQuietly(in);
        }
        return out;
    }

    private BufferedImage decode(ResourceLocation loc) {
        InputStream in = null;
        try {
            in = Minecraft.getMinecraft().getResourceManager()
                    .getResource(loc).getInputStream();
            return ImageIO.read(in);
        } catch (Exception e) {
            System.err.println("[AfterglowUI] Missing UI element: " + loc);
            return null;
        } finally {
            closeQuietly(in);
        }
    }

    private static void closeQuietly(InputStream in) {
        if (in != null) {
            try { in.close(); } catch (Exception ignored) { }
        }
    }

    private static int nextPow2(int v) {
        int p = 1;
        while (p < v) p <<= 1;
        return p;
    }
}
