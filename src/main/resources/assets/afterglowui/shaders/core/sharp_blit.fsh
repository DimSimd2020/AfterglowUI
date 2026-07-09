#version 120

// AfterglowUI — pixel-art sharpening fragment shader ("sharp bilinear").
// Antialiases the *edges between texels* instead of letting GL's bilinear smear
// them: it snaps the sampled UV toward the texel center, but spreads the snap
// across exactly one screen pixel using fwidth(), so upscaled pixel art stays
// crisp while diagonal/curved sprite edges don't shimmer. This is the GLSL the
// engine's `sharpness` hint was always meant to drive.

uniform sampler2D u_texture;
uniform vec2  u_texel;      // 1.0 / texture size, in texels
uniform float u_sharpness;  // 0 = soft (plain bilinear) .. 1 = crisp

void main() {
    vec2 uv = gl_TexCoord[0].xy;

    // Work in texel space.
    vec2 texels = uv / u_texel;

    // Distance from the nearest texel boundary, in screen pixels, via the UV
    // derivative. This is the width over which we blend one texel into the next.
    vec2 texelsPerPixel = max(fwidth(texels), vec2(1e-4));

    // Fractional position within the current texel.
    vec2 f = fract(texels);

    // Sharpen the transition: as u_sharpness -> 1 the blend region collapses
    // toward a single screen pixel (nearest-neighbour look with AA); as it -> 0
    // we fall back to the full-texel ramp (ordinary bilinear).
    vec2 blend = clamp((f - 0.5) / (texelsPerPixel * mix(1.0, 0.5, u_sharpness)) + 0.5,
                       0.0, 1.0);

    vec2 snapped = (floor(texels) + blend) * u_texel;

    gl_FragColor = texture2D(u_texture, snapped) * gl_Color;
}
