#version 120

// AfterglowUI — SDF text vertex stage. The glyphs are submitted through the vanilla
// Tessellator (fixed-function vertex/texcoord/color), so we just forward those
// built-ins: ftransform() applies the GUI projection, and the per-vertex color
// set by Tessellator.setColorRGBA_F carries the text tint to the fragment stage.
void main() {
    gl_Position = ftransform();
    gl_TexCoord[0] = gl_MultiTexCoord0;
    gl_FrontColor = gl_Color;
}
