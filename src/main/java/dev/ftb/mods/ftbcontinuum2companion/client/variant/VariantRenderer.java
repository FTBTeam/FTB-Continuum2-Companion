package dev.ftb.mods.ftbcontinuum2companion.client.variant;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ftb.mods.ftbcontinuum2companion.variant.MultidimensionalVariant;
import javax.annotation.Nullable;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class VariantRenderer
        extends LivingEntityRenderer<MultidimensionalVariant, PlayerModel<MultidimensionalVariant>> {
    private final PlayerModel<MultidimensionalVariant> wide;
    private final PlayerModel<MultidimensionalVariant> slim;
    private boolean shaderPack;

    public VariantRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.0F);
        this.wide = model;
        this.slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public void render(
            MultidimensionalVariant variant,
            float yaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight) {
        model = VariantSkins.skinFor(variant).model() == PlayerSkin.Model.SLIM ? slim : wide;
        shaderPack = ShaderPacks.inUse();
        MultiBufferSource target = buffers;
        if (shaderPack) {
            RenderType body = RenderType.entityTranslucentEmissive(getTextureLocation(variant));
            float time = variant.tickCount + partialTick;
            float alpha = 0.55F + 0.06F * Mth.sin(time * 1.7F) * Mth.sin(time * 0.6F);
            target = type -> type == body
                    ? new TintedVertexConsumer(buffers.getBuffer(type), 0.55F, 0.9F, 1.0F, alpha)
                    : buffers.getBuffer(type);
        }
        super.render(variant, yaw, partialTick, poseStack, target, LightTexture.FULL_BRIGHT);
    }

    @Override
    public ResourceLocation getTextureLocation(MultidimensionalVariant variant) {
        return VariantSkins.skinFor(variant).texture();
    }

    @Nullable
    @Override
    protected RenderType getRenderType(
            MultidimensionalVariant variant, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation texture = getTextureLocation(variant);
        return shaderPack ? RenderType.entityTranslucentEmissive(texture) : VariantRenderTypes.hologram(texture);
    }
}
