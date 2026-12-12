package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.refinedstorage;

import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.refinedmods.refinedstorage.common.support.network.ConnectionSinkImpl", remap = false)
public abstract class ConnectionSinkMixin {
    @Shadow
    @Final
    private GlobalPos source;

    @Inject(method = "tryConnect", at = @At("HEAD"), cancellable = true)
    private void continuum2$checkNetworkEra(GlobalPos target, Class<? extends Block> block, CallbackInfo ci) {
        if (source.dimension().equals(target.dimension())) {
            return;
        }
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null && EraChecks.crossesEras(server.getLevel(source.dimension()), target.dimension())) {
            ci.cancel();
        }
    }
}
