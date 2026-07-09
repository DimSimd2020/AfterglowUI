# AfterglowUI — Asset Guide

## Resource Domain

All assets are located under: `assets/afterglowui/`

Resource domain in code: `"afterglowui"` (e.g. `"afterglowui:shaders/core/sharp_blit.vsh"`)

## Directory Structure

```
assets/afterglowui/
+-- lang/                          # Localization files
|   +-- en_US.lang
|   +-- ru_RU.lang
+-- mcmod.info                     # Mod metadata (expanded by Gradle)
+-- shaders/
|   +-- core/                      # Core pipeline shaders
|       +-- font_sdf.fsh / .vsh    # SDF text rendering
|       +-- screen_blur_h.fsh      # Horizontal Gaussian blur
|       +-- screen_blur_v.fsh      # Vertical Gaussian blur + edge tint
|       +-- sharp_blit.fsh / .vsh  # Pixel-art sharpening
|       +-- grayscale_item.fsh / .vsh  # Grayscale item filter
|       +-- cyber_back.fsh / .vsh  # Cyber terminal background
+-- ui_kit/                        # UI kit resource pack
    +-- fonts/                     # Bitmap fonts (AngelCode BMFont)
    |   +-- nunito_regular/
    |   |   +-- metadata.fnt       # Font metrics + glyph layout
    |   |   +-- texture.png        # Glyph atlas texture
    |   +-- nunito_bold/
    |       +-- metadata.fnt
    |       +-- texture.png
    +-- shaders/                    # Widget-specific shaders
    |   +-- progress_bar/
    |   |   +-- fragment.glsl
    |   |   +-- vertex.glsl
    |   +-- screen_background/
    |   |   +-- 1/
    |   |   |   +-- fragment.glsl
    |   |   |   +-- vertex.glsl
    |   |   +-- 2/
    |   |       +-- fragment.glsl
    |   |       +-- vertex.glsl
    |   +-- slot_silhouette/
    |       +-- fragment.glsl
    |       +-- vertex.glsl
    +-- textures/                   # All UI textures
        +-- screen_mask.png         # Full-screen overlay mask
        +-- container/
        |   +-- title/
        |   |   +-- glow.png        # Title banner glow (640x156)
        |   +-- vanila/
        |       +-- frame/
        |       |   +-- corner.png  # Frame corner sprite
        |       |   +-- horizontal.png  # Horizontal border
        |       |   +-- vertical.png    # Vertical border
        |       +-- title/
        |           +-- tag.png     # Title tag background
        +-- elements/               # UI element icons
        |   +-- arrow.png           # Basic arrow
        |   +-- arrow_alt.png       # Alternative arrow
        |   +-- arrow_angle.png     # Angled arrow
        |   +-- arrow_curve.png     # Curved arrow
        |   +-- arrow_long.png      # Long arrow
        +-- header/
        |   +-- 3.png               # Header decoration
        +-- widgets/
            +-- arrow.png           # Widget arrow
            +-- golden_frame.png    # Golden frame overlay
            +-- bar_assets.png      # Bar fill spritesheet (256x256)
            +-- bar_assets.png.meta
            +-- bar_assets.png.regions  # Bar region definitions
            +-- background/
            |   +-- elevated_glass.png
            +-- brew/
            |   +-- arrow.png       # Brewing progress arrow (9x28)
            |   +-- bubbles.png     # Brewing bubbles (12x29)
            +-- furnace/
            |   +-- arrow.png       # Furnace cook arrow (24x16)
            |   +-- fire.png        # Furnace fire (14x14)
            +-- inventory_slot/
            |   +-- item/
            |       +-- inactive/
            |       |   +-- default.png
            |       |   +-- icon.png
            |       +-- normal/
            |           +-- default/
            |               +-- default.png
            |               +-- dragged.png
            |               +-- hovered.png
            +-- progress/
            |   +-- fire.png
            +-- tank/
            |   +-- gas_flare.png
            |   +-- gas_mask.png
            |   +-- gas_tank.png
            |   +-- liquid_flare.png
            |   +-- liquid_tank.png
            +-- tank_overlay.png    # Tank glass overlay
            +-- tank_overlay.png.meta
            +-- tank_overlay.png.regions
            +-- text_field/
                +-- default.png
                +-- focused.png
                +-- omitted.png
                +-- icons/
                    +-- clear.png
                    +-- search/
                        +-- default.png
                        +-- focused.png
```

---

## Localization Files

### en_US.lang

```
key.categories.afterglowui=AfterglowUI
key.afterglowui.open_xml=Open XML screen (demo)
```

### ru_RU.lang

```
key.categories.afterglowui=AfterglowUI
key.afterglowui.open_xml=Open XML screen (demo)
```

Key naming convention: `key.{subcategory}.{action}`

---

## Texture File Formats

### .meta Files

JSON files specifying per-texture render parameters:

```json
{
    "filter": "nearest"
}
```

Supported filter values:
- `"nearest"` — nearest-neighbor filtering (pixel-art crisp). Used for frame corners, slots, UI elements.
- `"linear"` — bilinear filtering (smooth). Used for photos, backgrounds, glows.

### .regions Files

Defines named sub-rectangles within a texture atlas spritesheet. Format:

```
name=x,y,w,h
# Comments start with #
```

Example (from bar_assets.png.regions):
```
energy_fill=0,0,129,5
energy_particles_1=0,5,129,5
energy_particles_2=0,10,129,5
energy_icon_full=129,0,7,7
energy_icon_empty=136,0,7,7
```

