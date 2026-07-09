package com.afterglowui.engine.core.image;

import com.afterglowui.engine.core.graphics.Texture;

import java.util.HashMap;
import java.util.Map;

/**
 * A texture atlas: one backing {@link Texture} plus a name→{@link AtlasRegion}
 * map. Icons packed into a single atlas draw without GL texture switches, which
 * is the performance win for GUIs with many small images. Regions are usually
 * loaded from a {@code .regions} manifest ({@code name=x,y,w,h} per line).
 */
public final class Atlas {
    private final Texture texture;
    private final Map<String, AtlasRegion> regions = new HashMap<String, AtlasRegion>();

    public Atlas(Texture texture) {
        this.texture = texture;
    }

    public Texture texture() {
        return texture;
    }

    /** Define a region by pixel rect; UVs are computed from the atlas size. */
    public Atlas define(String name, int x, int y, int w, int h) {
        regions.put(name, new AtlasRegion(name, x, y, w, h, texture.width(), texture.height()));
        return this;
    }

    public AtlasRegion region(String name) {
        return regions.get(name);
    }

    public boolean has(String name) {
        return regions.containsKey(name);
    }

    /**
     * Parse a {@code .regions} manifest body: one {@code name=x,y,w,h} per line,
     * blank lines and {@code #} comments ignored. Returns this for chaining.
     */
    public Atlas defineFromManifest(String manifest) {
        for (String raw : manifest.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String name = line.substring(0, eq).trim();
            String[] parts = line.substring(eq + 1).split(",");
            if (parts.length != 4) continue;
            try {
                int x = Integer.parseInt(parts[0].trim());
                int y = Integer.parseInt(parts[1].trim());
                int w = Integer.parseInt(parts[2].trim());
                int h = Integer.parseInt(parts[3].trim());
                define(name, x, y, w, h);
            } catch (NumberFormatException ignored) {
                // skip malformed line
            }
        }
        return this;
    }
}
