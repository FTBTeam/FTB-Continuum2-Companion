package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modularrouters;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.compiled.CompiledModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CompiledModule.class, remap = false)
public abstract class CompiledModuleMixin {
    @Inject(method = "isTargetValid", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockCrossEraTarget(
            ModularRouterBlockEntity router, ModuleTarget target, CallbackInfoReturnable<Boolean> cir) {
        if (router != null
                && target != null
                && EraChecks.gateBlocked(
                        CompanionConfig.modularRoutersEraGate(), router.getLevel(), target.gPos.dimension())) {
            cir.setReturnValue(false);
        }
    }
}
