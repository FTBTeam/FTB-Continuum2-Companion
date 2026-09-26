package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumMultiblocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MIMachineRecipeTypes.class, remap = false)
public abstract class MIMachineRecipeTypesMixin {
    @Inject(
            method = "<clinit>",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/compat/kubejs/KubeJSProxy;fireRegisterRecipeTypesEvent()V",
                            shift = At.Shift.AFTER),
            require = 1)
    private static void continuum2$registerRecipeTypes(CallbackInfo ci) {
        ContinuumMultiblocks.registerRecipeTypes();
    }
}
