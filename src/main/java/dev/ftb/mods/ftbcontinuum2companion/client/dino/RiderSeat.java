package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ftb.mods.ftbcontinuum2companion.dino.SaddledDino;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;

final class RiderSeat {
    private static final String SEAT_BONE = "body";
    private static final double UP_PROBE = 16.0;

    private final RigPoint seat;
    private final RigPoint above;
    private final Matrix4f entityOrigin = new Matrix4f();

    @Nullable
    private SaddledDino.Seat pose;

    RiderSeat(Vec3 rigPoint) {
        seat = new RigPoint(SEAT_BONE, rigPoint);
        above = new RigPoint(SEAT_BONE, rigPoint.add(0.0, UP_PROBE, 0.0));
    }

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

    private static Vec3 halfTurn(Vec3 measured) {
        return new Vec3(-measured.x, measured.y, -measured.z);
    }

    @Nullable
    SaddledDino.Seat pose() {
        return pose;
    }
}
