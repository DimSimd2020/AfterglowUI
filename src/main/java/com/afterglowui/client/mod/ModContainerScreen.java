package com.afterglowui.client.mod;

import com.afterglowui.client.AfterglowUIAtlases;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.TextStyle;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.layout.Alignment;
import com.afterglowui.engine.core.layout.Arrangement;
import com.afterglowui.engine.core.layout.Box;
import com.afterglowui.engine.core.layout.Column;
import com.afterglowui.engine.core.layout.Row;
import com.afterglowui.engine.core.modifier.ModifiedWidget;
import com.afterglowui.engine.core.modifier.Modifier;
import com.afterglowui.engine.core.widget.ImageView;
import com.afterglowui.engine.core.widget.NineSlice;
import com.afterglowui.engine.core.widget.Outline;
import com.afterglowui.engine.core.widget.SlotWidget;
import com.afterglowui.engine.dsl.UI;
import net.minecraft.inventory.Container;

import java.util.ArrayList;
import java.util.List;

/**
 * The template-method layer for themed "mod" container screens — the AfterglowUI
 * counterpart of Luminous's {@code ModContainerScreen}. It owns the whole screen
 * skeleton so a concrete screen only fills in the machine-specific bits:
 *
 * <pre>{@code
 * buildRoot()                       (final — fixed skeleton)
 *   ├─ buildTitle()                 (themed glow banner + name)
 *   ├─ buildMachineInventory()      (themed nine-slice frame around …)
 *   │     └─ buildMachineContent()  (ABSTRACT — your slot grid)
 *   └─ buildPlayerInventory()       (3×9 inventory + 9 hotbar, framed)
 * }</pre>
 *
 * Everything but {@link #getTitle()} and {@link #buildMachineContent()} has a
 * sensible default, so a chest screen is a handful of lines (see
 * {@code ChestScreen}). Slot indices follow the vanilla convention: the player
 * inventory + hotbar are the last 36 slots of the container, and the machine
 * occupies indices {@code 0 .. total-36}.
 */
public abstract class ModContainerScreen extends ThemedContainerScreen {

    /** Standard slot cell (16px item + 1px border each side). */
    protected static final float SLOT = 18f;
    private static final int PLAYER_BLOCK = 36; // 27 inventory + 9 hotbar

    /** Neutral translucent panel fill behind the nine-slice frame — a light
     *  grey at ~25% opacity, matching Luminous's container backdrop. Drawn by
     *  the nine-slice as its center fill, so it is bounded exactly by the frame
     *  and never bleeds past the border. */
    protected static final int PANEL_FILL = Color.argb(0x40, 0xC8, 0xC8, 0xCC);

    protected final int playerStart;    // first player-inventory slot index
    protected final int machineSlots;    // number of machine slots (0 .. playerStart)
    protected final boolean hasPlayerBlock; // container ends with a 36-slot player block

    protected ModContainerScreen(Container container, String themeId) {
        super(container, themeId);
        int total = container.inventorySlots.size();
        this.hasPlayerBlock = total >= PLAYER_BLOCK;
        this.playerStart = hasPlayerBlock ? total - PLAYER_BLOCK : total;
        this.machineSlots = playerStart;
    }

    // ---- Template methods a subclass fills in ----

    /** The screen's display title (shown on the themed banner). */
    protected abstract String getTitle();

    /**
     * The machine-specific content placed inside the themed frame — typically a
     * grid of {@link #slot(Atlas, int)} cells. Receives the resolved atlas (may
     * be null if resources aren't ready).
     */
    protected abstract Widget buildMachineContent(Atlas atlas);

    // ---- Overridable defaults ----

    /** Gap between machine slots; override for denser/looser grids. */
    protected float getSlotsGap() {
        return 1f;
    }

    /** Backdrop margin (logical px) left between the slot grid and the frame on
     *  every side, so a strip of the translucent panel shows around the slots. */
    protected float getContentInset() {
        return 4f;
    }

    /** Whether to render the player inventory + hotbar panel. Default: when the
     *  container actually ends with a 36-slot player block. */
    protected boolean showPlayerInventory() {
        return hasPlayerBlock;
    }

    /**
     * Wiki blurb lines shown in a themed side panel left of the screen. Default
     * is none (no panel). Override to return the article body; one entry per
     * paragraph (each is wrapped to {@link #getWikiWidth()}).
     */
    protected List<String> getWikiLines() {
        return null;
    }

