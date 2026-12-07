package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import appeng.blockentity.qnb.QuantumBridgeBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = QuantumBridgeBlockEntity.class, remap = false)
public abstract class QuantumBridgeUpkeepMixin {
    @ModifyConstant(method = "<init>", constant = @Constant(doubleValue = 22.0))
    private double continuum2$upkeep(double original) {
        return 64.0 / 9.0;
    }
}
