package com.afterglowui.engine.core.theme;

import com.afterglowui.engine.core.graphics.Color;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Process-wide registry mapping a theme {@code id} to a {@link ScreenTheme} —
 * the AfterglowUI equivalent of Luminous's {@code ScreenThemeRegistry}. Screens hold
 * only an id (e.g. {@code "base"}); this resolves it to assets + colors so the
 * texture paths live in exactly one place.
 *
 * <p>The twelve built-in themes correspond to the {@code container/<key>/}
 * texture folders shipped in the UI kit (borrowed from the Luminous asset set).
 * {@code "base"} is an alias for {@code loliutility}, the default skin.
 */
public final class ScreenThemeRegistry {

    private static final Map<String, ScreenTheme> THEMES = new LinkedHashMap<String, ScreenTheme>();
    private static ScreenTheme defaultTheme;

    static {
        registerBuiltinThemes();
    }

    private ScreenThemeRegistry() { }

    /** Register (or replace) a theme under its {@link ScreenTheme#id}. */
    public static void register(ScreenTheme theme) {
        THEMES.put(theme.id, theme);
    }

    /**
     * Resolve a theme id. Unknown ids fall back to the default theme so a screen
     * with a typo still renders rather than NPE-ing.
     */
    public static ScreenTheme get(String id) {
        ScreenTheme t = THEMES.get(id);
        return t != null ? t : defaultTheme;
    }

    public static boolean has(String id) {
        return THEMES.containsKey(id);
    }

    public static ScreenTheme defaultTheme() {
        return defaultTheme;
    }

    /** All registered themes, insertion-ordered (for theme pickers). */
    public static Collection<ScreenTheme> all() {
        return Collections.unmodifiableCollection(THEMES.values());
    }

    private static void registerBuiltinThemes() {
        // Synthwave/neon palette accents per family; glow is the title-banner tint.
        int pink   = Color.rgb(0xFF, 0x2D, 0x95);
        int cyan   = Color.rgb(0x35, 0xE0, 0xE8);
        int gold   = Color.rgb(0xFF, 0xC8, 0x4B);
        int green  = Color.rgb(0x5C, 0xE0, 0x6B);
        int violet = Color.rgb(0xB0, 0x6B, 0xFF);
        int red    = Color.rgb(0xFF, 0x4B, 0x4B);
        int blue   = Color.rgb(0x4B, 0x9B, 0xFF);
        int silver = Color.rgb(0xC4, 0xC8, 0xCE); // neutral steel-grey for the vanilla skin

        register(new ScreenTheme("vanila",               "vanila",               silver, 2, "Vanilla (grey)"));
        register(new ScreenTheme("loliutility",          "loliutility",          pink,   2, "Loli Utility"));
        register(new ScreenTheme("decorative",           "decorative",           gold,   2, "Decorative"));
        register(new ScreenTheme("industrialization",    "industrialization",    cyan,   2, "Industrialization"));
        register(new ScreenTheme("miscellaneous",        "miscellaneous",        violet, 2, "Miscellaneous"));
        register(new ScreenTheme("infinity",             "infinity",             cyan,   2, "Infinity"));
        register(new ScreenTheme("pokestorm",            "pokestorm",            blue,   2, "Pokestorm"));
        register(new ScreenTheme("forestry",             "forestry",             green,  2, "Forestry"));
        register(new ScreenTheme("blood_magic",          "blood_magic",          red,    2, "Blood Magic"));
        register(new ScreenTheme("elder_magic",          "elder_magic",          violet, 2, "Elder Magic"));
        register(new ScreenTheme("elven_magic",          "elven_magic",          green,  2, "Elven Magic"));
        register(new ScreenTheme("draconic_evolution",   "draconic_evolution",   cyan,   2, "Draconic Evolution"));
        register(new ScreenTheme("shattered_dimensions", "shattered_dimensions", gold,   2, "Shattered Dimensions"));

        // "base" is the default alias (Luminous maps base -> loliutility).
        ScreenTheme base = new ScreenTheme("base", "loliutility", pink, 2, "Base");
        register(base);
        defaultTheme = base;
    }
}
