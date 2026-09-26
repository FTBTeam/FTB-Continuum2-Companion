package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitRecipe;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitRegistries;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class Continuum2JeiPlugin implements IModPlugin {
    public static final RecipeType<RecipeHolder<FirepitRecipe>> FIREPIT_RECIPE_TYPE =
            RecipeType.createRecipeHolderType(ResourceLocation.fromNamespaceAndPath("continuum2", "firepit"));

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("continuum2", "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new FirepitRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            throw new IllegalStateException("Cannot register FirepitRecipe JEI entries without a loaded client level");
        }
        List<RecipeHolder<FirepitRecipe>> recipes =
                minecraft.level.getRecipeManager().getAllRecipesFor(FirepitRegistries.FIREPIT_RECIPE_TYPE.get());
        registration.addRecipes(FIREPIT_RECIPE_TYPE, recipes);
        registration.addItemStackInfo(
                FirepitRegistries.FIREPIT_ITEM.get().getDefaultInstance(),
                Component.translatable("jei.continuum2.firepit.info.intro"),
                Component.translatable("jei.continuum2.firepit.info.duration", CompanionConfig.firepitBaseDuration()),
                Component.translatable(
                        "jei.continuum2.firepit.info.multiplier", CompanionConfig.firepitAdditionalBlockTime()),
                Component.translatable("jei.continuum2.firepit.info.sizes"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(FirepitRegistries.FIREPIT_ITEM.get().getDefaultInstance(), FIREPIT_RECIPE_TYPE);
    }
}
