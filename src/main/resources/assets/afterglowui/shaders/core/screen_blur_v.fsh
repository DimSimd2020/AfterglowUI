#version 120

// AfterglowUI — Pass 2: vertical separable Gaussian blur + a soft pink edge tint.
// Vertical half of the LuminosUI separable kernel. Blurs the world like Luminous
// does, then lays a gentle, static pink wash over the TOP and BOTTOM edges only
// (no animated waves, no neon bloom), and finally dims the whole result so it
// sits quietly behind the foreground GUI.

uniform sampler2D u_framebuffer;
uniform vec2 u_resolution;
uniform float u_fade;       // 0..1 fade-in progress
uniform float u_blurScale;  // multiplier over the base ~25px radius
uniform float u_time;       // milliseconds (unused now; kept for uniform compat)

const int BLUR_SAMPLES = 26;

const float BLUR_OFFSETS[26] = float[26](
    -24.460900548517174,
    -22.464081016088937,
    -20.467264405833784,
    -18.47045041251228,
    -16.473638741828395,
    -14.476829121837792,
    -12.48002131550058,
    -10.483215129808679,
    -8.4864104104129,
    -6.489606997453457,
    -4.492804591970967,
    -2.496002430421979,
    -0.4991993061333908,
    1.4976009116024966,
    3.4944035622182095,
    5.491205699788736,
    7.48800855352923,
    9.48481259573298,
    11.481618030384505,
    13.47842500510559,
    15.475233691270741,
    17.472044304509115,
    19.468857100828693,
    21.465672364906805,
    23.462490397786034,
    25.0
);

const float BLUR_WEIGHTS[26] = float[26](
    0.009783426127507327,
    0.013208380256719802,
    0.017382537525074904,
    0.02229882188884645,
    0.02788406274035457,
    0.03398880678806489,
    0.04038516386422179,
    0.04677502374505538,
    0.05280952821375051,
    0.05811873526923443,
    0.062348349401008855,
    0.06519869200382986,
    0.06646010570111414,
    0.06603682096114419,
    0.06396150620861503,
    0.060388948684899676,
    0.055577763392550744,
    0.04985972886644639,
    0.04360182355018259,
    0.03716769337980771,
    0.0308839432400164,
    0.025015304326106238,
    0.019750786412683068,
    0.015200862794829828,
    0.011403998189389516,
    0.004509186468545363
);

void main() {
    vec2 uv = gl_TexCoord[0].st;
    float fade = clamp(u_fade, 0.0, 1.0);

    float radius = u_blurScale * fade;

    // Vertical blur pass over the horizontally-blurred result.
    vec4 blurred = vec4(0.0);
    for (int i = 0; i < BLUR_SAMPLES; ++i) {
        vec2 offset = vec2(0.0, BLUR_OFFSETS[i] * radius / u_resolution.y);
        blurred += texture2D(u_framebuffer, clamp(uv + offset, vec2(0.0009), vec2(0.9991))) * BLUR_WEIGHTS[i];
    }

    vec4 base = texture2D(u_framebuffer, uv);
    vec3 world = mix(base.rgb, blurred.rgb, fade).rgb;

    // Dim the blurred world first so the foreground GUI reads clearly and the
    // glow on top has dark room to bloom into.
    world = mix(world, world * 0.55, fade);

    // ---- Bright pink glow at the TOP edge (Lolik-style emitted light) ----
    // Distance from the top of the screen: 0 at the very top, growing downward.
    // (The framebuffer copy is bottom-left origin, so screen-top is uv.y ~ 1.0.)
    float topDist = 1.0 - uv.y;

    // The glow reaches ~38% of the screen height down from the top — big, like
    // the reference, not a thin edge line. Soft smoothstep falloff, then pow to
    // concentrate the brightness near the top while keeping a long gentle tail.
    float band = 0.38;
    float glow = 1.0 - smoothstep(0.0, band, topDist);
    glow = pow(max(glow, 0.0), 1.6);

    // A second, tighter and hotter core right at the very top edge for the
    // bright "light source" hotspot the reference has behind the banner.
    float core = 1.0 - smoothstep(0.0, 0.13, topDist);
    core = pow(max(core, 0.0), 2.2);

    // ---- Much weaker procedural glow at the BOTTOM edge ----
    // Same pink, but a faint counter-glow so the screen isn't lopsided. No
    // texture — purely a smoothstep band from the bottom edge (uv.y ~ 0.0),
    // kept dim (a fraction of the top intensity) so it only hints at light.
    float botDist = uv.y;
    float botGlow = 1.0 - smoothstep(0.0, 0.30, botDist);
    botGlow = pow(max(botGlow, 0.0), 1.8);

    // Synthwave pink. ADD it as light (not mix toward a flat color), so it
    // genuinely brightens the scene and blooms instead of greying it out.
    vec3 pink = vec3(1.0, 0.28, 0.66);
    vec3 lit = world
             + pink * glow * 0.55 * fade    // wide soft top halo
             + pink * core * 0.85 * fade    // bright top hotspot
             + pink * botGlow * 0.12 * fade; // faint bottom counter-glow

    gl_FragColor = vec4(clamp(lit, 0.0, 1.0), 1.0);
}