    /** Heading for the wiki panel; defaults to the screen title. */
    protected String getWikiTitle() {
        return getTitle();
    }

    /** Wiki panel content width in logical px. */
    protected float getWikiWidth() {
        return 110f;
    }

    /**
     * Small section/tab label shown on the banner above the screen name (the
     * "ОСНОВНОЕ" tab on the Luminous decorative chest). Default none.
     */
    protected String getSectionLabel() {
        return null;
    }

    /**
     * A toolbar of engine widgets overlaid on the top-right inner edge of the
     * machine frame (the row of action buttons on the reference). Default none.
     * Receives the resolved atlas (may be null). Build it from
     * {@link com.afterglowui.engine.core.widget.ImageButton} so clicks route through
     * the container bridge's pointer dispatch.
     */
    protected Widget buildToolbar(Atlas atlas) {
        return null;
    }

    /** Color of the thin gold hairline drawn just inside the machine frame.
     *  Default 0 = none (so existing screens are unchanged); a themed screen
     *  opts in by returning a color (e.g. {@code ChestScreen} returns gold). */
    protected int getInnerOutlineColor() {
        return 0;
    }

    /** Label drawn above the player inventory panel ("Инвентарь"). Default none. */
    protected String getPlayerInventoryLabel() {
        return null;
    }

    /**
     * Tint of the title-banner glow. Defaults to the theme's {@code glowColor},
     * but a screen on a neutral theme (e.g. the grey "vanila" chest) can override
     * this to pick a vivid glow that doesn't match the frame — the user wanted a
     * bright pink bloom behind the chest plaque even though the frame stays grey.
     */
    protected int titleGlowColor() {
        return glowColor();
    }

    // ---- Fixed skeleton ----

    @Override
    protected final Widget buildRoot() {
        Atlas atlas = atlas();

        List<Widget> sections = new ArrayList<Widget>();
        sections.add(buildTitle(atlas));
        if (machineSlots > 0) {
            sections.add(buildMachineInventory(atlas));
        }
        if (showPlayerInventory()) {
            sections.add(buildPlayerInventory(atlas));
        }

        Column screen = new Column();
        // Clear gap between the title, the machine frame and the player frame, so
        // there is breathing room between the chest and the inventory.
        screen.arrangement(Arrangement.spacedBy(8));
        screen.crossAlign(0.5f);
        screen.setChildren(sections);

        // When the screen supplies wiki text, dock a themed panel to its left.
        Widget centered = screen;
        List<String> wiki = getWikiLines();
        if (wiki != null && !wiki.isEmpty()) {
            Widget panel = com.afterglowui.engine.core.widget.WikiPanel.of(
                    atlas, assetsKey(), getWikiTitle(), wiki, getWikiWidth(), glowColor());
            Row withWiki = new Row();
            withWiki.arrangement(Arrangement.spacedBy(6));
            withWiki.crossAlign(0f); // top-align panel and screen
            withWiki.setChildren(listOf(panel, screen));
            centered = withWiki;
        }

        // Center horizontally, but lift the whole stack above dead-center so the
        // chest + player panels rise toward the top of the screen (the user wanted
        // both blocks raised).
        return new ModifiedWidget(centered,
                Modifier.create().fillWidth().fillHeight()
                        .align(Alignment.CENTER).offset(0f, -22f));
    }