### .fnt Files (AngelCode BMFont)

Bitmap font metadata. Key properties:
- Common lineHeight, base
- Char definitions: id, x, y, width, height, xoffset, yoffset, xadvance
- Kerning pairs

---

## Texture Atlas System

### RuntimeAtlas (ui_kit packing)

The RuntimeAtlas builds a GPU sprite sheet at game start from individual PNGs
listed in `ui_kit/index.txt`. The packing algorithm:
- Shelf-packing (tallest-first)
- Wraps at 512px width
- Renders into BufferedImage
- Uploads as Minecraft DynamicTexture

### Bar Atlas (bar_assets.png)

A manual spritesheet (256x256) with all bar fill textures. Regions defined in
`bar_assets.png.regions`.

Available bar types (each with fill, particles_1/2, icon_full/empty):
| Type | Use Case |
|------|----------|
| energy | Generic energy (EU) |
| energy_rf | RF energy |
| mana | Mana/GP |
| essence | Essence/vis |
| condenser | Condenser progress |
| blood | Blood/LP (Blood Magic) |
| chaos_energy | Chaos energy |
| fuel | Fuel/burn time |
| temperature | Heat/temperature |

Plus: shield_icon_full, shield_icon_empty

### Tank Overlay (tank_overlay.png regions)

```
top_left=0,0,16,32
bottom_right=16,0,16,32
```

Defines two regions for the tank glass overlay (top-left and bottom-right halves).

---

## Shader Reference

### Core Shaders

#### sharp_blit
- Type: Pixel-art sharpening ("sharp bilinear")
- Technique: Snaps sampled UV toward nearest texel center, with anti-aliased transition at texel edges
- Uniforms: u_InverseTextureSize, u_Sharpness
- Used by: All pixel-art UI elements (slots, frames, icons)

#### font_sdf
- Type: Signed Distance Field text rendering
- Technique: Alpha channel contains distance field (~9-texel ramp), smooth step at contour for sub-pixel anti-aliasing
- Uniforms: u_Texture, u_Color, u_Smoothness
- Used by: All text rendering

#### screen_blur (H + V)
- Type: Separable Gaussian blur (2-pass)
- Pass 1 (H): 26-tap horizontal kernel
- Pass 2 (V): 26-tap vertical kernel + soft pink edge tint overlay
- Uniforms: u_BlurScale, u_Texture
- Used by: Screen backgrounds, backdrop blur effect

#### grayscale_item
- Type: Color desaturation
- Used by: Disabled/inactive item rendering

#### cyber_back
- Type: Cyber-terminal animated background
- Used by: CyberTerminalScreen

### UI Kit Shaders

#### progress_bar
- Custom animated progress bar effect
- Used by: Bar widget when custom shader is attached

#### screen_background (1, 2)
- Two variants of screen background effects
- Used by: Screen backdrop rendering

#### slot_silhouette
- Slot silhouette/highlight effect
- Used by: SlotWidget for enhanced slot rendering

---

## Font Reference

### Nunito Regular
- File: ui_kit/fonts/nunito_regular/
- Style: Sans-serif, rounded, regular weight
- Use: Body text, labels

### Nunito Bold
- File: ui_kit/fonts/nunito_bold/
- Style: Sans-serif, rounded, bold weight
- Use: Headings, titles, emphasis

### Font Configuration

Fonts are loaded via FontRegistry using the font folder name:
```java
BitmapFont regular = FontRegistry.get("nunito_regular");
BitmapFont bold = FontRegistry.get("nunito_bold");
```

The .fnt metadata file uses AngelCode BMFont text format. Glyph textures are
white-on-transparent for tint-at-draw-time rendering.

---

## Theme Texture Convention

Each theme expects textures at:
```
ui_kit/textures/container/{theme.assetsKey}/frame/
    corner.png
    horizontal.png
    vertical.png
ui_kit/textures/container/{theme.assetsKey}/title/
    tag.png
```

Currently, only the "vanila" theme has actual textures at:
```
ui_kit/textures/container/vanila/frame/
    corner.png (+ .meta)
    horizontal.png (+ .meta)
    vertical.png (+ .meta)
ui_kit/textures/container/vanila/title/
    tag.png (+ .meta)
```

To add textures for another theme, create the corresponding directory structure
and register the theme in ScreenThemeRegistry.

---

## Adding New Assets

### Adding a Texture for Runtime Atlas Packing
1. Create PNG (power-of-2 dimensions recommended, max 512x512)
2. Place in ui_kit/textures/ under appropriate category
3. Add path to ui_kit/index.txt
4. Reference by path (minus extension) in code via AfterglowUIAtlases.ui().region()

### Adding a Manual Spritesheet
1. Create PNG spritesheet
2. Create .regions file defining sub-rectangles
3. Create .meta file for filter mode
4. Load via new MinecraftTexture(domain, path, width, height)
5. Create Atlas(tex) and call defineFromManifest(regionsContent)

### Adding a Shader
1. Create .vsh and .fsh files under shaders/core/ or ui_kit/shaders/
2. Reference in code via "afterglowui:path/to/shader"
3. Use GLSLShader.init(vshPath, fshPath)

### Adding a Font
1. Generate AngelCode BMFont .fnt + .png
2. Create folder under ui_kit/fonts/
3. Place metadata.fnt and texture.png
4. Access via FontRegistry.get("folder_name")

### Adding Localization
1. Add entries to en_US.lang and/or ru_RU.lang
2. Key format: key.category.keyname=Value
