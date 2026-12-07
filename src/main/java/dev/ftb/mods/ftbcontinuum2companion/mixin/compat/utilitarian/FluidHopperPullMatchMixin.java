package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.utilitarian;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cy.jdkdigital.utilitarian.common.block.entity.FluidHopperBlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FluidHopperBlockEntity.class, remap = false)
public class FluidHopperPullMatchMixin {
    @WrapOperation(
            method = "lambda$tick$1",
            at = @At(value = "INVOKE", target = "Ljava/lang/Object;equals(Ljava/lang/Object;)Z"))
    private static boolean continuum2$sameFluid(Object stack, Object other, Operation<Boolean> original) {
        if (stack instanceof FluidStack a && other instanceof FluidStack b) {
            return FluidStack.isSameFluidSameComponents(a, b);
        }
        return original.call(stack, other);
    }
}
