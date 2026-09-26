package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.api.energy.CableTier;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CableTier.class, remap = false)
public abstract class CableTierMixin {
    @Inject(
            method = "<clinit>",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/compat/kubejs/KubeJSProxy;fireCableTiersEvent()V",
                            shift = At.Shift.AFTER),
            require = 1)
    private static void continuum2$addTiers(CallbackInfo ci) {
        ContinuumTiers.addTiers();
    }
}
