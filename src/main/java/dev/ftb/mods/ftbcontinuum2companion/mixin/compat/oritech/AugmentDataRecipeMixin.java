package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.oritech;

import dev.ftb.mods.ftbcontinuum2companion.augment.ContinuumAugment;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rearth.oritech.block.entity.augmenter.api.Augment;
import rearth.oritech.init.recipes.AugmentDataRecipe;

@Mixin(value = AugmentDataRecipe.class, remap = false)
public abstract class AugmentDataRecipeMixin {
    @Inject(method = "createAugment", at = @At("HEAD"), cancellable = true)
    private void continuum2$createCustomAugment(ResourceLocation recipeId, CallbackInfoReturnable<Augment> cir) {
        AugmentDataRecipe self = (AugmentDataRecipe) (Object) this;
        AugmentDataRecipe.CustomAugmentDefinition definition = self.getCustomAugmentDefinition();
        if (definition == null) {
            return;
        }
        ContinuumAugment.Type type = ContinuumAugment.Type.byId(definition.customAugmentId());
        if (type != null) {
            cir.setReturnValue(new ContinuumAugment(recipeId, self.isToggleable(), type));
        }
    }
}
