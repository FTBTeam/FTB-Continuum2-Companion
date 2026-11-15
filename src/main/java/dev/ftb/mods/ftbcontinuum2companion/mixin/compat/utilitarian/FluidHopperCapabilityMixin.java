package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.utilitarian;

import cy.jdkdigital.utilitarian.event.ModEventHandler;
import cy.jdkdigital.utilitarian.module.UtilityBlockModule;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModEventHandler.class, remap = false)
public class FluidHopperCapabilityMixin {
    @Inject(method = "registerBlockEntityCapabilities", at = @At("TAIL"))
    private static void continuum2$fluidHopperTank(RegisterCapabilitiesEvent event, CallbackInfo ci) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                UtilityBlockModule.FLUID_HOPPER_BLOCK_ENTITY.get(),
                (hopper, side) -> hopper.internalTank);
    }
}
