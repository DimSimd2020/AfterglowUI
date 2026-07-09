package com.afterglowui.engine.impl.text;

import java.util.HashMap;
import java.util.Map;

/**
 * Lazily loads and caches {@link BitmapFont}s by name from the {@code AfterglowUI}
 * resource domain. A name that fails to load is cached as {@code null} so the
 * renderer falls back to the vanilla font without retrying every frame.
 */
public final class FontRegistry {
    private static final String DOMAIN = "afterglowui";
    private static final Map<String, BitmapFont> CACHE = new HashMap<String, BitmapFont>();

    private FontRegistry() { }

    /** The named bitmap font, or {@code null} if missing/unparseable. */
    public static BitmapFont get(String name) {
        if (name == null) return null;
        if (CACHE.containsKey(name)) {
            return CACHE.get(name);
        }
        BitmapFont font = BitmapFont.load(DOMAIN, name);
        CACHE.put(name, font); // cache null too, so we don't reload every frame
        return font;
    }
}
