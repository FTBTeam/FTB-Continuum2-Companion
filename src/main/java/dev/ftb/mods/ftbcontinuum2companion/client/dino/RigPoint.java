package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtil;

final class RigPoint {
    private final String boneName;
    private final Vector4f point;

    RigPoint(String boneName, Vec3 rigPoint) {
        this.boneName = boneName;
        this.point =
                new Vector4f((float) -rigPoint.x / 16.0F, (float) rigPoint.y / 16.0F, (float) rigPoint.z / 16.0F, 1.0F);
    }

    String boneName() {
        return boneName;
    }

    boolean isOn(GeoBone bone) {
        return bone.getName().equals(boneName);
    }

    Vec3 measure(PoseStack poseStack, GeoBone bone, Matrix4f entityOrigin) {
        poseStack.pushPose();
        RenderUtil.prepMatrixForBone(poseStack, bone);
        Vector4f measured = new Vector4f(point);
        RenderUtil.invertAndMultiplyMatrices(new Matrix4f(poseStack.last().pose()), entityOrigin)
                .transform(measured);
        poseStack.popPose();
        Vector3f scale = entityOrigin.getScale(new Vector3f());
        return new Vec3(measured.x() * scale.x(), measured.y() * scale.y(), measured.z() * scale.z());
    }
}
