package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class HandleMoveVehicleBoundingBoxMixin {
    @Unique
    private static final double CONTINUUM2$MAX_VEHICLE_BOX_SIZE = 100000.0;

    @Redirect(
        method = "handleMoveVehicle",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;")
    )
    private AABB continuum2$sanitizeVehicleBox(Entity vehicle) {
        AABB box = vehicle.getBoundingBox();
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
        return new AABB(x - 2.0, y - 2.0, z - 2.0, x + 2.0, y + 2.0, z + 2.0);
    }

    @Unique
    private static boolean continuum2$isFinite(AABB box) {
        return Double.isFinite(box.minX) && Double.isFinite(box.minY) && Double.isFinite(box.minZ)
            && Double.isFinite(box.maxX) && Double.isFinite(box.maxY) && Double.isFinite(box.maxZ);
    }

    @Unique
    private static double continuum2$clamp(double v) {
        if (!Double.isFinite(v)) {
            return 0.0;
        }
        return Math.max(-3.0E7, Math.min(3.0E7, v));
    }
}
