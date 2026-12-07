package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.MIFluids;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumFluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MIFluids.class, remap = false)
public abstract class MIFluidsMixin {
    @Inject(
            method = "<clinit>",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/compat/kubejs/KubeJSProxy;fireRegisterFluidsEvent()V",
                            shift = At.Shift.AFTER),
            require = 1)
    private static void continuum2$registerFluids(CallbackInfo ci) {
        ContinuumFluids.register();
    }
}
