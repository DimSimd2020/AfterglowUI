#version 120

varying vec2 v_texCoords;

void main() {
    v_texCoords = gl_MultiTexCoord0.xy;
    gl_Position = ftransform();
}
