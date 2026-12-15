#version 150
// Dual-Kawase blur (down / up sample). Used on tiny buffers for the frosted HUD, so it costs almost nothing.
uniform sampler2D Sampler0;
uniform vec2 HalfPixel;
uniform float Up;
in vec2 uv;
out vec4 fragColor;

void main() {
    vec2 h = HalfPixel;
    vec4 s;
    if (Up < 0.5) {
        s = texture(Sampler0, uv) * 4.0;
        s += texture(Sampler0, uv - h);
        s += texture(Sampler0, uv + h);
        s += texture(Sampler0, uv + vec2(h.x, -h.y));
        s += texture(Sampler0, uv - vec2(h.x, -h.y));
        s /= 8.0;
    } else {
        s = texture(Sampler0, uv + vec2(-h.x * 2.0, 0.0));
        s += texture(Sampler0, uv + vec2(-h.x, h.y)) * 2.0;
        s += texture(Sampler0, uv + vec2(0.0, h.y * 2.0));
        s += texture(Sampler0, uv + vec2(h.x, h.y)) * 2.0;
        s += texture(Sampler0, uv + vec2(h.x * 2.0, 0.0));
        s += texture(Sampler0, uv + vec2(h.x, -h.y)) * 2.0;
        s += texture(Sampler0, uv + vec2(0.0, -h.y * 2.0));
        s += texture(Sampler0, uv + vec2(-h.x, -h.y)) * 2.0;
        s /= 12.0;
    }
    fragColor = vec4(s.rgb, 1.0);
}
