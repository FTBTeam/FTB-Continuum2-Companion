package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.init.SingleBlockSpecialMachines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = SingleBlockSpecialMachines.class, remap = false)
public abstract class HvGeneratorOutputMixin {
    @ModifyConstant(method = "init", constant = @Constant(intValue = 512), require = 1)
    private static int continuum2$hvSteamTurbineOutput(int eu) {
        return 1024;
    }

    @ModifyConstant(method = "lambda$init$6", constant = @Constant(longValue = 1024L), require = 1)
    private static long continuum2$hvDieselGeneratorOutput(long eu) {
        return 2048L;
    }
}
