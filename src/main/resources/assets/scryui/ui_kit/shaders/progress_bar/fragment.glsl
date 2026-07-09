#version 120

varying vec2 v_texCoords;

// Textures
uniform sampler2D u_background;
uniform sampler2D u_fill;
uniform sampler2D u_particle1;
uniform sampler2D u_particle2;

// Widget and background dimensions
uniform vec2 u_widgetSize;
uniform vec2 u_bgSize;
uniform vec4 u_bgBorder; // left, top, right, bottom (unscaled, used for both pixel regions and UV mapping)

// Fill area (x, y, width, height) in pixels
uniform vec4 u_fillArea;

// Progress (0-1) and direction (0=L2R, 1=R2L, 2=B2T, 3=T2B)
uniform float u_progress;
uniform float u_direction;

// Particle scroll offsets in pixels
uniform vec2 u_particleOffset1;
uniform vec2 u_particleOffset2;

// Fill texture sizes (for tiling calculations)
uniform vec2 u_fillSize;
uniform vec2 u_particle1Size;
uniform vec2 u_particle2Size;

// Atlas UV bounds (u1, v1, u2, v2)
uniform vec4 u_fillUV;
uniform vec4 u_particle1UV;
uniform vec4 u_particle2UV;

// Scale factors
uniform float u_bgScale;    // Background/border scale
uniform float u_fillScale;  // Fill thickness scale

// Fill color tint
uniform vec4 u_fillColor;

// Particle layer flags (0 or 1)
uniform float u_hasParticle1;
uniform float u_hasParticle2;

// Sample 9-slice background texture
vec4 sampleBackground(vec2 pixelPos) {
    vec4 border = u_bgBorder;           // Scaled border (pixel regions)
    // Unscaled border for UV calculation - all use bgScale for consistent texture sampling
    vec4 uvBorder = border / u_bgScale;
    vec2 widgetSize = u_widgetSize;
    vec2 bgSize = u_bgSize;

    vec2 bgUV;

    // Horizontal 9-slice
    if (pixelPos.x < border.x) {
        // Left edge
        bgUV.x = (pixelPos.x / u_bgScale) / bgSize.x;
    } else if (pixelPos.x > widgetSize.x - border.z) {
        // Right edge
        float distFromRight = widgetSize.x - pixelPos.x;
        bgUV.x = (bgSize.x - distFromRight / u_bgScale) / bgSize.x;
    } else {
        // Center (stretch)
        float t = (pixelPos.x - border.x) / (widgetSize.x - border.x - border.z);
        bgUV.x = (uvBorder.x + t * (bgSize.x - uvBorder.x - uvBorder.z)) / bgSize.x;
    }

    // Vertical 9-slice - sample at bgScale rate, but region height is cut by fillScale
    if (pixelPos.y < border.y) {
        // Top edge - texture sampled at bgScale, region height is borderTop (fillScale)
        bgUV.y = (pixelPos.y / u_bgScale) / bgSize.y;
    } else if (pixelPos.y > widgetSize.y - border.w) {
        // Bottom edge
        float distFromBottom = widgetSize.y - pixelPos.y;
        bgUV.y = (bgSize.y - distFromBottom / u_bgScale) / bgSize.y;
    } else {
        // Center (stretch)
        float t = (pixelPos.y - border.y) / (widgetSize.y - border.y - border.w);
        bgUV.y = (uvBorder.y + t * (bgSize.y - uvBorder.y - uvBorder.w)) / bgSize.y;
    }

    return texture2D(u_background, bgUV);
}

