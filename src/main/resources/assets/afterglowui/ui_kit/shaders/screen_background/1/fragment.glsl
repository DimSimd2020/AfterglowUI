#version 120

varying vec2 v_texCoords;
uniform sampler2D u_diffuse;
uniform vec2 u_resolution;
uniform float u_transparency;

const int BLUR_SAMPLES = 26;
const vec2 BLUR_DIRECTION = vec2(1.0, 0.0);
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
    25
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
    // Pincushion
    float distK1 = -u_transparency;
    vec2 offset = v_texCoords - vec2(0.5, 0.5);
    float rr = sqrt(offset.x * offset.x + offset.y * offset.y);
    float r2 = rr * (1.0 + distK1 * (rr * rr) + 0.5 * (rr * rr * rr * rr));
    float theta = atan(offset.x, offset.y);
    float scale = 1.0;
    vec2 uv = vec2(sin(theta) * r2 * scale + 0.5, cos(theta) * r2 * scale + 0.5);
    uv = mix(v_texCoords, uv, u_transparency * step(0.1, u_transparency));

    // Blur
    vec4 diffuseBlurred = vec4(0.0);
    for (int i = 0; i < BLUR_SAMPLES; ++i) {
        vec2 offset = BLUR_DIRECTION * BLUR_OFFSETS[i] / u_resolution;
        float weight = BLUR_WEIGHTS[i];
        diffuseBlurred += texture2D(u_diffuse, uv + offset) * weight;
    }

    // Mix
    vec4 diffuse = texture2D(u_diffuse, uv);
    diffuse = mix(diffuse, diffuseBlurred, u_transparency);
    diffuse.a = 1.0;

    gl_FragColor = clamp(diffuse, 0.0, 1.0);
    if (gl_FragColor.a < 0.01) discard;
}