package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.utilitarian;

import cy.jdkdigital.utilitarian.event.ModEventHandler;
import cy.jdkdigital.utilitarian.module.UtilityBlockModule;
import java.lang.reflect.Field;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModEventHandler.class, remap = false)
public class FluidHopperCapabilityMixin {
    @Unique
    private static Field continuum2$tankField;

    @Inject(method = "registerBlockEntityCapabilities", at = @At("TAIL"))
    private static void continuum2$fluidHopperTank(RegisterCapabilitiesEvent event, CallbackInfo ci) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                UtilityBlockModule.FLUID_HOPPER_BLOCK_ENTITY.get(),
                (hopper, side) -> continuum2$tank(hopper));
    }

    @Unique
    private static IFluidHandler continuum2$tank(Object hopper) {
        try {
            if (continuum2$tankField == null) {
                continuum2$tankField = hopper.getClass().getField("internalTank");
            }
            return continuum2$tankField.get(hopper) instanceof IFluidHandler handler ? handler : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
