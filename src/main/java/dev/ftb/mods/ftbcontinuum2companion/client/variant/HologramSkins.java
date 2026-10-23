package dev.ftb.mods.ftbcontinuum2companion.client.variant;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import org.lwjgl.opengl.GL11;

final class HologramSkins {
    static final int FRAMES = 4;

    private static final float TINT_RED = 0.35F;
    private static final float TINT_GREEN = 0.85F;
    private static final float TINT_BLUE = 1.0F;
    private static final float[] LINE_BRIGHTNESS = {1.35F, 1.1F, 0.85F, 0.85F};
    private static final float[] LINE_ALPHA = {0.9F, 0.78F, 0.62F, 0.62F};

    private static final Map<ResourceLocation, ResourceLocation[]> CACHE = new HashMap<>();

    private HologramSkins() {}

    @Nullable
    static ResourceLocation frame(ResourceLocation skin, int frame) {
        ResourceLocation[] frames = CACHE.computeIfAbsent(skin, HologramSkins::build);
        return frames.length == 0 ? null : frames[Math.floorMod(frame, frames.length)];
    }

    private static ResourceLocation[] build(ResourceLocation skin) {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        AbstractTexture source = textures.getTexture(skin);
        RenderSystem.bindTexture(source.getId());
        int width = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int height = GlStateManager._getTexLevelParameter(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (width <= 0 || height <= 0) {
            return new ResourceLocation[0];
        }
        try (NativeImage pixels = new NativeImage(width, height, false)) {
            pixels.downloadTexture(0, false);
            ResourceLocation[] frames = new ResourceLocation[FRAMES];
            for (int frame = 0; frame < FRAMES; frame++) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                        "continuum2", "hologram/" + skin.getNamespace() + "/" + skin.getPath() + "_" + frame);
                textures.register(id, new DynamicTexture(tint(pixels, frame)));
                frames[frame] = id;
            }
            return frames;
        }
    }

    private static NativeImage tint(NativeImage source, int frame) {
        int width = source.getWidth();
        int height = source.getHeight();
        NativeImage out = new NativeImage(width, height, true);
        for (int y = 0; y < height; y++) {
            int line = Math.floorMod(y * 64 / height + frame, LINE_BRIGHTNESS.length);
            float brightness = LINE_BRIGHTNESS[line];
            float lineAlpha = LINE_ALPHA[line];
            for (int x = 0; x < width; x++) {
                int pixel = source.getPixelRGBA(x, y);
                int alpha = FastColor.ABGR32.alpha(pixel);
                if (alpha < 26) {
                    out.setPixelRGBA(x, y, 0);
                    continue;
                }
                float red = FastColor.ABGR32.red(pixel) / 255.0F;
                float green = FastColor.ABGR32.green(pixel) / 255.0F;
                float blue = FastColor.ABGR32.blue(pixel) / 255.0F;
                float luminance = 0.299F * red + 0.587F * green + 0.114F * blue;
                float glow = 0.45F + luminance;
                red = mix(red, TINT_RED * glow, 0.6F) * brightness;
                green = mix(green, TINT_GREEN * glow, 0.6F) * brightness;
                blue = mix(blue, TINT_BLUE * glow, 0.6F) * brightness;
                out.setPixelRGBA(
                        x,
                        y,
                        FastColor.ABGR32.color(
                                channel(alpha / 255.0F * lineAlpha), channel(blue), channel(green), channel(red)));
            }
        }
        return out;
    }

    private static float mix(float from, float to, float amount) {
        return from + (to - from) * amount;
    }

    private static int channel(float value) {
        return Math.max(0, Math.min(255, Math.round(value * 255.0F)));
    }
}
