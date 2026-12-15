#version 150
// Per-pixel camera motion blur: every pixel is reprojected with the depth buffer into where it was
// one 60 Hz frame ago, then the colour is integrated along that screen-space path (like modern AAA games).
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform mat4 Reproj;
uniform float Strength;
uniform vec2 TexelSize;
in vec2 uv;
out vec4 fragColor;

void main() {
    vec4 base = texture(Sampler0, uv);
    float d = texture(Sampler1, uv).r;
    vec4 p = Reproj * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    if (p.w <= 0.0001) { fragColor = base; return; }
    vec2 v = (uv - (p.xy / p.w * 0.5 + 0.5)) * Strength;
    float len = length(v);
    if (len > 0.07) v *= 0.07 / len;
    float px = length(v / TexelSize);
    if (px < 1.0) { fragColor = base; return; }
    int n = int(clamp(px * 0.5, 4.0, 24.0));
    float j = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
    vec3 acc = vec3(0.0);
    float ws = 0.0;
    for (int i = 0; i < 24; i++) {
        if (i >= n) break;
        float t = (float(i) + j) / float(n) - 0.5;
        float w = 1.0 - abs(t) * 0.6;
        acc += texture(Sampler0, clamp(uv + v * t, TexelSize, 1.0 - TexelSize)).rgb * w;
        ws += w;
    }
    fragColor = vec4(acc / ws, 1.0);
}
