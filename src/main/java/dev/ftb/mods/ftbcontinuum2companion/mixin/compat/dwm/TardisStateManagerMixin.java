package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.dwm;

import dev.ftb.mods.ftbcontinuum2companion.endgame.EdgeOfTime;
import net.drgmes.dwm.common.tardis.TardisStateManager;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TardisStateManager.class, remap = false)
public abstract class TardisStateManagerMixin {
    @Shadow
    public abstract ServerLevel getWorld();

    @Inject(method = "setDestinationDimension", at = @At("HEAD"), cancellable = true, require = 1)
    private void continuum2$refuseEdgeOfTime(ResourceKey<Level> dimension, CallbackInfo ci) {
        if (!EdgeOfTime.LEVEL.equals(dimension)) {
            return;
        }
        ServerLevel interior = getWorld();
        if (interior == null || !EdgeOfTime.isAttuned(interior.getServer(), interior.dimension())) {
            ci.cancel();
        }
    }
}
