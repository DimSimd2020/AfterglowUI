#version 120

uniform sampler2D u_texture;
uniform float u_alphaThreshold;
uniform float u_brightness;

void main() {
    vec4 texColor = texture2D(u_texture, gl_TexCoord[0].st);
    if (texColor.a < u_alphaThreshold) {
        discard;
    }

    float gray = dot(texColor.rgb, vec3(0.299, 0.587, 0.114)) * u_brightness;
    gl_FragColor = vec4(gray * gl_Color.r, gray * gl_Color.g, gray * gl_Color.b, texColor.a * gl_Color.a);
}