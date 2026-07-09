#version 120

// AfterglowUI — SDF text fragment stage. Our glyph atlas (borrowed from LuminousUI)
// is NOT a plain coverage bitmap: its alpha channel is a signed-distance field
// (a ~9-texel linear ramp across each glyph edge, ~0.5 exactly on the contour).
// Drawing that ramp directly as coverage — what we did before — smears the edge
// over several screen pixels and reads as "muddy". Instead we reconstruct a
// crisp edge the way Luminous does: threshold the distance with smoothstep.
//
// Improvement over Luminous's fixed `edge`: we derive the antialiasing band from
// fwidth(d), the screen-space rate of change of the field. That locks the soft
// transition to ~1 screen pixel at ANY scale — tiny captions and huge titles
// stay equally crisp without per-size tuning.

uniform sampler2D u_texture;
uniform float u_boost;   // extra sharpening: 0 = pure 1px AA, >0 narrows the band

void main() {
    // High alpha inside the glyph, low outside, ~0.5 on the contour.
    float d = texture2D(u_texture, gl_TexCoord[0].xy).a;

    // Half-width of the AA band in field units, tied to one screen pixel. The
    // 0.5 floor guards against fwidth() collapsing to 0 (uniform regions / no
    // derivatives), which would alias the edge to a hard step.
    float w = fwidth(d) * (0.5 - u_boost * 0.25);
    w = max(w, 0.0008);

    float alpha = smoothstep(0.5 - w, 0.5 + w, d);

    gl_FragColor = vec4(gl_Color.rgb, gl_Color.a * alpha);
}