    /**
     * Themed title: an optional section tab (the theme's banner sprite "tag" with
     * a small caption boxed on top) stacked above the screen name. Mirrors the
     * Luminous decorative chest, where a "ОСНОВНОЕ" plaque sits over the item
     * name. Falls back to a plain tinted plaque when the theme ships no tag
     * sprite.
     */
    protected Widget buildTitle(Atlas atlas) {
        String tag = getScreenTheme().titleTagRegion();
        boolean hasTab = getSectionLabel() != null && !getSectionLabel().isEmpty();

        // The section tab is the theme plaque sprite itself — it already bakes in
        // the "ОСНОВНОЕ" caption, so we draw the sprite without overlaying text.
        // A soft glow banner blooms behind the plaque (Luminous's title glow),
        // loaded as its own texture since it is wider than the packed atlas.
        Widget tab = null;
        if (hasTab && atlas != null && atlas.has(tag)) {
            com.afterglowui.engine.core.image.AtlasRegion tagReg = atlas.region(tag);
            float tagW = tagReg != null ? tagReg.pw : 107f;
            float tagH = tagReg != null ? tagReg.ph : 15f;
            // Crisp banner: sharpness(null) routes it through GL_NEAREST (like the
            // nine-slice frame) instead of the soft sharp-bilinear shader, so the
            // pixel-baked "ОСНОВНОЕ" caption on the tag stays sharp.
            ImageView banner = new ImageView(atlas, tag).tint(glowColor()).sharpness(null);

            // Top glow behind the plaque. glow.png is a horizontal radial bloom
            // whose ALPHA now carries a steepened (gamma-baked) falloff, so the
            // additive render reads as a DEFINED pink lens with crisp pointed ends
            // — not the soft UFO oval it was. Drawn ADDITIVELY (alpha-0 adds
            // nothing, so the shape comes straight from the mask alpha, exactly
            // what the user asked: transparency follows the mask). Two layers:
            // a slightly wider, dimmer halo for spread, and a tight bright core
            // riding the plaque. Both keep the sheet's ~3.8:1 aspect. Tinted by
            // titleGlowColor() so a neutral-themed screen can still glow pink.
            int gc = titleGlowColor();
            float aspect = 156f / 640f;
            float haloW = tagW * 2.6f;
            ImageView halo = new ImageView(AfterglowUIAtlases.titleGlow())
                    .additive(true)
                    .tint(Color.multiplyAlpha(gc, 0.50f))
                    .size(haloW, haloW * aspect);
            float coreW = tagW * 1.9f;
            ImageView core = new ImageView(AfterglowUIAtlases.titleGlow())
                    .additive(true)
                    .tint(Color.multiplyAlpha(gc, 1.0f))
                    .size(coreW, coreW * aspect);
            Box box = new Box();
            box.align(Alignment.CENTER);
            box.setChildren(listOf(halo, core, banner));
            tab = box;
        }

        // The big screen name below the tab. centered=false on purpose: the
        // enclosing Column (crossAlign 0.5) and Box (CENTER) already center the
        // label, so a self-centering TextStyle here would shift it left by half
        // its width on top of that — the double-offset that made the title look
        // off to the left. Rendered with the Nunito Bold bitmap font from the
        // Luminous kit, no shadow (the user wanted crisp, un-blurred text).
        Widget name = UI.text(getTitle())
                .style(new TextStyle(Color.WHITE, 1.7f, false, false, "nunito_bold"));

        Column titleColumn = new Column();
        titleColumn.arrangement(Arrangement.spacedBy(3));
        titleColumn.crossAlign(0.5f);
        if (tab != null) {
            titleColumn.setChildren(listOf(tab, name));
        } else {
            titleColumn.setChildren(listOf(name));
        }

        Box box = new Box();
        box.align(Alignment.CENTER);
        box.setChildren(listOf(titleColumn));
        return box;
    }

    /**
     * Wraps {@link #buildMachineContent(Atlas)} in the themed nine-slice frame
     * (plus the theme's border padding), draws a thin gold hairline just inside
     * the frame, and overlays the optional {@link #buildToolbar(Atlas)} on the
     * top-right inner edge. This is the single place that knows how to frame
     * machine content; subclasses normally leave it alone.
     */
    protected Widget buildMachineInventory(Atlas atlas) {
        Widget content = buildMachineContent(atlas);
        int pad = borderPadding();
        if (pad > 0) {
            content = new ModifiedWidget(content, Modifier.create().padding(pad));
        }
        // Thin gold hairline hugging the content, just inside the frame.
        int outlineColor = getInnerOutlineColor();
        if (outlineColor != 0) {
            content = new Outline(content).color(outlineColor).thickness(1f);
        }
        // Leave a strip of the translucent panel between the slots and the frame.
        float inset = getContentInset();
        if (inset > 0f) {
            content = new ModifiedWidget(content, Modifier.create().padding(inset));
        }
        Widget framed = framed(atlas, content, PANEL_FILL);

        // Overlay the toolbar on the frame's top-right inner corner.
        Widget toolbar = buildToolbar(atlas);
        if (toolbar != null) {
            // Nudge it inside the border so the buttons sit on the frame edge,
            // like the reference's button cluster straddling the top rail.
            Widget placed = new ModifiedWidget(toolbar,
                    Modifier.create().offset(-6f, -10f));
            Box stack = new Box();
            stack.align(Alignment.TOP_RIGHT);
            stack.setChildren(listOf(framed, placed));
            return stack;
        }
        return framed;
    }

