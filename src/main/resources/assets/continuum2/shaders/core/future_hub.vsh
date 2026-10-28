#version 150

in vec3 Position;
uniform mat4 InverseProjection;
uniform mat4 InverseView;
out vec3 skyDirection;

void main() {
    vec4 ray = InverseProjection * vec4(Position.xy, 1.0, 1.0);
    skyDirection = mat3(InverseView) * ray.xyz;
    gl_Position = vec4(Position.xy, 0.9999, 1.0);
}
