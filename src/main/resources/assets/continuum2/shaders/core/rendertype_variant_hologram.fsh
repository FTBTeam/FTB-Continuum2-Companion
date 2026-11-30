#version 150

#moj_import <fog.glsl>
#moj_import <continuum2:hologram.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float GameTime;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 color = hologram(Sampler0, texCoord0, vertexColor, ColorModulator, GameTime, vec3(0.35, 0.85, 1.0));
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
