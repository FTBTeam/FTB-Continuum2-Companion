package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.authlib.GameProfile;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMountTeleportMixin extends Player {
    protected ServerPlayerMountTeleportMixin(Level level, BlockPos pos, float yRot, GameProfile profile) {
        super(level, pos, yRot, profile);
    }

    @WrapMethod(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V")
    private void continuum2$bringMount(
            ServerLevel level, double x, double y, double z, float yRot, float xRot, Operation<Void> original) {
        Entity mount = continuum2$mountFor(level);
        original.call(level, x, y, z, yRot, xRot);
        continuum2$remount(mount);
    }

    @WrapMethod(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z")
    private boolean continuum2$bringMountRelative(
            ServerLevel level,
            double x,
            double y,
            double z,
            Set<RelativeMovement> relatives,
            float yRot,
            float xRot,
            Operation<Boolean> original) {
        Entity mount = continuum2$mountFor(level);
        boolean moved = original.call(level, x, y, z, relatives, yRot, xRot);
        if (moved) {
            continuum2$remount(mount);
        }
        return moved;
    }

    @Unique
    @Nullable
    private Entity continuum2$mountFor(ServerLevel destination) {
        if (!CompanionConfig.mountsFollowTeleports() || destination != level()) {
            return null;
        }
        Entity vehicle = getVehicle();
        if (!(vehicle instanceof LivingEntity)
                || vehicle.isPassenger()
                || vehicle.getPassengers().size() != 1
                || !vehicle.isAlive()) {
            return null;
        }
        return vehicle;
    }

    @Unique
    private void continuum2$remount(@Nullable Entity mount) {
        if (mount == null || !mount.isAlive() || isPassenger() || mount.level() != level()) {
            return;
        }
        Vec3 target = position();
        AABB box = mount.getBoundingBox().move(target.subtract(mount.position()));
        if (!mount.level().noCollision(mount, box)) {
            return;
        }
        mount.moveTo(target.x, target.y, target.z, getYRot(), mount.getXRot());
        mount.setDeltaMovement(Vec3.ZERO);
        mount.resetFallDistance();
        if (mount instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        startRiding(mount, true);
    }
}
