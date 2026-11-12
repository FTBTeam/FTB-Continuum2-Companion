package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class HandleMoveVehicleBoundingBoxMixin {
    @Unique
    private static final Logger CONTINUUM2$LOGGER = LoggerFactory.getLogger("continuum2/vehicle_guard");

    @Unique
    private static final double CONTINUUM2$MAX_VEHICLE_BOX_SIZE = 64.0;

    @Unique
    private static final double CONTINUUM2$MAX_VEHICLE_MOVE_SQR = 100.0;

    @Unique
    private static final double CONTINUUM2$FALLBACK_HALF_EXTENT = 2.0;

    @Unique
    private static final double CONTINUUM2$MAX_COORDINATE = 3.0E7;

    @Unique
    private static final long CONTINUUM2$LOG_INTERVAL_MS = 10_000L;

    @Unique
    private static long continuum2$lastLog;

    @Shadow
    public ServerPlayer player;

    @WrapOperation(
            method = "handleMoveVehicle",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private AABB continuum2$sanitizeVehicleBox(Entity vehicle, Operation<AABB> original) {
        AABB box = original.call(vehicle);
        if (!CompanionConfig.guardOversizedVehicleBoundingBox() || continuum2$isSane(box)) {
            return box;
        }
        Vec3 pos = vehicle.position();
        double x = continuum2$clamp(pos.x);
        double y = continuum2$clamp(pos.y);
        double z = continuum2$clamp(pos.z);
        double half = CONTINUUM2$FALLBACK_HALF_EXTENT;
        return new AABB(x - half, y - half, z - half, x + half, y + half, z + half);
    }

    @WrapOperation(
            method = "handleMoveVehicle",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void continuum2$guardVehicleMove(Entity vehicle, MoverType type, Vec3 delta, Operation<Void> original) {
        if (CompanionConfig.guardOversizedVehicleBoundingBox()) {
            AABB box = vehicle.getBoundingBox();
            boolean finiteDelta = Double.isFinite(delta.x) && Double.isFinite(delta.y) && Double.isFinite(delta.z);
            if (!finiteDelta || delta.lengthSqr() > CONTINUUM2$MAX_VEHICLE_MOVE_SQR || !continuum2$isSane(box)) {
                continuum2$log(vehicle, box, delta);
                return;
            }
        }
        original.call(vehicle, type, delta);
    }

    @Unique
    private void continuum2$log(Entity vehicle, AABB box, Vec3 delta) {
        long now = System.currentTimeMillis();
        if (now - continuum2$lastLog < CONTINUUM2$LOG_INTERVAL_MS) {
            return;
        }
        continuum2$lastLog = now;
        CONTINUUM2$LOGGER.warn(
                "Refused vehicle move for {}: {} at {} in {}, box {}, delta {}",
                player.getGameProfile().getName(),
                BuiltInRegistries.ENTITY_TYPE.getKey(vehicle.getType()),
                vehicle.position(),
                vehicle.level().dimension().location(),
                box,
                delta);
    }

    @Unique
    private static boolean continuum2$isSane(AABB box) {
        return Double.isFinite(box.minX)
                && Double.isFinite(box.minY)
                && Double.isFinite(box.minZ)
                && Double.isFinite(box.maxX)
                && Double.isFinite(box.maxY)
                && Double.isFinite(box.maxZ)
                && box.getXsize() <= CONTINUUM2$MAX_VEHICLE_BOX_SIZE
                && box.getYsize() <= CONTINUUM2$MAX_VEHICLE_BOX_SIZE
                && box.getZsize() <= CONTINUUM2$MAX_VEHICLE_BOX_SIZE;
    }

    @Unique
    private static double continuum2$clamp(double v) {
        if (!Double.isFinite(v)) {
            return 0.0;
        }
        return Math.max(-CONTINUUM2$MAX_COORDINATE, Math.min(CONTINUUM2$MAX_COORDINATE, v));
    }
}
