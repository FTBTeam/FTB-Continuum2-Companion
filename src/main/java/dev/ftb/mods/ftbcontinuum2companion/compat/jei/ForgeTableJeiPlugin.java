package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.compat.hephaestustools.ForgeTableRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

@JeiPlugin
public final class ForgeTableJeiPlugin implements IModPlugin {
    private static final String HEPHAESTUS_TOOLS = "hephaestus_tools";

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "forge_table");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (!ModList.get().isLoaded(HEPHAESTUS_TOOLS)) return;
        registration.addRecipeCategories(
                new ForgeTableCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!ModList.get().isLoaded(HEPHAESTUS_TOOLS)) return;
        registration.addRecipes(ForgeTableCategory.TYPE, ForgeTableRecipes.all());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!ModList.get().isLoaded(HEPHAESTUS_TOOLS)) return;
        registration.addRecipeCatalyst(ForgeTableRecipes.table(), ForgeTableCategory.TYPE);
    }
}
