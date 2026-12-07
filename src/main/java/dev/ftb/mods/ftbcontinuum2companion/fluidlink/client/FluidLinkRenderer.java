package dev.ftb.mods.ftbcontinuum2companion.fluidlink.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ftb.mods.ftbcontinuum2companion.fluidlink.FluidLinkBlockEntity;
import dev.ftb.mods.ftbcontinuum2companion.fluidlink.FluidLinkStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

public class FluidLinkRenderer implements BlockEntityRenderer<FluidLinkBlockEntity> {
    private static final float INSET = 0.0635F;
    private static final float MIN = INSET;
    private static final float MAX = 1.0F - INSET;

    public FluidLinkRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
            FluidLinkBlockEntity link,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int light,
            int overlay) {
        FluidStack fluid = link.displayed();
        if (fluid.isEmpty()) {
            return;
        }
        float fill = Mth.clamp(fluid.getAmount() / (float) FluidLinkStorage.CAPACITY, 0.02F, 1.0F);
        IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid.getFluid());
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(extensions.getStillTexture(fluid));
        int color = extensions.getTintColor(fluid);
        if ((color >>> 24) == 0) {
            color |= 0xFF000000;
        }
        float height = (MAX - MIN) * fill;
        boolean gas = fluid.getFluid().getFluidType().isLighterThanAir();
        float y0 = gas ? MAX - height : MIN;
        float y1 = y0 + height;

        VertexConsumer consumer = buffers.getBuffer(Sheets.translucentCullBlockSheet());
        PoseStack.Pose pose = poseStack.last();
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        float vTop = Mth.lerp(1.0F - (y1 - y0), v0, v1);

        quad(
                consumer, pose, color, light, 0, 1, 0, MIN, y1, MIN, MIN, y1, MAX, MAX, y1, MAX, MAX, y1, MIN, u0, v0,
                u1, v1);
        quad(
                consumer, pose, color, light, 0, -1, 0, MIN, y0, MAX, MIN, y0, MIN, MAX, y0, MIN, MAX, y0, MAX, u0, v0,
                u1, v1);
        quad(
                consumer, pose, color, light, 0, 0, -1, MAX, y1, MIN, MAX, y0, MIN, MIN, y0, MIN, MIN, y1, MIN, u0,
                vTop, u1, v1);
        quad(
                consumer, pose, color, light, 0, 0, 1, MIN, y1, MAX, MIN, y0, MAX, MAX, y0, MAX, MAX, y1, MAX, u0, vTop,
                u1, v1);
        quad(
                consumer, pose, color, light, -1, 0, 0, MIN, y1, MIN, MIN, y0, MIN, MIN, y0, MAX, MIN, y1, MAX, u0,
                vTop, u1, v1);
        quad(
                consumer, pose, color, light, 1, 0, 0, MAX, y1, MAX, MAX, y0, MAX, MAX, y0, MIN, MAX, y1, MIN, u0, vTop,
                u1, v1);
    }

    private static void quad(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            int color,
            int light,
            float nx,
            float ny,
            float nz,
            float x0,
            float y0,
            float z0,
            float x1,
            float y1,
            float z1,
            float x2,
            float y2,
            float z2,
            float x3,
            float y3,
            float z3,
            float uMin,
            float vMin,
            float uMax,
            float vMax) {
        vertex(consumer, pose, color, light, nx, ny, nz, x0, y0, z0, uMin, vMin);
        vertex(consumer, pose, color, light, nx, ny, nz, x1, y1, z1, uMin, vMax);
        vertex(consumer, pose, color, light, nx, ny, nz, x2, y2, z2, uMax, vMax);
        vertex(consumer, pose, color, light, nx, ny, nz, x3, y3, z3, uMax, vMin);
    }

    private static void vertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            int color,
            int light,
            float nx,
            float ny,
            float nz,
            float x,
            float y,
            float z,
            float u,
            float v) {
        consumer.addVertex(pose, x, y, z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
