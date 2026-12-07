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

public class VariantRenderer
        extends LivingEntityRenderer<MultidimensionalVariant, PlayerModel<MultidimensionalVariant>> {
    private static final int TICKS_PER_SCANLINE_STEP = 5;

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
        super.render(variant, yaw, partialTick, poseStack, buffers, LightTexture.FULL_BRIGHT);
    }

    @Override
    public ResourceLocation getTextureLocation(MultidimensionalVariant variant) {
        return VariantSkins.skinFor(variant).texture();
    }

    @Nullable
    @Override
    protected RenderType getRenderType(
            MultidimensionalVariant variant, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation skin = getTextureLocation(variant);
        if (!shaderPack) {
            return VariantRenderTypes.hologram(skin);
        }
        ResourceLocation frame =
                HologramSkins.frame(skin, variant.tickCount / TICKS_PER_SCANLINE_STEP, HologramSkins.Tint.BLUE);
        return RenderType.entityTranslucent(frame == null ? skin : frame);
    }
}
