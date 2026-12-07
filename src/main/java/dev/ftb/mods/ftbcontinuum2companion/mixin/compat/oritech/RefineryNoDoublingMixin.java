package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.oritech;

import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rearth.oritech.block.entity.processing.RefineryBlockEntity;
import rearth.oritech.init.recipes.OritechRecipe;

@Mixin(value = RefineryBlockEntity.class, remap = false)
public abstract class RefineryNoDoublingMixin {
    @Shadow
    private int moduleCount;

    @Inject(method = "calculateOutputFluids", at = @At("HEAD"), cancellable = true)
    private void continuum2$listedAmountsOnly(OritechRecipe recipe, CallbackInfoReturnable<List<?>> cir) {
        List<?> outputs = recipe.getFluidOutputs();
        int tanks = Math.min(outputs.size(), Math.max(0, moduleCount) + 1);
        cir.setReturnValue(List.copyOf(outputs.subList(0, tanks)));
    }

    @Inject(method = "getItemOutputMultiplier", at = @At("HEAD"), cancellable = true)
    private void continuum2$noItemDoubling(OritechRecipe recipe, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(1);
    }
}
