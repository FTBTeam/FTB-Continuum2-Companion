package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.materials.MIMaterials;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumMaterials;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MIMaterials.class, remap = false)
public abstract class MIMaterialsMixin {
    @Inject(
            method = "<clinit>",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/compat/kubejs/KubeJSProxy;fireAddMaterialsEvent()V",
                            shift = At.Shift.AFTER),
            require = 1)
    private static void continuum2$addMaterials(CallbackInfo ci) {
        ContinuumMaterials.addMaterials();
    }
}
