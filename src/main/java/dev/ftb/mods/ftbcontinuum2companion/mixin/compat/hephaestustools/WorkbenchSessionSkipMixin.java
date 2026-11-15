package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.hephaestustools;

import com.titammods.hephaestus_tools.client.workbench.WorkbenchSession;
import com.titammods.hephaestus_tools.config.HephaestusConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WorkbenchSession.class, remap = false)
public class WorkbenchSessionSkipMixin {
    @Unique
    private static final double CONTINUUM2$CUT_SECONDS = 0.01;

    @Inject(
            method = {"enterSeconds", "exitSeconds"},
            at = @At("HEAD"),
            cancellable = true)
    private static void continuum2$skipTransition(CallbackInfoReturnable<Double> cir) {
        if (HephaestusConfig.skipCinematics()) {
            cir.setReturnValue(CONTINUUM2$CUT_SECONDS);
        }
    }
}
