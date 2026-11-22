package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.components.CrafterComponent;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.ftbquests.MachineFluidQuestCredit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CrafterComponent.class, remap = false)
public abstract class CrafterFluidQuestMixin {
    @Shadow
    @Final
    private CrafterComponent.Behavior behavior;

    @WrapOperation(
            method = "tickRecipe",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/machines/components/CrafterComponent;putFluidOutputs(Laztech/modern_industrialization/machines/recipe/MachineRecipe;ZZ)Z"),
            require = 1)
    private boolean continuum2$creditFluidTasks(
            CrafterComponent crafter,
            MachineRecipe recipe,
            boolean simulate,
            boolean toggleLock,
            Operation<Boolean> original) {
        boolean result = original.call(crafter, recipe, simulate, toggleLock);
        if (!simulate && !recipe.fluidOutputs.isEmpty()) {
            MachineFluidQuestCredit.credit(behavior.getCrafterWorld(), behavior.getOwnerUuid(), recipe.fluidOutputs);
        }
        return result;
    }
}
