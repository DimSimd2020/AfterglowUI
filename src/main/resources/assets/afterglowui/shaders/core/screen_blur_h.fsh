#version 120

// AfterglowUI — Pass 1: horizontal separable Gaussian blur.
// 26-tap kernel ported from LuminosUI (screen_background/1). Radius scaled by
// u_blurScale to make the blur noticeably stronger than the original LuminosUI
// build while the background stays readable.

uniform sampler2D u_framebuffer;
uniform vec2 u_resolution;
uniform float u_fade;       // 0..1 fade-in progress
uniform float u_blurScale;  // multiplier over the base ~25px radius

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

    // Radius grows with both fade-in and the global blur scale.
    float radius = u_blurScale * fade;

    vec4 blurred = vec4(0.0);
    for (int i = 0; i < BLUR_SAMPLES; ++i) {
        vec2 offset = vec2(BLUR_OFFSETS[i] * radius / u_resolution.x, 0.0);
        blurred += texture2D(u_framebuffer, clamp(uv + offset, vec2(0.0009), vec2(0.9991))) * BLUR_WEIGHTS[i];
    }

    vec4 base = texture2D(u_framebuffer, uv);
    vec4 result = mix(base, blurred, fade);
    result.a = 1.0;
    gl_FragColor = clamp(result, 0.0, 1.0);
}
