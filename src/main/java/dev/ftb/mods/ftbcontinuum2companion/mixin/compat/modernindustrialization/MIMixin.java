package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.MI;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumMultiblocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MI.class, remap = false)
public abstract class MIMixin {
    @Inject(
            method = "<init>",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/compat/kubejs/KubeJSProxy;fireRegisterMachinesEvent()V",
                            shift = At.Shift.AFTER),
            require = 1)
    private void continuum2$registerMachines(CallbackInfo ci) {
        ContinuumMultiblocks.registerMachines();
    }
}
