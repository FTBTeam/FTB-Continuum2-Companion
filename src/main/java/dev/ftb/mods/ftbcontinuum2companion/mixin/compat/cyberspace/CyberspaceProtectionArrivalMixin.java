package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cyberspace;

import dev.ftb.mods.ftbcontinuum2companion.compat.cyberspace.CyberspaceArrivalGrace;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "cyberspace.CyberspaceProtection", remap = false)
public abstract class CyberspaceProtectionArrivalMixin {
    @Inject(method = "onPlayerTick", at = @At("HEAD"), cancellable = true)
    private static void continuum2$waitForArrival(PlayerTickEvent.Post event, CallbackInfo ci) {
        if (event.getEntity() instanceof ServerPlayer player && CyberspaceArrivalGrace.inGrace(player)) {
            ci.cancel();
        }
    }
}