// Compute actual fill region (scaled and centered within fillArea)
vec4 getScaledFillRegion() {
    vec2 fillStart = u_fillArea.xy;
    vec2 fillAreaSize = u_fillArea.zw;

    // Scaled fill dimensions
    vec2 scaledFillSize = u_fillSize * u_fillScale;

    // For horizontal bars: scale height, keep width as fill area width
    // For vertical bars: scale width, keep height as fill area height
    bool isHorizontal = u_direction < 1.5;

    vec2 actualFillSize;
    vec2 offset;

    if (isHorizontal) {
        actualFillSize.x = fillAreaSize.x;
        actualFillSize.y = min(scaledFillSize.y, fillAreaSize.y);
        offset.x = 0.0;
        offset.y = (fillAreaSize.y - actualFillSize.y) / 2.0;
    } else {
        // For vertical bars, rotate texture 90°: texture height (short axis) becomes bar width
        actualFillSize.x = min(scaledFillSize.y, fillAreaSize.x);
        actualFillSize.y = fillAreaSize.y;
        offset.x = (fillAreaSize.x - actualFillSize.x) / 2.0;
        offset.y = 0.0;
    }

    return vec4(fillStart + offset, actualFillSize);
}

// Check if pixel is within the filled progress region
bool isInFill(vec2 pixelPos, vec4 fillRegion) {
    vec2 fillStart = fillRegion.xy;
    vec2 fillSize = fillRegion.zw;

    // Bounds check
    if (pixelPos.x < fillStart.x || pixelPos.x >= fillStart.x + fillSize.x ||
        pixelPos.y < fillStart.y || pixelPos.y >= fillStart.y + fillSize.y) {
        return false;
    }

    // Progress check based on direction
    vec2 t = (pixelPos - fillStart) / fillSize;

    if (u_direction < 0.5) {
        return t.x <= u_progress;       // Left to right
    } else if (u_direction < 1.5) {
        return t.x >= 1.0 - u_progress; // Right to left
    } else if (u_direction < 2.5) {
        return t.y >= 1.0 - u_progress; // Bottom to top
    } else {
        return t.y <= u_progress;       // Top to bottom
    }
}

// Sample tiled fill texture from atlas
vec4 sampleFill(vec2 pixelPos, sampler2D tex, vec2 texSize, vec2 scrollOffset, vec4 uvBounds, vec4 fillRegion) {
    vec2 localPos = pixelPos - fillRegion.xy;

    // Calculate scaled texture dimensions
    vec2 scaledTexSize = texSize * u_fillScale;

    vec2 tiledUV;
    bool isHorizontal = u_direction < 1.5;

    if (isHorizontal) {
        // Tile horizontally with scroll, map vertically to scaled texture height
        tiledUV.x = fract((localPos.x - scrollOffset.x) / scaledTexSize.x);
        tiledUV.y = localPos.y / scaledTexSize.y;
    } else {
        // Rotate texture 90°: long axis (x=129px) tiles along bar height, short axis (y=5px) maps across bar width
        tiledUV.x = fract((localPos.y - scrollOffset.y) / scaledTexSize.x);
        tiledUV.y = localPos.x / scaledTexSize.y;
    }

    // Map to atlas region
    return texture2D(tex, uvBounds.xy + tiledUV * (uvBounds.zw - uvBounds.xy));
}

void main() {
    vec2 pixelPos = v_texCoords * u_widgetSize;

    // Background layer
    vec4 color = sampleBackground(pixelPos);

    // Fill layers (only if in progress region)
    vec4 fillRegion = getScaledFillRegion();
    if (u_progress > 0.0 && isInFill(pixelPos, fillRegion)) {
        // Base fill
        vec4 fillSample = sampleFill(pixelPos, u_fill, u_fillSize, vec2(0.0), u_fillUV, fillRegion);
        vec4 fillCol = fillSample * u_fillColor;
        color = mix(color, fillCol, fillCol.a);

        // Particle layer 1
        if (u_hasParticle1 > 0.5) {
            vec4 p1 = sampleFill(pixelPos, u_particle1, u_particle1Size, u_particleOffset1, u_particle1UV, fillRegion);
            p1 *= u_fillColor;
            color = mix(color, p1, p1.a * 0.7);
        }

        // Particle layer 2
        if (u_hasParticle2 > 0.5) {
            vec4 p2 = sampleFill(pixelPos, u_particle2, u_particle2Size, u_particleOffset2, u_particle2UV, fillRegion);
            p2 *= u_fillColor;
            color = mix(color, p2, p2.a * 0.7);
        }
    }

    gl_FragColor = color;
}
