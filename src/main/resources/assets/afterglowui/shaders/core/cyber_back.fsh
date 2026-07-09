#version 120

uniform sampler2D u_framebuffer;
uniform float u_time;
uniform vec2 u_resolution;
uniform vec2 u_mouse;
uniform vec4 u_frame;
uniform float u_fade;
uniform vec2 u_parallax;

float rand(vec2 co) {
    return fract(sin(dot(co.xy, vec2(12.9898, 78.233))) * 43758.5453);
}

vec3 blurWorld(sampler2D tex, vec2 uv, float radiusPx) {
    vec3 sum = texture2D(tex, uv).rgb * 1.4;
    float total = 1.4;

    for (float d = 0.0; d < 6.283185; d += 0.785398) {
        vec2 dir = vec2(cos(d), sin(d));
        vec2 offset = dir * radiusPx / u_resolution;
        sum += texture2D(tex, clamp(uv + offset, vec2(0.001), vec2(0.999))).rgb;
        sum += texture2D(tex, clamp(uv - offset * 0.55, vec2(0.001), vec2(0.999))).rgb * 0.7;
        total += 1.7;
    }

    return sum / total;
}

float edgeNoise(vec2 frag) {
    float edgeX = min(frag.x, u_resolution.x - frag.x);
    float edgeY = min(frag.y, u_resolution.y - frag.y);
    float coord = edgeX < edgeY ? frag.y : frag.x;
    float waveA = sin(coord * 0.040 + u_time * 0.0020);
    float waveB = sin(coord * 0.115 - u_time * 0.0031);
    float block = rand(vec2(floor(coord / 24.0), floor(u_time * 0.006)));
    return clamp(0.50 + waveA * 0.20 + waveB * 0.13 + block * 0.24, 0.0, 1.0);
}

void main() {
    vec2 uv = gl_FragCoord.xy / u_resolution;
    vec2 sampleUV = clamp(uv + u_parallax / u_resolution, vec2(0.001), vec2(0.999));
    float fade = clamp(u_fade, 0.0, 1.0);

    vec3 world = blurWorld(u_framebuffer, sampleUV, 18.0 * fade);
    vec3 finalColor = mix(world, world * 0.50, fade);

    float shortestSide = min(u_resolution.x, u_resolution.y);
    float edgePx = min(
        min(gl_FragCoord.x, u_resolution.x - gl_FragCoord.x),
        min(gl_FragCoord.y, u_resolution.y - gl_FragCoord.y)
    );

    float edgeX = min(gl_FragCoord.x, u_resolution.x - gl_FragCoord.x);
    float edgeY = min(gl_FragCoord.y, u_resolution.y - gl_FragCoord.y);
    float edgeCoord = edgeX < edgeY ? gl_FragCoord.y : gl_FragCoord.x;
    float noise = edgeNoise(gl_FragCoord.xy);
    float pulse = 0.58 + 0.42 * sin(u_time * 0.0046);
    float breathe = 0.84 + 0.16 * sin(u_time * 0.0015 + 1.3);
    float waviness = sin(edgeCoord * 0.018 + u_time * 0.0027) * 22.0 +
                      sin(edgeCoord * 0.047 - u_time * 0.0036) * 13.0;
    float auraWidth = (shortestSide * (0.18 + 0.045 * pulse) + noise * 58.0 + waviness) * breathe;
    float denseWidth = (shortestSide * (0.035 + 0.020 * pulse) + noise * 22.0) * breathe;

    float aura = 1.0 - smoothstep(0.0, auraWidth, edgePx);
    float dense = 1.0 - smoothstep(0.0, denseWidth, edgePx);
    aura = pow(max(aura, 0.0), 1.55);
    dense = pow(max(dense, 0.0), 1.25);

    vec3 hotPink = vec3(1.0, 0.176, 0.584);
    vec3 softPink = vec3(1.0, 0.36, 0.76);
    vec3 edgeColor = mix(hotPink, softPink, noise * 0.75);

    finalColor += edgeColor * aura * (0.58 + pulse * 0.34) * fade;
    finalColor = mix(finalColor, edgeColor, dense * (0.34 + pulse * 0.18) * fade);

    float grain = rand(gl_FragCoord.xy + u_time * 0.05) - 0.5;
    finalColor += vec3(grain * 0.018 * fade);

    gl_FragColor = vec4(clamp(finalColor, 0.0, 1.0), 1.0);
}
