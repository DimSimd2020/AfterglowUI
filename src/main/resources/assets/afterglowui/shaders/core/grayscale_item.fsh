#version 120
uniform sampler2D texture;
uniform float u_gray_active;       // 1.0 if duotone active, 0.0 if normal
uniform float u_chromatic_active;  // 1.0 if chromatic aberration active for hovered slot

void main() {
    vec2 uv = gl_TexCoord[0].st;
    vec4 color;
    
    if (u_chromatic_active > 0.5) {
        // SynthWave chromatic aberration — pink-biased shift on hovered items
        float factor = 0.010;
        float r = texture2D(texture, uv + vec2(factor, 0.0)).r;
        float g = texture2D(texture, uv).g;
        float b = texture2D(texture, uv - vec2(factor * 0.5, 0.0)).b;
        float a = texture2D(texture, uv).a;
        color = vec4(r, g, b, a);
        // Subtle hot pink tint overlay on hovered items
        color.rgb = mix(color.rgb, vec3(1.0, 0.18, 0.58), 0.08);
    } else {
        color = texture2D(texture, uv);
    }
    
    if (u_gray_active > 0.5) {
        // SynthWave duotone — grayscale with purple tint instead of pure monochrome
        float gray = 0.299 * color.r + 0.587 * color.g + 0.114 * color.b;
        vec3 duotone = mix(vec3(gray), vec3(0.4, 0.1, 0.6), 0.25);
        gl_FragColor = vec4(duotone, color.a);
    } else {
        gl_FragColor = color;
    }
}
