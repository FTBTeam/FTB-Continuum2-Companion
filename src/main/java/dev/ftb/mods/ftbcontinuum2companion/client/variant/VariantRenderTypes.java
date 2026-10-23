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

    @Nullable
    private static ShaderInstance hologramShader;

    private static final ShaderStateShard HOLOGRAM_SHADER = new ShaderStateShard(() -> hologramShader);

    private static final Function<ResourceLocation, RenderType> HOLOGRAM = Util.memoize(texture -> create(
            "continuum2_variant_hologram",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            1536,
            true,
            true,
            CompositeState.builder()
                    .setShaderState(HOLOGRAM_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .createCompositeState(true)));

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

    public static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), HOLOGRAM_SHADER_ID, DefaultVertexFormat.NEW_ENTITY),
                    shader -> hologramShader = shader);
        } catch (IOException e) {
            throw new IllegalStateException("could not load the variant hologram shader", e);
        }
    }
}
