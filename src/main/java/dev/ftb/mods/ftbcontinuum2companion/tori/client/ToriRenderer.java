package dev.ftb.mods.ftbcontinuum2companion.tori.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.ftb.mods.ftbcontinuum2companion.tori.ToriBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModList;
import org.joml.Matrix4f;

public class ToriRenderer implements BlockEntityRenderer<ToriBlockEntity> {
    private static final boolean ADV_ROCKETRY = ModList.get().isLoaded("adv_rocketry");
    private static final ResourceLocation GLOW =
            ResourceLocation.fromNamespaceAndPath("continuum2", "textures/block/tori_glow.png");
    private static final ResourceLocation PLANET = ADV_ROCKETRY
            ? ResourceLocation.fromNamespaceAndPath(
                    "adv_rocketry", "textures/legacy/advancedrocketry/planets/earthlike.png")
            : GLOW;
    private static final ResourceLocation RINGS = ADV_ROCKETRY
            ? ResourceLocation.fromNamespaceAndPath(
                    "adv_rocketry", "textures/legacy/advancedrocketry/planets/rings.png")
            : GLOW;
    private static final int FULL_BRIGHT = 0xF000F0;

    public ToriRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
            ToriBlockEntity tori,
            float partialTick,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay) {
        if (tori.getLevel() == null) {
            return;
        }
        float time = tori.getLevel().getGameTime() + partialTick;
        boolean busy = tori.status().busy();
        float flicker = 0.82F + 0.18F * Mth.sin(time * 0.9F) * Mth.sin(time * 0.37F);
        float r = busy ? 1.0F : 0.35F;
        float g = busy ? 0.6F : 0.95F;
        float b = busy ? 0.25F : 1.0F;
        float spin = time * (busy ? 6.0F : 1.5F);

        pose.pushPose();
        pose.translate(0.5, 0.56 + 0.02 * Mth.sin(time * 0.08F), 0.5);

        pose.pushPose();
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees(spin * 0.3F));
        quad(buffers.getBuffer(RenderType.eyes(PLANET)), pose.last().pose(), 0.14F, r, g, b, flicker);
        pose.popPose();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.mulPose(Axis.XP.rotationDegrees(70));
        VertexConsumer rings = buffers.getBuffer(RenderType.eyes(RINGS));
        quad(rings, pose.last().pose(), 0.26F, r, g, b, flicker * 0.8F);
        pose.mulPose(Axis.XP.rotationDegrees(180));
        quad(rings, pose.last().pose(), 0.26F, r, g, b, flicker * 0.8F);
        pose.popPose();

        float sweep = ((time * 0.02F) % 1.0F) * 0.3F - 0.12F;
        pose.translate(0, sweep, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        VertexConsumer scan = buffers.getBuffer(RenderType.eyes(GLOW));
        quad(scan, pose.last().pose(), 0.3F, r * 0.5F, g * 0.5F, b * 0.5F, 0.4F);
        pose.mulPose(Axis.XP.rotationDegrees(180));
        quad(scan, pose.last().pose(), 0.3F, r * 0.5F, g * 0.5F, b * 0.5F, 0.4F);
        pose.popPose();
    }

    private static void quad(VertexConsumer buffer, Matrix4f matrix, float size, float r, float g, float b, float a) {
        vertex(buffer, matrix, -size, -size, 0, 1, r, g, b, a);
        vertex(buffer, matrix, size, -size, 1, 1, r, g, b, a);
        vertex(buffer, matrix, size, size, 1, 0, r, g, b, a);
        vertex(buffer, matrix, -size, size, 0, 0, r, g, b, a);
    }

    private static void vertex(
            VertexConsumer buffer,
            Matrix4f matrix,
            float x,
            float y,
            float u,
            float v,
            float r,
            float g,
            float b,
            float a) {
        buffer.addVertex(matrix, x, y, 0)
                .setColor(r * a, g * a, b * a, 1.0F)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT)
                .setNormal(0, 1, 0);
    }
}
