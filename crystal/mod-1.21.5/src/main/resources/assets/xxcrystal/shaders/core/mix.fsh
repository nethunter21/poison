#version 150
// Classic trails: out = mix(frame, history, Keep)
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform float Keep;
in vec2 uv;
out vec4 fragColor;
void main() {
    fragColor = vec4(mix(texture(Sampler0, uv).rgb, texture(Sampler1, uv).rgb, Keep), 1.0);
}
