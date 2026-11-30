package dev.ftb.mods.ftbcontinuum2companion.client.variant;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

public final class VariantRenderTypes extends RenderType {
    public static final ResourceLocation HOLOGRAM_SHADER_ID =
            ResourceLocation.fromNamespaceAndPath("continuum2", "rendertype_variant_hologram");
    public static final ResourceLocation TEMPORAL_HOLOGRAM_SHADER_ID =
            ResourceLocation.fromNamespaceAndPath("continuum2", "rendertype_temporal_variant_hologram");

    @Nullable
    private static ShaderInstance hologramShader;

    @Nullable
    private static ShaderInstance temporalHologramShader;

    private static final Function<ResourceLocation, RenderType> HOLOGRAM =
            hologramType("continuum2_variant_hologram", new ShaderStateShard(() -> hologramShader));

    private static final Function<ResourceLocation, RenderType> TEMPORAL_HOLOGRAM =
            hologramType("continuum2_temporal_variant_hologram", new ShaderStateShard(() -> temporalHologramShader));

    private static Function<ResourceLocation, RenderType> hologramType(String name, ShaderStateShard shader) {
        return Util.memoize(texture -> create(
                name,
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                1536,
                true,
                true,
                CompositeState.builder()
                        .setShaderState(shader)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(true)));
    }

    private VariantRenderTypes(
            String name,
            VertexFormat format,
            VertexFormat.Mode mode,
            int bufferSize,
            boolean affectsCrumbling,
            boolean sortOnUpload,
            Runnable setup,
            Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }

    public static RenderType hologram(ResourceLocation texture) {
        return HOLOGRAM.apply(texture);
    }

    public static RenderType temporalHologram(ResourceLocation texture) {
        return TEMPORAL_HOLOGRAM.apply(texture);
    }

    public static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), HOLOGRAM_SHADER_ID, DefaultVertexFormat.NEW_ENTITY),
                    shader -> hologramShader = shader);
            event.registerShader(
                    new ShaderInstance(
                            event.getResourceProvider(), TEMPORAL_HOLOGRAM_SHADER_ID, DefaultVertexFormat.NEW_ENTITY),
                    shader -> temporalHologramShader = shader);
        } catch (IOException e) {
            throw new IllegalStateException("could not load the variant hologram shader", e);
        }
    }
}
