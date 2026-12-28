package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

@JeiPlugin
public final class BrushingJeiPlugin implements IModPlugin {
    private static final String FTB_UNEARTHED = "ftbunearthed";

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "brushing");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (!ModList.get().isLoaded(FTB_UNEARTHED)) return;
        registration.addRecipeCategories(
                new BrushingCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!ModList.get().isLoaded(FTB_UNEARTHED)) return;
        registration.addRecipes(BrushingCategory.TYPE, BrushingCategory.recipes());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!ModList.get().isLoaded(FTB_UNEARTHED)) return;
        for (ItemStack brush : BrushingCategory.brushes()) {
            registration.addRecipeCatalyst(brush, BrushingCategory.TYPE);
        }
    }
}
