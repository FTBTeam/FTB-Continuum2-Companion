package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ftb.mods.ftbcontinuum2companion.dino.SaddledDino;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * Follows the saddle through the animation, so the rider sits where the saddle is rather than where the entity is,
 * and leans the way the saddle leans. Two points on the seat bone give both: where the seat has ended up, and the
 * axis standing out of it. The animal's own turn is taken back out of the measurement, because the seat is written
 * on the frame and read on the tick: a yaw a frame old swings the rider off the saddle by the length of the lever
 * the moment it turns. What is left is the seat with the animal facing yaw zero, which the entity turns the way
 * vanilla turns its own attachment points.
 */
final class RiderSeat {
    /** The bone the saddle is drawn on, and the one the rider rides. */
    private static final String SEAT_BONE = "body";
    /** A rig block straight up out of the seat; the pair of points is what the saddle's own up is measured from. */
    private static final double UP_PROBE = 16.0;

    private final RigPoint seat;
    private final RigPoint above;
    private final Matrix4f entityOrigin = new Matrix4f();

    @Nullable
    private SaddledDino.Seat pose;

    /** The seat in rig pixels, in the geo file's own axes. */
    RiderSeat(Vec3 rigPoint) {
        seat = new RigPoint(SEAT_BONE, rigPoint);
        above = new RigPoint(SEAT_BONE, rigPoint.add(0.0, UP_PROBE, 0.0));
    }

    /** Call with the animal's own rotation already on the stack, so nothing measured against it carries the yaw. */
    void beginRender(PoseStack poseStack) {
        entityOrigin.set(poseStack.last().pose());
        pose = null;
    }

    void capture(PoseStack poseStack, GeoBone bone) {
        if (!seat.isOn(bone)) {
            return;
        }
        Vec3 measured = seat.measure(poseStack, bone, entityOrigin);
        Vec3 up = above.measure(poseStack, bone, entityOrigin).subtract(measured);
        pose = new SaddledDino.Seat(halfTurn(measured), halfTurn(up).normalize());
    }

    /** GeckoLib turns the model by 180 - yaw; with the yaw gone the half turn is left, a flip of x and z. */
    private static Vec3 halfTurn(Vec3 measured) {
        return new Vec3(-measured.x, measured.y, -measured.z);
    }

    @Nullable
    SaddledDino.Seat pose() {
        return pose;
    }
}
