package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.xaeroworldmap;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "xaero.map.teleport.MapTeleporter", remap = false)
public abstract class MapTeleporterMixin {
    @Redirect(
            method = "teleport",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;canHurtPlayer()Z",
                            remap = false),
            remap = false,
            require = 0)
    private boolean continuum2$skipMapConnectionCheck(MultiPlayerGameMode gameMode) {
        return false;
    }
}
