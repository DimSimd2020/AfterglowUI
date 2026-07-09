# AfterglowUI — Developer Guide

## Table of Contents

1. [Architecture Overview](#1-architecture-overview)
2. [Project Structure](#2-project-structure)
3. [The Widget Engine](#3-the-widget-engine)
4. [Layout System](#4-layout-system)
5. [Reactive State](#5-reactive-state)
6. [Widget Reference](#6-widget-reference)
7. [Animation System](#7-animation-system)
8. [Theming](#8-theming)
9. [Container Screens](#9-container-screens)
10. [Slot System](#10-slot-system)
11. [Atlas System](#11-atlas-system)
12. [Font System](#12-font-system)
13. [Shader System](#13-shader-system)
14. [XML Screens](#14-xml-screens)
15. [NEI Integration](#15-nei-integration)
16. [Creating a Custom Screen](#16-creating-a-custom-screen)
17. [Mod Integration](#17-mod-integration)

### Modifiers (Modifier.java)

Fluent immutable chain. Apply to any widget via ModifiedWidget:

| Method | Effect |
|--------|--------|
| width(n) / height(n) | Fixed size |
| size(w, h) | Fixed width + height |
| fillWidth() / fillHeight() | Expand to fill available space |
| padding(l, t, r, b) | Inner padding |
| offset(x, y) | Post-layout translation |
| align(a) | Alignment within layout slot |
| scale(s) | Scale transform |
| rotate(deg) | Rotation (degrees) |
| background(argb) | Solid fill behind widget |
| opacity(a) | Compositing opacity 0..1 |
| clip() | Clip children to bounds |
| blur(radius) | Backdrop blur (shader) |
| onClick(h) | Click handler |
| cursor(c) | Override cursor on hover |

Application order: measure -> offset -> align -> clip -> transform -> background -> draw child

---

## 5. Reactive State

### Signal (Signal\<T>)

Mutable reactive cell:

\\\java
Signal\<Float\> health = Signal.of(1f);
health.set(0.75f);
float v = health.get();              // tracks dependency
float v2 = health.peek();            // no dependency tracking
health.update(x -> x - 0.1f);        // functional update
health.observe(val -> log(val));     // subscribe
\\\

### Computed (Computed\<T>)

Derived value, lazily evaluated:

\\\java
Computed\<String\> status = Computed.of(() ->
    health.get() > 0.5f ? \"OK\" : \"LOW\"
);
\\\

Recomputes only when read after dependencies change. Dynamic dependency tracking:
if status.get() reads health.get() and mana.get(), changes to either trigger
recomputation.

### Effect (Effect\<T>)

Side effect that runs when dependencies change:

\\\java
Effect effect = new Effect(() -> {
    float h = health.get();
    if (h < 0.2f) flashScreen();
});
\\\"

Returns previous value for change detection. Auto-disposes when scope ends.

### Reactive Scope

ReactiveScope batches notifications. While batchDepth > 0, stale observers are
queued and flushed once when outermost batch closes. AnimationManager.tickTo()
wraps all animation updates inside a batch.

---
## 6. Widget Reference

### Display Widgets

| Widget | Description | Key Methods |
|--------|-------------|-------------|
| Text | Single-line text | content(Readable<String>), style(TextStyle) |
| Paragraph | Multi-line wrapped text | Same as Text |
| ImageView | Static image from atlas | region(String), tint(Color), sharpness(Float) |
| NineSlice | Themed frame container | Single child, border from atlas regions |
| Outline | Simple rectangle border | color, thickness, roundness |
| Spacer | Invisible gap | Fixed or flexible size |

### Container Widgets

| Widget | Description |
|--------|-------------|
| Row | Horizontal linear layout |
| Column | Vertical linear layout |
| Box | Z-order stack |
| ModifiedWidget | Single child + modifier chain |

### Interactive Widgets

| Widget | Description |
|--------|-------------|
| Button | Text button with states (normal/hovered/pressed) |
| ImageButton | Themed sprite button with icon/arrow overlay |
| TextField | Single-line editable text field |
| SlotWidget | Inventory slot bound to container index |
| InventorySlot | Richer slot with variant backgrounds |

### Data Display Widgets

| Widget | Description |
|--------|-------------|
| Bar | Fill bar (horizontal/vertical), reactive progress |
| TankWidget | Fluid/gas tank gauge, reactive level |
| WikiPanel | Scrollable info panel |

### Bar Widget Details

Direction enum: L2R, R2L, B2T, T2B.
Atlas region is drawn clipped to progress. UV sub-rect computed accordingly.

Built-in bar region names from bar_assets.png:
- energy_fill, energy_particles_1/2, energy_icon_full/empty
- energy_rf_fill, energy_rf_particles_1/2, energy_rf_icon_full/empty
- mana_fill, mana_particles_1/2, mana_icon_full/empty
- essence_fill, essence_particles_1/2, essence_icon_full/empty
- condenser_fill, condenser_particles_1/2, condenser_icon_full/empty
- blood_fill, blood_particles_1/2, blood_icon_full/empty
- chaos_energy_fill, fuel_fill, temperature_fill
- shield_icon_full/empty

### TankWidget Details

Draws bottom-to-top: fluid fill (colored column) -> glass overlay -> flare highlight.
Kind enum: LIQUID, GAS (different flare/glass textures).

### SlotWidget Details

Atlas regions (resolved per theme):
- ui/container/slot/default — normal state
- ui/container/slot/hovered — hover state
- ui/container/slot/hover_glow — additive glow overlay

---

## 7. Animation System

### Core Types

| Interface/Class | Purpose |
|-----------------|---------|
| Animatable | A running animation instance |
| AnimationSpec | Stateless animation description |
| AnimationSample | Result: value + velocity at time t |
| AnimationManager | Drives all active animations per frame |

### AnimationSpec Implementations

| Spec | Behavior |
|------|----------|
| DurationSpec | Simple duration-based with easing |
| DelaySpec | No-op for delay seconds |
| KeyframesSpec | Multi-keyframe with per-segment easing |
| SequenceSpec | Chained stages, run sequentially |
| SpringSpec | Physics-based spring (mass/damping/stiffness) |

### Easing Functions

Built-in: LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT,
EASE_IN_CUBIC, EASE_OUT_CUBIC, EASE_IN_OUT_CUBIC

### Usage Pattern

```java
// Create an animatable value
Signal<Float> value = Signal.of(0f);

// Start an animation
AnimationSpec spec = new DurationSpec(1f, 0f, 1f, Easing.EASE_OUT);
Animatable anim = AnimationSpec.animate(spec, value);
AnimationManager.add(anim);

// Manager must be ticked each frame:
// animationManager.tickTo(frameTimeSeconds);
```

### AnimationManager

Accessed via UIContext. tickTo(float nowSeconds) advances delta time
and writes animated values. All value writes batched inside
ReactiveScope.batch(). Finished animations removed automatically.

---

## 8. Theming

### ScreenTheme

Immutable visual theme with fields:
- id — unique string key (e.g. "industrialization")
- assetsKey — atlas path prefix for frame textures
- glowColor — ARGB color for title glow
- borderPadding — extra padding for frame
- displayName — human-readable name

### Atlas Region Keys (per theme)

| Method | Returns |
|--------|---------|
| frameCornerRegion() | "ui/container/{assetsKey}/frame/corner" |
| frameHorizontalRegion() | "ui/container/{assetsKey}/frame/horizontal" |
| frameVerticalRegion() | "ui/container/{assetsKey}/frame/vertical" |
| titleTagRegion() | "ui/container/{assetsKey}/title/tag" |

### Built-in Themes

Registered in ScreenThemeRegistry:

| ID | Display Name |
|----|-------------|
| vanila | Vanilla (grey) |
| loliutility | LoliUtility / base (pink) |
| decorative | Decorative |
| industrialization | Industrialization (cyan) |
| miscellaneous | Miscellaneous |
| infinity | Infinity |
| pokestorm | PokeStorm |
| forestry | Forestry |
| blood_magic | Blood Magic |
| elder_magic | Elder Magic |
| elven_magic | Elven Magic |
| draconic_evolution | Draconic Evolution |
| shattered_dimensions | Shattered Dimensions |

> Note: Only vanila theme has actual frame textures
> (ui_kit/textures/container/vanila/). Other themes fall back
> to flat panels.

### Adding a New Theme

```java
// In ScreenThemeRegistry static initializer or your own init:
ScreenThemeRegistry.register(new ScreenTheme(
    "my_theme",
    "my_theme",       // assetsKey (atlas path prefix)
    0xCCFF6600,       // glowColor
    0,                // borderPadding
    "My Theme"
));
```

Then provide textures at:
```
ui_kit/textures/container/{assetsKey}/frame/
+-- corner.png
+-- horizontal.png
+-- vertical.png
+-- title/
    +-- tag.png
```

---

## 9. Container Screens

### Class Hierarchy

```
GuiScreen
+-- AfterglowScreen                  # Base: widget tree host
    +-- AfterglowContainerScreen     # Adds SlotSink, container binding
        +-- ModContainerScreen       # Template: themed machine screen
            +-- VanillaContainerScreen   # Vanilla GUI replacements
            +-- FurnaceScreen / BrewingStandScreen
            +-- ChestScreen / CraftingTableScreen
            +-- DispenserScreen / HopperScreen
```

### AfterglowScreen

Base for any AfterglowUI-powered GUI. Subclasses implement buildRoot().
Contains MinecraftRenderer, MinecraftEnvironment, UIHost.

Key wiring:
- drawScreen() -> measure -> layout -> draw
- initGui() -> host.setRoot(buildRoot())
- mouseClicked() -> PointerEvent.down
- keyTyped() -> KeyboardEvent

### AfterglowContainerScreen

Extends GuiContainer. Implements SlotWidget.SlotSink.

Key mechanics:
- **Slot placement**: SlotWidget.place(x, y, w, h) writes x/y into Slot.xDisplayPosition/yDisplayPosition
- **Hit box expansion**: expandHitBox() widens the vanilla hit-test box to full screen so items laid out past the vanilla rectangle receive clicks
- **Hover suppression**: drawGradientRect() suppressed (no white slot-hover wash)
- **Override**: onSlotClick() hook for custom click behavior

### ModContainerScreen

Template-method for themed machine screens. Fixed skeleton:

```
buildRoot() (final)
  +-- buildTitle()                # Glow banner + screen name
      +-- buildMachineInventory()  # Nine-slice frame around...
          +-- buildMachineContent()  # ABSTRACT -- YOUR MACHINE CONTENT
      +-- buildPlayerInventory()   # 3x9 + 1x9 hotbar, framed
```

**Hooks to override:**

| Hook | Returns | Purpose |
|------|---------|---------|
| getTitle() | String | Title on banner |
| buildMachineContent(atlas) | Widget | YOUR machine's widgets |
| getSectionLabel() | String/null | Tab label above title |
| getPlayerInventoryLabel() | String/null | Label above player inventory |
| titleGlowColor() | int (ARGB) | Glow color under title |
| getSlotsGap() | int | Gap between slots |
| getContentInset() | int | Inset margin inside frame |
| showPlayerInventory() | boolean | Show/hide player inv entirely |
| buildToolbar(atlas) | Widget/null | Toolbar buttons (top-right) |
| getWikiLines() / getWikiTitle() / getWikiWidth() | various | Wiki panel configuration |
| getInnerOutlineColor() | Integer/null | Outline color inside frame |

**Pre-built helpers:**

| Method | Returns | Purpose |
|--------|---------|---------|
| slot(atlas, index) | SlotWidget | Single slot bound to container index |
| grid(atlas, start, rows, cols) | Widget | Rectangular slot grid (row-major) |
| framed(child) | Widget | Wrap in nine-slice or fallback flat panel |

### VanillaContainerScreen and Friends

Each class in the vanilla replacement family overrides:
- buildMachineContent(atlas) with the machine-specific widgets
- getTitle() with the localized container name
- Uses appropriate static textures from AfterglowUIAtlases

---

## 10. Slot System

The slot system bridges between Minecraft's Slot-based Container model and
AfterglowUI's widget tree.

### How it works

1. SlotWidget is placed in the widget tree by the screen implementor
2. After layout, AfterglowContainerScreen calls slotWidget.place(x, y, w, h)
3. This writes to Slot.xDisplayPosition and Slot.yDisplayPosition
4. Vanilla GuiContainer renders items using these display positions
5. Hit testing uses the full bounds via expandHitBox()

### SlotWidget API

```java
SlotWidget slot = new SlotWidget(containerSlot, atlas);
slot.overlayHoverGlow(true);  // additive glow instead of sprite swap
```

### InventorySlot API

Richer variant with typed backgrounds:

```java
InventorySlot slot = new InventorySlot(atlas, containerSlot);
slot.contentType(InventorySlot.ContentType.ITEM);
slot.variant(InventorySlot.Variant.NORMAL);
slot.slotColor(InventorySlot.SlotColor.DEFAULT);
slot.state(InventorySlot.State.DEFAULT);
```

---

## 11. Atlas System

### Core Types

| Class | Role |
|-------|------|
| Atlas | A texture + named sub-regions |
| AtlasRegion | Named rect: pixel coords + normalized UVs |
| RuntimeAtlas | Builds sprite sheet at runtime from individual PNGs |
| MinecraftTexture | Minecraft ResourceLocation wrapper implementing Texture |

### RuntimeAtlas

Builds a GPU sprite sheet at runtime:
1. Reads index manifest (list of PNG paths)
2. Shelf-packs (tallest-first, wrapping at 512px)
3. Renders into BufferedImage
4. Uploads as DynamicTexture
5. Exposes packed rectangles as Atlas

```java
RuntimeAtlas atlas = new RuntimeAtlas("AfterglowUI", "ui_kit/ui_kit.index");
atlas.build();
AtlasRegion region = atlas.atlas().region("widgets/slot/default");
```

### Shared Atlases (AfterglowUIAtlases)

| Method | Source | Size |
|--------|--------|------|
| ui() | ui_kit/ui_kit.index | Runtime-packed |
| bars() | ui_kit/textures/widgets/bar_assets.png + .regions | 256x256 |
| titleGlow() | ui_kit/textures/container/title/glow.png | 640x156 |
| brewArrow() | ui_kit/textures/widgets/brew/arrow.png | 9x28 |
| brewBubbles() | ui_kit/textures/widgets/brew/bubbles.png | 12x29 |
| furnaceFire() | ui_kit/textures/widgets/furnace/fire.png | 14x14 |
| furnaceArrow() | ui_kit/textures/widgets/furnace/arrow.png | 24x16 |

### Regions File Format (for bar_assets.png)

```
name=x,y,w,h
# comments and blank lines are allowed
energy_fill=0,0,129,5
energy_icon_full=129,0,7,7
```

### Meta File Format (for individual PNGs)

```json
{
    "filter": "nearest"
}
```

Supported filter values: "nearest" (pixel-art), "linear" (smooth).

---

## 12. Font System

### BitmapFont (BitmapFont.java)

Loads AngelCode BMFont format (.fnt + .png):

```java
BitmapFont font = new BitmapFont();
font.load("path/to/metadata.fnt", "path/to/texture.png");
```

Key metrics:
- TARGET_ASCENT_PX = 7.5f (baseline for consistent sizing)
- Glyphs are white-on-atlas for tint-at-draw-time coloring
- scaleFor(targetSize) returns scale factor for desired pixel height

### FontRegistry

Lazily loads and caches BitmapFonts by name from the AfterglowUI resource domain:

```java
BitmapFont nunito = FontRegistry.get("nunito_regular");
BitmapFont nunitoBold = FontRegistry.get("nunito_bold");
```

Failed loads cached as null (no retry per frame).

### Built-in Fonts

Located at: assets/afterglowui/ui_kit/fonts/

| Font | Files |
|------|-------|
| nunito_regular | metadata.fnt, texture.png |
| nunito_bold | metadata.fnt, texture.png |

### Usage in Widgets

```java
Text label = new Text(UI.text("Hello"));
label.style(new TextStyle()
    .color(Color.WHITE)
    .scale(1.5f)
    .font("nunito_bold")
    .shadow(true)
    .centered(true));
```

---

## 13. Shader System

### Core Shaders (assets/afterglowui/shaders/core/)

| Shader Pair | Purpose |
|-------------|---------|
| sharp_blit | Pixel-art sharpening ("sharp bilinear"). Snaps UV toward texel center, anti-aliases edges between texels |
| font_sdf | SDF (signed-distance field) text rendering. Uses font atlas alpha channel as distance field |
| screen_blur_h | Pass 1: horizontal separable Gaussian blur (26-tap kernel) |
| screen_blur_v | Pass 2: vertical separable Gaussian blur + soft pink edge tint |
| grayscale_item | Grayscale item rendering (for disabled/inactive items) |
| cyber_back | Cyber-terminal background effect |

### UI Kit Shaders (assets/afterglowui/ui_kit/shaders/)

| Shader Pair | Purpose |
|-------------|---------|
| progress_bar/fragment.glsl + vertex.glsl | Animated progress bar effect |
| screen_background/1/fragment.glsl + vertex.glsl | Background variant 1 |
| screen_background/2/fragment.glsl + vertex.glsl | Background variant 2 |
| slot_silhouette/fragment.glsl + vertex.glsl | Slot silhouette effect |

### GLSLShader API

```java
GLSLShader shader = new GLSLShader();
shader.init("afterglowui:shaders/core/sharp_blit.vsh",
            "afterglowui:shaders/core/sharp_blit.fsh");
shader.bind();
shader.setUniform1f("u_sharpness", 0.5f);
// ... render ...
shader.unbind();
shader.delete();
```

### Shader Resource Convention

All shader paths use the resource domain "afterglowui:" prefix, e.g.:
- afterglowui:shaders/core/sharp_blit.vsh
- afterglowui:shaders/core/font_sdf.fsh
- afterglowui:shaders/core/screen_blur_h.fsh

---

## 14. XML Screens

Experimental feature: define screens in XML and load at runtime.

### ScreenXmlParser

Parses HTML-editor export format into a ScreenDefinition with built widget tree.
Uses JDK DOM parser.

### Supported Elements

| Element | Behavior |
|---------|----------|
| \<screen\> | Root, parses width/height/backdrop |
| \<panel\> | Nine-slice frame or box container |
| \<column\> | Vertical linear layout |
| \<row\> | Horizontal linear layout |
| \<box\> | Alignment container (z-order stack) |
| \<text\> | Text label |
| \<image\> | Image from atlas |
| \<bar\> | Fill bar |
| \<slot\> | Inventory slot |
| \<button\> | Clickable button |

### Universal Modifier Attributes

All elements support: padding, background, opacity, blur, width, height, offsetX, offsetY.

### Usage

```java
// Open XML screen from assets
// XmlScreen handles loading and parsing
Minecraft.getMinecraft().displayGuiScreen(new XmlScreen("path/to/screen.xml"));
```

---

## 15. NEI Integration

AfterglowUI integrates with Not Enough Items (NEI) to ensure proper rendering
and interaction within custom GUIs.

### Components

| Class | Role |
|-------|------|
| NEIAfterglowUIConfig | IConfigureNEI implementation. Registers GUI handler and custom layout style |
| AfterglowUINeiGuiHandler | INEIGuiAdapter. Handles NEI GUI state save/restore for AfterglowUI screens |
| AfterglowNeiLayoutStyle | Custom LayoutStyle that replaces LayoutStyleMinecraft. Ensures NEI buttons render correctly with AfterglowUI's rendering pipeline |

### Registration

NEI integration is auto-registered when NEI is present. Registration happens in
NEIAfterglowUIConfig:
- Registers AfterglowUINeiGuiHandler via API.registerNEIGuiHandler()
- Registers AfterglowNeiLayoutStyle via API.addLayoutStyle()

---

## 16. Creating a Custom Screen

### Quick Start: Minimal Example

```java
package com.yourmod.client;

import com.afterglowui.client.mod.ModContainerScreen;
import com.afterglowui.client.AfterglowUIAtlases;
import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.image.Atlas;
import com.afterglowui.engine.core.layout.Arrangement;
import com.afterglowui.engine.core.layout.Column;
import com.afterglowui.engine.core.reactive.Computed;
import com.afterglowui.engine.core.widget.Bar;
import com.afterglowui.engine.core.widget.SlotWidget;
import com.afterglowui.engine.dsl.UI;
import net.minecraft.inventory.Container;

public class MyMachineScreen extends ModContainerScreen {

    public MyMachineScreen(Container container) {
        super(container, "industrialization");
    }

    @Override
    protected String getTitle() {
        return "My Machine";
    }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // Progress bar reading from TileEntity
        Bar progress = new Bar(AfterglowUIAtlases.bars(), "energy_fill",
                Computed.of(() -> getProgress()))
                .direction(Bar.Direction.L2R)
                .size(60f, 5f);

        // Slots: input at index 0, output at index 1
        SlotWidget inputSlot = new SlotWidget(container.getSlot(0), atlas);
        SlotWidget outputSlot = new SlotWidget(container.getSlot(1), atlas);

        Column col = new Column();
        col.arrangement(Arrangement.spacedBy(6));
        col.setChildren(UI.list(progress, inputSlot, outputSlot));
        return col;
    }

    private float getProgress() {
        // Read from your TileEntity
        return 0.5f;
    }
}
```

### Registration

Hook into GlobalGuiEvents.reskinVanilla() or open directly via IGuiHandler:

```java
// In GlobalGuiEvents.reskinVanilla():
if (c == YourModGuiContainer.class) {
    return new MyMachineScreen(container);
}
```

---

## 17. Mod Integration

### Vanilla GUI Reskinning

GlobalGuiEvents intercepts vanilla GUI open events and replaces them with
AfterglowUI equivalents. The reskinVanilla() method maps:

| Vanilla GUI | AfterglowUI Replacement |
|-------------|------------------------|
| GuiFurnace | FurnaceScreen |
| GuiBrewingStand | BrewingStandScreen |
| GuiChest | ChestScreen |
| GuiCraftingTable | CraftingTableScreen |
| GuiDispenser | DispenserScreen |
| GuiHopper | HopperScreen |

### Adding Your Own Reskin

```java
// In GlobalGuiEvents.reskinVanilla(), add:
if (c == GuiMyMachine.class) {
    return new MyMachineScreen(container, "industrialization");
}
```

### Dependencies

AfterglowUI depends on:
- Minecraft Forge 10.13.4.1614 (1.7.10)
- IndustrialCraft 2 (optional, for energy bar types)
- CodeChickenCore (for NEI)
- Not Enough Items (for NEI integration)

### Key Bindings

| Key | Action |
|-----|--------|
| AfterglowUI Key | Opens XML screen (debug/demo) |
