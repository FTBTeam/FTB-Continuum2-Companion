package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nuclearcraft;

import dev.ftb.mods.ftbcontinuum2companion.compat.nuclearcraft.ProcessorEnergyGate;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "igentuman.nc.recipe.RecipeInfo", remap = false)
public abstract class RecipeInfoEnergyGateMixin {
    @Inject(
            method = "tryStartRecipe(Lnet/minecraft/world/item/crafting/Recipe;I)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 1)
    private void continuum2$waitForEnergy(Recipe<?> recipe, int parallel, CallbackInfoReturnable<Boolean> cir) {
        if (!ProcessorEnergyGate.canStart(this, recipe)) {
            cir.setReturnValue(false);
        }
    }
}
