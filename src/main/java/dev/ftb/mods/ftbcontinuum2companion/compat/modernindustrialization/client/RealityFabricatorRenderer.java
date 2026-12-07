package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.client;

import aztech.modern_industrialization.client.machines.multiblocks.MultiblockMachineBER;
import aztech.modern_industrialization.machines.blockentities.multiblocks.AbstractCraftingMultiblockBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.MultiblockMachineBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumMultiblocks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class RealityFabricatorRenderer extends MultiblockMachineBER {
    private static final int RING_SEGMENTS = 32;
    private static final int RIBBONS = 3;
    private static final int RIBBON_STEPS = 48;

    public RealityFabricatorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            MultiblockMachineBlockEntity machine,
            float partialTick,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay) {
        super.render(machine, partialTick, pose, buffers, light, overlay);
        if (!machine.isShapeValid() || machine.getLevel() == null) {
            return;
        }
        boolean active = machine instanceof AbstractCraftingMultiblockBlockEntity crafting
                && crafting.getMachineModelData().isActive;
        Direction facing = machine.orientation.facingDirection;
        Vector3f back = new Vector3f(
                facing.getOpposite().getStepX(),
                facing.getOpposite().getStepY(),
                facing.getOpposite().getStepZ());
        Vector3f up = new Vector3f(0, 1, 0);
        Vector3f side = new Vector3f(back).cross(up).normalize();
        float time = (machine.getLevel().getGameTime() % 24000L + partialTick) / 20.0F;
        float speed = active ? 1.0F : 0.25F;
        float glow = active ? 1.0F : 0.45F;

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        float length = ContinuumMultiblocks.MK4_DEPTH - 1.6F;
        drawTear(buffer, matrix, back, side, up, time * speed, length, glow);
        int index = 0;
        for (int layer : ContinuumMultiblocks.MK4_COIL_LAYERS) {
            float depth = ContinuumMultiblocks.MK4_DEPTH - 1 - layer;
            float direction = index % 2 == 0 ? 1.0F : -1.0F;
            drawRing(buffer, matrix, back, side, up, depth, 2.1F, time * speed * 1.6F * direction, glow);
            drawRing(buffer, matrix, back, side, up, depth, 1.55F, -time * speed * 2.3F * direction, glow * 0.7F);
            index++;
        }
        pose.popPose();
    }

    private static void drawTear(
            VertexConsumer buffer,
            Matrix4f matrix,
            Vector3f back,
            Vector3f side,
            Vector3f up,
            float time,
            float length,
            float glow) {
        for (int ribbon = 0; ribbon < RIBBONS; ribbon++) {
            float offset = ribbon * Mth.TWO_PI / RIBBONS;
            for (int step = 0; step < RIBBON_STEPS; step++) {
                float d0 = 0.6F + length * step / RIBBON_STEPS;
                float d1 = 0.6F + length * (step + 1) / RIBBON_STEPS;
                float a0 = offset + time * 0.9F + d0 * 0.55F;
                float a1 = offset + time * 0.9F + d1 * 0.55F;
                float r0 = radius(d0, time, ribbon);
                float r1 = radius(d1, time, ribbon);
                float flicker = 0.75F + 0.25F * Mth.sin(time * 7.0F + step * 0.9F + ribbon);
                int alpha = (int) (150 * glow * flicker * taper(d0, length));
                Vector3f p0 = point(back, side, up, d0, r0, a0);
                Vector3f p1 = point(back, side, up, d1, r1, a1);
                Vector3f q0 = point(back, side, up, d0, r0 * 0.35F, a0 + 0.35F);
                Vector3f q1 = point(back, side, up, d1, r1 * 0.35F, a1 + 0.35F);
                quad(buffer, matrix, p0, p1, q1, q0, 190, 120, 255, alpha);
                quad(buffer, matrix, q0, q1, p1, p0, 255, 235, 255, alpha / 2);
            }
        }
    }

    private static float radius(float depth, float time, int ribbon) {
        return 0.7F + 0.18F * Mth.sin(depth * 1.3F + time * 2.0F + ribbon * 2.1F);
    }

    private static float taper(float depth, float length) {
        float edge = Math.min(depth, length - depth + 0.6F);
        return Mth.clamp(edge / 1.5F, 0.0F, 1.0F);
    }

    private static void drawRing(
            VertexConsumer buffer,
            Matrix4f matrix,
            Vector3f back,
            Vector3f side,
            Vector3f up,
            float depth,
            float radius,
            float angle,
            float glow) {
        float width = 0.12F;
        for (int segment = 0; segment < RING_SEGMENTS; segment++) {
            if (segment % 4 == 3) {
                continue;
            }
            float a0 = angle + segment * Mth.TWO_PI / RING_SEGMENTS;
            float a1 = angle + (segment + 0.8F) * Mth.TWO_PI / RING_SEGMENTS;
            int alpha = (int) (170 * glow);
            Vector3f p0 = point(back, side, up, depth - width, radius, a0);
            Vector3f p1 = point(back, side, up, depth - width, radius, a1);
            Vector3f p2 = point(back, side, up, depth + width, radius, a1);
            Vector3f p3 = point(back, side, up, depth + width, radius, a0);
            quad(buffer, matrix, p0, p1, p2, p3, 255, 170, 70, alpha);
            quad(buffer, matrix, p3, p2, p1, p0, 255, 170, 70, alpha);
        }
    }

    private static Vector3f point(Vector3f back, Vector3f side, Vector3f up, float depth, float radius, float angle) {
        return new Vector3f(back)
                .mul(depth)
                .add(new Vector3f(side).mul(Mth.cos(angle) * radius))
                .add(new Vector3f(up).mul(Mth.sin(angle) * radius));
    }

    private static void quad(
            VertexConsumer buffer,
            Matrix4f matrix,
            Vector3f a,
            Vector3f b,
            Vector3f c,
            Vector3f d,
            int red,
            int green,
            int blue,
            int alpha) {
        buffer.addVertex(matrix, a.x, a.y, a.z).setColor(red, green, blue, alpha);
        buffer.addVertex(matrix, b.x, b.y, b.z).setColor(red, green, blue, alpha);
        buffer.addVertex(matrix, c.x, c.y, c.z).setColor(red, green, blue, alpha);
        buffer.addVertex(matrix, d.x, d.y, d.z).setColor(red, green, blue, alpha);
    }

    @Override
    public boolean shouldRenderOffScreen(MultiblockMachineBlockEntity machine) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(MultiblockMachineBlockEntity machine) {
        return new AABB(machine.getBlockPos()).inflate(ContinuumMultiblocks.MK4_DEPTH + 2);
    }
}
