package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.init.MultiblockHatches;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MultiblockHatches.class, remap = false)
public abstract class MultiblockHatchesMixin {
    @Inject(
            method = "init",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/compat/kubejs/KubeJSProxy;fireRegisterHatchesEvent()V",
                            shift = At.Shift.AFTER),
            require = 1)
    private static void continuum2$addHatches(CallbackInfo ci) {
        ContinuumTiers.addHatches();
    }
}
