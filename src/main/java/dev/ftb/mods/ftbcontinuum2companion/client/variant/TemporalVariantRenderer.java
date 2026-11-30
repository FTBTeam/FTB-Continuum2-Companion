package dev.ftb.mods.ftbcontinuum2companion.client.variant;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ftb.mods.ftbcontinuum2companion.incursion.variant.TemporalVariant;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

public class TemporalVariantRenderer extends LivingEntityRenderer<TemporalVariant, PlayerModel<TemporalVariant>> {
    private static final int TICKS_PER_SCANLINE_STEP = 5;

    private final PlayerModel<TemporalVariant> wide;
    private final PlayerModel<TemporalVariant> slim;
    private boolean shaderPack;

    public TemporalVariantRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.wide = model;
        this.slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(
            TemporalVariant variant,
            float yaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight) {
        model = skinFor(variant).model() == PlayerSkin.Model.SLIM ? slim : wide;
        HumanoidModel.ArmPose pose = variant.isAiming()
                ? HumanoidModel.ArmPose.BOW_AND_ARROW
                : variant.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        model.rightArmPose = pose;
        model.leftArmPose = variant.isAiming() ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.EMPTY;
        shaderPack = ShaderPacks.inUse();
        super.render(variant, yaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(TemporalVariant variant) {
        return skinFor(variant).texture();
    }

    @Nullable
    @Override
    protected RenderType getRenderType(
            TemporalVariant variant, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation skin = getTextureLocation(variant);
        if (!shaderPack) {
            return VariantRenderTypes.temporalHologram(skin);
        }
        ResourceLocation frame =
                HologramSkins.frame(skin, variant.tickCount / TICKS_PER_SCANLINE_STEP, HologramSkins.Tint.RED);
        return RenderType.entityTranslucent(frame == null ? skin : frame);
    }

    @Override
    protected boolean shouldShowName(TemporalVariant variant) {
        return variant.hasCustomName() && variant == entityRenderDispatcher.crosshairPickEntity;
    }

    private static PlayerSkin skinFor(TemporalVariant variant) {
        UUID source = variant.sourceId().orElse(variant.getUUID());
        Minecraft minecraft = Minecraft.getInstance();
        if (!variant.skinValue().isEmpty()) {
            GameProfile profile = new GameProfile(source, variant.sourceName());
            String signature = variant.skinSignature().isEmpty() ? null : variant.skinSignature();
            profile.getProperties().put("textures", new Property("textures", variant.skinValue(), signature));
            return minecraft.getSkinManager().getInsecureSkin(profile);
        }
        ClientPacketListener connection = minecraft.getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(source);
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(source);
    }
}
