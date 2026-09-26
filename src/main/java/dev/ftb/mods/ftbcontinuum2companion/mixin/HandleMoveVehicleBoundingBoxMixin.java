package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class HandleMoveVehicleBoundingBoxMixin {
    @Unique
    private static final double CONTINUUM2$MAX_VEHICLE_BOX_SIZE = 100000.0;

    @Unique
    private static final double CONTINUUM2$FALLBACK_HALF_EXTENT = 2.0;

    @Unique
    private static final double CONTINUUM2$MAX_COORDINATE = 3.0E7;

    @WrapOperation(
            method = "handleMoveVehicle",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private AABB continuum2$sanitizeVehicleBox(Entity vehicle, Operation<AABB> original) {
        AABB box = original.call(vehicle);
        if (!CompanionConfig.guardOversizedVehicleBoundingBox()) {
            return box;
        }
        if (continuum2$isFinite(box) && box.getSize() <= CONTINUUM2$MAX_VEHICLE_BOX_SIZE) {
            return box;
        }
        Vec3 pos = vehicle.position();
        double x = continuum2$clamp(pos.x);
        double y = continuum2$clamp(pos.y);
        double z = continuum2$clamp(pos.z);
        double half = CONTINUUM2$FALLBACK_HALF_EXTENT;
        return new AABB(x - half, y - half, z - half, x + half, y + half, z + half);
    }

    @Unique
    private static boolean continuum2$isFinite(AABB box) {
        return Double.isFinite(box.minX)
                && Double.isFinite(box.minY)
                && Double.isFinite(box.minZ)
                && Double.isFinite(box.maxX)
                && Double.isFinite(box.maxY)
                && Double.isFinite(box.maxZ);
    }

    @Unique
    private static double continuum2$clamp(double v) {
        if (!Double.isFinite(v)) {
            return 0.0;
        }
        return Math.max(-CONTINUUM2$MAX_COORDINATE, Math.min(CONTINUUM2$MAX_COORDINATE, v));
    }
}
