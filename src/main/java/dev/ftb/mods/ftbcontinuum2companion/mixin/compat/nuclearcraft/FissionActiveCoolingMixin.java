package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nuclearcraft;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.ftb.mods.ftbcontinuum2companion.compat.nuclearcraft.FissionCooling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "igentuman.nc.multiblock.fission.FissionReactorLogic", remap = false)
public abstract class FissionActiveCoolingMixin {
    @ModifyReturnValue(method = "applyActiveCooling", at = @At("RETURN"), require = 1)
    private double continuum2$scaleActiveCooling(double cooling) {
        return cooling * FissionCooling.MULTIPLIER;
    }
}
