#version 120

// AfterglowUI — pixel-art sharpening vertex shader.
// Uses the fixed-function pipeline matrices (the GUI ortho matrix Minecraft has
// already set up) so the quad lands exactly where the Tessellator placed it, and
// forwards UV + vertex color to the fragment stage.
void main() {
    gl_Position = ftransform();
    gl_TexCoord[0] = gl_MultiTexCoord0;
    gl_FrontColor = gl_Color;
}
