package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.recipe.CuttingMachineRecipeType;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.machines.recipe.MachineRecipeType;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CuttingMachineRecipeType.class, remap = false)
public abstract class CuttingMachineStonecuttingMixin {
    @Unique
    private static final TagKey<Item> CONTINUUM2$SKIPPED_INPUTS = TagKey.create(
            Registries.ITEM, ResourceLocation.fromNamespaceAndPath("ftb", "cutting_machine_skips_stonecutting"));

    @Unique
    private static final TagKey<Item> CONTINUUM2$SKIPPED_OUTPUTS = TagKey.create(
            Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("ftb", "cutting_machine_skips_stonecutting_outputs"));

    @WrapOperation(
            method = "fillRecipeList",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/machines/recipe/RecipeConversions;ofStonecutting(Lnet/minecraft/world/item/crafting/RecipeHolder;Laztech/modern_industrialization/machines/recipe/MachineRecipeType;Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/crafting/RecipeHolder;"),
            require = 1)
    private RecipeHolder<MachineRecipe> continuum2$skipTaggedInputs(
            RecipeHolder<StonecutterRecipe> recipe,
            MachineRecipeType type,
            RegistryAccess registries,
            Operation<RecipeHolder<MachineRecipe>> original) {
        if (recipe.value().getResultItem(registries).is(CONTINUUM2$SKIPPED_OUTPUTS)) {
            return null;
        }
        for (Ingredient ingredient : recipe.value().getIngredients()) {
            for (ItemStack stack : ingredient.getItems()) {
                if (stack.is(CONTINUUM2$SKIPPED_INPUTS)) {
                    return null;
                }
            }
        }
        return original.call(recipe, type, registries);
    }
}
