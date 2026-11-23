#version 150

uniform float AnimationTime;
uniform float DysonProgress;
in vec3 skyDirection;
out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x),
                   mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x),
                   mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

vec3 stars(vec3 ray) {
    // A three-dimensional grid avoids a seam or singularity above the player.
    vec3 p = ray * 220.0;
    vec3 cell = floor(p);
    vec3 center = vec3(hash(cell), hash(cell + 17.0), hash(cell + 53.0));
    float d = length(fract(p) - center);
    float light = (1.0 - smoothstep(0.025, 0.16, d)) * step(0.985, hash(cell + 97.0));
    return mix(vec3(0.55, 0.68, 1.0), vec3(1.0, 0.84, 0.62), hash(cell + 11.0)) * light;
}

void main() {
    vec3 ray = normalize(skyDirection);
    vec2 p = ray.xz / max(ray.y, 0.001);
    float radius = length(p);
    const float horizon = 0.18;
    float facing = step(0.0, ray.y);
    // Approximate lensing of the starfield around the silhouette.
    float bend = 0.014 / max(radius * radius, 0.018) * facing;
    vec3 lensed = normalize(vec3(ray.x * (1.0 + bend), ray.y, ray.z * (1.0 + bend)));
    float nebula = pow(noise(lensed * 3.0 + 7.0), 3.0);
    vec3 color = vec3(0.003, 0.005, 0.013) + vec3(0.035, 0.025, 0.075) * nebula;
    color += stars(lensed) + stars(lensed * 1.43) * 0.35;

    if (ray.y > 0.0) {
        // Tilt the disk in world space, keeping its center fixed at the zenith.
        vec2 disk = vec2(p.x * 0.94 + p.y * 0.34, (-p.x * 0.34 + p.y * 0.94) / 0.32);
        float r = length(disk);
        float angle = atan(disk.y, disk.x);
        float phase = angle - AnimationTime * 0.15 / max(r, 0.15);
        float grain = noise(vec3(cos(phase) * 12.0, sin(phase) * 12.0, r * 65.0));
        float ribbons = 0.65 + 0.35 * sin(r * 290.0 + grain * 5.0);
        float diskLight = smoothstep(0.20, 0.24, r) * (1.0 - smoothstep(0.28, 0.85, r));
        diskLight *= (0.45 + 0.55 * grain) * ribbons;
        vec3 hot = mix(vec3(1.0, 0.25, 0.025), vec3(1.0, 0.86, 0.60), exp(-r * 3.0));
        float visible = smoothstep(horizon - 0.002, horizon + 0.002, radius);
        float captured = smoothstep(0.75, 1.0, DysonProgress);
        color *= visible;
        color += hot * diskLight * 1.7 * (1.0 - 0.4 * captured) * visible;
        if (DysonProgress > 0.0) {
            float swarmRadius = 1.05;
            float width = 0.05 + 0.2 * DysonProgress;
            float band = exp(-pow((r - swarmRadius) / width, 2.0));
            float orbit = angle + AnimationTime * 0.04;
            vec3 cell = vec3(floor(orbit * 140.0), floor(r * 160.0), 3.0);
            float seed = hash(cell);
            float glint = step(1.0 - 0.85 * DysonProgress, seed) * (0.55 + 0.45 * sin(AnimationTime * 2.5 + seed * 40.0));
            vec3 sail = vec3(0.72, 0.84, 1.0);
            color += sail * band * glint * 0.8 * visible;
            color += sail * band * 0.1 * DysonProgress * visible;
            color += vec3(1.0, 0.95, 0.85) * exp(-abs(r - swarmRadius) * 90.0) * smoothstep(0.95, 1.0, DysonProgress) * visible;
        }
        // Bent light from the rear disk wraps over and under the event horizon.
        float halo = exp(-abs(radius - horizon * 1.12) * 65.0);
        float photon = exp(-abs(radius - horizon * 1.015) * 430.0);
        float arcNoise = 0.75 + 0.25 * noise(vec3(p * 45.0, AnimationTime * 0.3));
        color += vec3(1.0, 0.48, 0.12) * halo * arcNoise * visible;
        color += vec3(1.0, 0.91, 0.72) * photon * 1.8;
        color += vec3(0.14, 0.055, 0.018) * exp(-abs(radius - 0.22) * 12.0) * visible;
    }
    fragColor = vec4(1.0 - exp(-color * 1.4), 1.0);
}
