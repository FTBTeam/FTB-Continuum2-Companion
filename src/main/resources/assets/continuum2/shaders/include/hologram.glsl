vec4 hologram(sampler2D sampler, vec2 uv, vec4 vertexColor, vec4 colorModulator, float gameTime, vec3 tint) {
    vec4 skin = texture(sampler, uv);
    if (skin.a < 0.1) {
        discard;
    }

    float seconds = gameTime * 1200.0;
    float luminance = dot(skin.rgb, vec3(0.299, 0.587, 0.114));
    vec3 rgb = mix(skin.rgb, tint * (0.45 + luminance), 0.6);

    float scanline = 0.78 + 0.22 * sin(gl_FragCoord.y * 1.6 - seconds * 9.0);
    float sweep = pow(0.5 + 0.5 * sin(gl_FragCoord.y * 0.025 - seconds * 2.5), 24.0);
    float flicker = 0.92 + 0.08 * sin(seconds * 41.0) * sin(seconds * 17.0);

    rgb = rgb * vertexColor.rgb * scanline + tint * sweep * 0.6;
    float alpha = clamp((0.5 + sweep * 0.35) * scanline * flicker, 0.0, 1.0) * vertexColor.a;

    return vec4(rgb, alpha) * colorModulator;
}
