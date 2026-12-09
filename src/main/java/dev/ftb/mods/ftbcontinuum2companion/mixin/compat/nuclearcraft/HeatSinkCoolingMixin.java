package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nuclearcraft;

import dev.ftb.mods.ftbcontinuum2companion.compat.nuclearcraft.FissionCooling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "igentuman.nc.api.multiblock.part.HeatSinkDef", remap = false)
public abstract class HeatSinkCoolingMixin {
    @ModifyVariable(method = "heat(D)Ligentuman/nc/api/multiblock/part/HeatSinkDef;", at = @At("HEAD"), argsOnly = true, require = 1)
    private double continuum2$scaleCooling(double heat) {
        return heat * FissionCooling.MULTIPLIER;
    }
}
