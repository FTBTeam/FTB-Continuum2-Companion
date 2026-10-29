package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.travel.DimensionViewDistance;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerListViewDistanceMixin {
    @Shadow
    @Final
    private MinecraftServer server;

    @Inject(method = "setViewDistance", at = @At("TAIL"))
    private void continuum2$keepDimensionViewDistances(int viewDistance, CallbackInfo ci) {
        DimensionViewDistance.apply(server, (PlayerList) (Object) this, false);
    }
}
