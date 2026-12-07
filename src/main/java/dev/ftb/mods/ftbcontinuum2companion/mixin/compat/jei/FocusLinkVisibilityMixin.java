package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.jei;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Set;
import java.util.function.Predicate;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.runtime.IIngredientManager;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "mezz.jei.library.ingredients.RecipeIngredientSupplier$FocusLink", remap = false)
public class FocusLinkVisibilityMixin {
    @WrapMethod(
            method =
                    "getVisibleIngredientIndexes(Lmezz/jei/api/recipe/IFocusGroup;Lmezz/jei/api/runtime/IIngredientManager;Ljava/util/function/Predicate;)Ljava/util/Set;")
    private Set<Integer> continuum2$showHiddenLinkedVariants(
            IFocusGroup focuses,
            IIngredientManager ingredientManager,
            Predicate<ITypedIngredient<?>> isVisible,
            Operation<Set<Integer>> original) {
        Set<Integer> visible = original.call(focuses, ingredientManager, isVisible);
        if (visible != null) {
            return visible;
        }
        Predicate<ITypedIngredient<?>> everything = ingredient -> true;
        return original.call(focuses, ingredientManager, everything);
    }
}