    /**
     * The player inventory (3×9) + hotbar (1×9), framed, optionally captioned
     * with {@link #getPlayerInventoryLabel()} ("Инвентарь" on the reference).
     * Slot indices are taken from {@link #playerStart}, matching the vanilla
     * "player block is last 36 slots" convention.
     */
    protected Widget buildPlayerInventory(Atlas atlas) {
        Widget invGrid = grid(atlas, playerStart, 3, 9);
        Widget hotbar = grid(atlas, playerStart + 27, 1, 9);

        // Grid block with the caption baked in at the top, all inside the frame.
        // No per-child arrangement gap: explicit spacers control spacing exactly,
        // so the frame hugs the content with no stray empty bands.
        Column gridCol = new Column();
        gridCol.crossAlign(0.5f);
        List<Widget> gridParts = new ArrayList<Widget>();
        // Caption INSIDE the frame, centered on the backdrop strip at the top
        // (like Luminous's "Инвентарь"): bold white Nunito, no shadow.
        String label = getPlayerInventoryLabel();
        if (label != null && !label.isEmpty()) {
            Widget caption = UI.text(label)
                    .style(new TextStyle(Color.WHITE, 1.0f, false, false, "nunito_bold"));
            gridParts.add(caption);
            gridParts.add(UI.spacer(0, 4)); // gap under the caption
        }
        gridParts.add(invGrid);
        gridParts.add(UI.spacer(0, 4)); // vanilla-like inventory↔hotbar gap
        gridParts.add(hotbar);
        gridCol.setChildren(gridParts);

        // Uniform 4px strip of panel on every side, so the frame border sits a
        // clean 4px off the slots all around (and fully covers the hotbar row —
        // no offset hacks that let it poke out the bottom).
        Widget gridContent = new ModifiedWidget(gridCol, Modifier.create().padding(4));
        return framed(atlas, gridContent, PANEL_FILL);
    }

    // ---- Helpers available to subclasses ----

    /** Build an R×C slot grid starting at container index {@code start}. */
    protected Widget grid(Atlas atlas, int start, int rows, int cols) {
        Column col = new Column();
        col.arrangement(Arrangement.spacedBy(getSlotsGap()));
        col.crossAlign(0.5f);
        List<Widget> rowWidgets = new ArrayList<Widget>();
        int idx = start;
        for (int r = 0; r < rows; r++) {
            Row row = new Row();
            row.gap(getSlotsGap());
            List<Widget> cells = new ArrayList<Widget>();
            for (int c = 0; c < cols; c++) {
                cells.add(slot(atlas, idx++));
            }
            row.setChildren(cells);
            rowWidgets.add(row);
        }
        col.setChildren(rowWidgets);
        return col;
    }

    /** A slot widget bound to container index {@code index}, themed. */
    protected SlotWidget slot(Atlas atlas, int index) {
        SlotWidget w = new SlotWidget(atlas, index, this);
        String glow = getSlotHoverGlowRegion();
        if (glow != null) {
            w.hoverGlow(glow);
        }
        return w;
    }

    /**
     * Atlas region of the soft hover bloom drawn on top of a slot when the mouse
     * is over it (the gentle pink fill on the grey vanilla skin). Return null to
     * fall back to the classic "swap to the hovered sprite" behavior. Default:
     * the shared {@code ui/container/slot/hover_glow} region.
     */
    protected String getSlotHoverGlowRegion() {
        return "ui/container/slot/hover_glow";
    }

    /**
     * Wrap content in this theme's nine-slice frame, or a flat translucent panel
     * when the atlas/theme frame is missing.
     */
    protected Widget framed(Atlas atlas, Widget content, int centerArgb) {
        String key = assetsKey();
        if (atlas != null
                && atlas.has("container/" + key + "/frame/corner")
                && atlas.has("container/" + key + "/frame/horizontal")
                && atlas.has("container/" + key + "/frame/vertical")) {
            NineSlice ns = new NineSlice(atlas, key, content);
            ns.center(centerArgb);
            return ns;
        }
        return new ModifiedWidget(content,
                Modifier.create().padding(8).background(centerArgb));
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        // The engine draws the title banner; suppress vanilla's default labels.
    }

    private static List<Widget> listOf(Widget... widgets) {
        List<Widget> l = new ArrayList<Widget>(widgets.length);
        for (Widget w : widgets) l.add(w);
        return l;
    }
}
