package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ftb.mods.ftbcontinuum2companion.dino.GallimimusEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GallimimusRenderer extends GeoEntityRenderer<GallimimusEntity> {
    /**
     * The seat in rig pixels, on the back just above the body cube at the torso's centre: the rest pose of the
     * attachment in Dinosaurs. Any further forward and the rider's thighs reach into the neck.
     */
    private static final Vec3 SEAT = new Vec3(0.0, 1.75 * 16.0, 1.0);

    private final RiderSeat seat = new RiderSeat(SEAT);
    private final BoneLight light = new BoneLight(
            new RigPoint("body", new Vec3(0.0, 22.5, 1.0)),
            new RigPoint("neck_mid", new Vec3(0.0, 32.0, -6.0)),
            new RigPoint("head", new Vec3(0.0, 43.0, -8.0)),
            new RigPoint("tail", new Vec3(0.0, 24.0, 14.0)),
            new RigPoint("tail_tip", new Vec3(0.0, 24.0, 27.0)),
            new RigPoint("foot_left", new Vec3(4.0, 2.0, 3.0)),
            new RigPoint("foot_right", new Vec3(-4.0, 2.0, 3.0)));

    public GallimimusRenderer(EntityRendererProvider.Context context) {
        super(context, new GallimimusModel());
        shadowRadius = 0.6F;
        addRenderLayer(new GallimimusSaddleLayer(this));
    }

    @Override
    public void render(
            GallimimusEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight) {
        light.beginRender(poseStack, entity, partialTick, packedLight);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        entity.setSeat(seat.pose());
    }

    @Override
    public void renderRecursively(
            PoseStack poseStack,
            GallimimusEntity animatable,
            GeoBone bone,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            int colour) {
        if (!isReRender) {
            seat.capture(poseStack, bone);
        }
        super.renderRecursively(
                poseStack,
                animatable,
                bone,
                renderType,
                bufferSource,
                buffer,
                isReRender,
                partialTick,
                light.forBone(poseStack, bone, packedLight),
                packedOverlay,
                colour);
    }

    /** The seat is measured from here, with the animal's turn already on the stack and so out of the measurement. */
    @Override
    protected void applyRotations(
            GallimimusEntity animatable,
            PoseStack poseStack,
            float ageInTicks,
            float rotationYaw,
            float partialTick,
            float nativeScale) {
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        seat.beginRender(poseStack);
    }

    @Override
    protected float getDeathMaxRotation(GallimimusEntity animatable) {
        return 0.0F;
    }
}
