package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.components.FluidItemConsumerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = FluidItemConsumerComponent.class, remap = false)
public interface FluidItemConsumerAccessor {
    @Accessor("euMultiplier")
    double continuum2$euMultiplier();
}
