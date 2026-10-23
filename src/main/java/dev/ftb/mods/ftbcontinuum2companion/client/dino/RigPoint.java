package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtil;

/**
 * A point named in the geo file's own pixel coordinates, followed through the animation on the bone that
 * carries it. GeckoLib mirrors X when it bakes a model, so a rig coordinate has to be mirrored to match it.
 * The bone's own tracked matrices are no use for this: GeckoLib builds them with `RenderUtil.translateMatrix`,
 * which adds rather than multiplies, so only their translation column survives.
 */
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

    /** Where the point has ended up in blocks, relative to the pose the entity itself was rendered at. */
    Vec3 measure(PoseStack poseStack, GeoBone bone, Matrix4f entityOrigin) {
        poseStack.pushPose();
        RenderUtil.prepMatrixForBone(poseStack, bone);
        Vector4f measured = new Vector4f(point);
        RenderUtil.invertAndMultiplyMatrices(new Matrix4f(poseStack.last().pose()), entityOrigin)
                .transform(measured);
        poseStack.popPose();
        // GeckoLib has already put the renderer's own scale and the entity's on the stack by the time it hands
        // it over, so a unit of the frame this comes back in is that many blocks, not one.
        Vector3f scale = entityOrigin.getScale(new Vector3f());
        return new Vec3(measured.x() * scale.x(), measured.y() * scale.y(), measured.z() * scale.z());
    }
}
