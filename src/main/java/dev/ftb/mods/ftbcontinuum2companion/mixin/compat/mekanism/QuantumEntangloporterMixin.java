package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.mekanism;

import dev.ftb.mods.ftbcontinuum2companion.compat.mekanism.EraSpanningFrequency;

import mekanism.common.content.entangloporter.InventoryFrequency;
import mekanism.common.tile.TileEntityQuantumEntangloporter;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TileEntityQuantumEntangloporter.class, remap = false)
public abstract class QuantumEntangloporterMixin {
    @Shadow
    public abstract InventoryFrequency getFreq();

    @Inject(method = "hasFrequency", at = @At("HEAD"), cancellable = true)
    private void continuum2$hideCrossEraFrequency(CallbackInfoReturnable<Boolean> cir) {
        InventoryFrequency frequency = this.getFreq();
        if (frequency instanceof EraSpanningFrequency spanning && spanning.continuum2$spansEras()) {
            cir.setReturnValue(false);
        }
    }
}
