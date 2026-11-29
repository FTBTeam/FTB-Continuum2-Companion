#version 150

uniform float GameTime;
uniform vec4 ColorModulator;

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 cell = floor(texCoord * 16.0);
    float flicker = hash(cell + vec2(floor(t * 6.0), 0.0));
    float scan = smoothstep(0.0, 0.08, abs(fract(texCoord.y * 3.0 - t * 0.6) - 0.5) - 0.42);
    float edgeDist = min(min(texCoord.x, 1.0 - texCoord.x), min(texCoord.y, 1.0 - texCoord.y));
    float edge = 1.0 - smoothstep(0.0, 0.07, edgeDist);
    float pulse = 0.5 + 0.5 * sin(t * 3.0);
    float alpha = 0.10 + 0.08 * pulse + edge * 0.55 + scan * 0.25 + (flicker > 0.86 ? 0.45 : 0.0);
    vec3 green = vec3(0.24, 1.0, 0.36);
    vec3 glitch = vec3(0.85, 0.2, 1.0);
    vec3 color = mix(green, glitch, step(0.975, flicker));
    fragColor = vec4(color, clamp(alpha, 0.0, 0.85) * vertexColor.a) * ColorModulator;
}
