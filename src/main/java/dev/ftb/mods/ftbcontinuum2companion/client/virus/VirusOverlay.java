package dev.ftb.mods.ftbcontinuum2companion.client.virus;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ftb.mods.ftbcontinuum2companion.virus.VirusSync;
import java.io.IOException;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

public final class VirusOverlay extends RenderType {
    private static final ResourceLocation SHADER_ID =
            ResourceLocation.fromNamespaceAndPath("continuum2", "rendertype_machine_virus");
    private static final double RANGE = 64.0;
    private static final float GROW = 0.012F;

    private static ShaderInstance shader;
    private static final ShaderStateShard SHADER = new ShaderStateShard(() -> shader);

    public static final RenderType TYPE = create(
            "continuum2_machine_virus",
            DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,
            1024,
            false,
            true,
            CompositeState.builder()
                    .setShaderState(SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .createCompositeState(false));

    private VirusOverlay(
            String name,
            VertexFormat format,
            VertexFormat.Mode mode,
            int size,
            boolean crumbling,
            boolean sort,
            Runnable setup,
            Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    public static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), SHADER_ID, DefaultVertexFormat.POSITION_TEX_COLOR),
                    s -> shader = s);
        } catch (IOException e) {
            throw new IllegalStateException("could not load the machine virus shader", e);
        }
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Map<Long, Long> infected = VirusSync.clientInfected();
        Minecraft minecraft = Minecraft.getInstance();
        if (infected.isEmpty() || minecraft.level == null || shader == null) {
            return;
        }
        long now = minecraft.level.getGameTime();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(TYPE);
        boolean any = false;
        for (Map.Entry<Long, Long> e : infected.entrySet()) {
            if (e.getValue() <= now) {
                continue;
            }
            BlockPos pos = BlockPos.of(e.getKey());
            if (pos.getCenter().distanceToSqr(camera) > RANGE * RANGE) {
                continue;
            }
            pose.pushPose();
            pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            cube(buffer, pose.last().pose(), -GROW, 1 + GROW);
            pose.popPose();
            any = true;
        }
        if (any) {
            buffers.endBatch(TYPE);
        }
    }

    private static void cube(VertexConsumer b, Matrix4f m, float lo, float hi) {
        quad(b, m, lo, lo, lo, hi, lo, lo, hi, hi, lo, lo, hi, lo);
        quad(b, m, lo, lo, hi, lo, hi, hi, hi, hi, hi, hi, lo, hi);
        quad(b, m, lo, lo, lo, lo, hi, lo, lo, hi, hi, lo, lo, hi);
        quad(b, m, hi, lo, lo, hi, lo, hi, hi, hi, hi, hi, hi, lo);
        quad(b, m, lo, lo, lo, lo, lo, hi, hi, lo, hi, hi, lo, lo);
        quad(b, m, lo, hi, lo, hi, hi, lo, hi, hi, hi, lo, hi, hi);
    }

    private static void quad(
            VertexConsumer b,
            Matrix4f m,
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
            float z3) {
        b.addVertex(m, x0, y0, z0).setUv(0, 0).setColor(1F, 1F, 1F, 1F);
        b.addVertex(m, x1, y1, z1).setUv(1, 0).setColor(1F, 1F, 1F, 1F);
        b.addVertex(m, x2, y2, z2).setUv(1, 1).setColor(1F, 1F, 1F, 1F);
        b.addVertex(m, x3, y3, z3).setUv(0, 1).setColor(1F, 1F, 1F, 1F);
    }
}
