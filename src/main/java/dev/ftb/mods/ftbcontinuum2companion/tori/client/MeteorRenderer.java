package dev.ftb.mods.ftbcontinuum2companion.tori.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ftb.mods.ftbcontinuum2companion.tori.MeteorEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class MeteorRenderer extends EntityRenderer<MeteorEntity> {
    private static final int FULL_BRIGHT = 0xF000F0;

    public MeteorRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public void render(
            MeteorEntity meteor, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        BlockState state = meteor.icon().getItem() instanceof BlockItem block
                ? block.getBlock().defaultBlockState()
                : Blocks.MAGMA_BLOCK.defaultBlockState();
        float spin = (meteor.tickCount + partialTick) * 12;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.mulPose(Axis.XP.rotationDegrees(spin * 0.7F));
        pose.scale(2.2F, 2.2F, 2.2F);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance()
                .getBlockRenderer()
                .renderSingleBlock(state, pose, buffers, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(meteor, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(MeteorEntity meteor) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
