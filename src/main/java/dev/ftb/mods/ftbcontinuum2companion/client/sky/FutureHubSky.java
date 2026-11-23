package dev.ftb.mods.ftbcontinuum2companion.client.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.ftb.mods.ftbcontinuum2companion.client.variant.ShaderPacks;
import java.io.IOException;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;

/** A world-fixed zenith sky shared by all private dimensions using the Future Hub effects. */
public final class FutureHubSky extends DimensionSpecialEffects {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("continuum2", "future_hub");
    private static ShaderInstance sky;

    private FutureHubSky() {
        super(Float.NaN, false, SkyType.NORMAL, false, false);
    }

    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ID, new FutureHubSky());
    }

    public static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), ID, DefaultVertexFormat.POSITION),
                    shader -> sky = shader);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load the Future Hub sky shader", e);
        }
    }

    @Override
    public boolean renderSky(
            ClientLevel level,
            int ticks,
            float partialTick,
            Matrix4f view,
            Camera camera,
            Matrix4f projection,
            boolean foggy,
            Runnable setupFog) {
        // The supported shader pack draws its own sky, including its reflections and bloom.
        // Never run an arbitrary core shader inside Iris's replacement pipeline.
        if (sky == null
                || ShaderPacks.inUse()
                || foggy
                || camera.getFluidInCamera() != FogType.NONE
                || camera.getEntity() instanceof LivingEntity living
                        && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            return true;
        }
        setupFog.run();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        try {
            RenderSystem.setShader(() -> sky);
            sky.safeGetUniform("InverseProjection").set(new Matrix4f(projection).invert());
            sky.safeGetUniform("InverseView").set(new Matrix4f(view).invert());
            // Game time continues at fixed celestial midnight; the disk must still rotate.
            sky.safeGetUniform("AnimationTime").set((level.getGameTime() % 1728000L + partialTick) / 20.0f);
            sky.safeGetUniform("DysonProgress").set(DysonSwarmProgress.get(level.getGameTime()));
            var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            buffer.addVertex(-1, -1, 0);
            buffer.addVertex(1, -1, 0);
            buffer.addVertex(1, 1, 0);
            buffer.addVertex(-1, 1, 0);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        } finally {
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
        }
        return true;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return new Vec3(0.006, 0.008, 0.018);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public float[] getSunriseColor(float time, float partialTick) {
        return null;
    }
}
