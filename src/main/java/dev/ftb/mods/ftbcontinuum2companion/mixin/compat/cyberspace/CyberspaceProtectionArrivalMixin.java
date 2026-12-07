package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cyberspace.CyberspaceRegions;
import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.CyberspaceArrivalGrace;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "cyberspace.CyberspaceProtection", remap = false)
public abstract class CyberspaceProtectionArrivalMixin {
    @Unique
    private static final double OTHER_SPACE_DISTANCE = 64.0;

    @Inject(method = "onPlayerTick", at = @At("HEAD"), cancellable = true)
    private static void continuum2$waitForArrival(PlayerTickEvent.Post event, CallbackInfo ci) {
        if (event.getEntity() instanceof ServerPlayer player && CyberspaceArrivalGrace.inGrace(player)) {
            ci.cancel();
        }
    }

    @WrapOperation(
            method = "onPlayerTick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/level/ServerPlayer;teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V"))
    private static void continuum2$arriveAtTheEntry(
            ServerPlayer player,
            ServerLevel level,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            Operation<Void> original) {
        boolean fromAnotherSpace = Math.abs(x - player.getX()) > OTHER_SPACE_DISTANCE
                || Math.abs(z - player.getZ()) > OTHER_SPACE_DISTANCE;
        int slot = fromAnotherSpace ? CyberspaceRegions.slotAt(x, z) : -1;
        if (slot < 0) {
            original.call(player, level, x, y, z, yaw, pitch);
            return;
        }
        CyberspaceRegions.Region region = CyberspaceRegions.fromSlot(slot);
        original.call(player, level, region.entryX(), (double) CyberspaceRegions.ENTRY_Y, region.entryZ(), yaw, pitch);
    }
}
