package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.hnn.DataCenterCategory;
import dev.ftb.mods.ftbcontinuum2companion.compat.hnn.DataCenterRecipe;
import dev.ftb.mods.ftbcontinuum2companion.drone.DroneRecipes;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitRecipe;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitRegistries;
import dev.ftb.mods.ftbcontinuum2companion.tori.MeteorRecipe;
import dev.ftb.mods.ftbcontinuum2companion.tori.Tori;

import dev.shadowsoffire.hostilenetworks.Hostile;
import dev.shadowsoffire.hostilenetworks.data.DataModel;
import dev.shadowsoffire.hostilenetworks.data.DataModelRegistry;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class Continuum2JeiPlugin implements IModPlugin {
    public static final RecipeType<RecipeHolder<FirepitRecipe>> FIREPIT_RECIPE_TYPE =
            RecipeType.createRecipeHolderType(ResourceLocation.fromNamespaceAndPath("continuum2", "firepit"));
    public static final RecipeType<RecipeHolder<MeteorRecipe>> METEOR_RECIPE_TYPE =
            RecipeType.createRecipeHolderType(ResourceLocation.fromNamespaceAndPath("continuum2", "meteor"));

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("continuum2", "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new FirepitRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new MeteorRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new DataCenterCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<DataCenterRecipe> dataCenterRecipes = new ArrayList<>();
        for (ResourceLocation key : DataModelRegistry.INSTANCE.getKeys()) {
            DataModel dm = DataModelRegistry.INSTANCE.getValue(key);
            for (int i = 0; i < dm.fabDrops().size(); i++) {
                dataCenterRecipes.add(new DataCenterRecipe(dm, i));
            }
        }
        registration.addRecipes(DataCenterCategory.TYPE, dataCenterRecipes);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            throw new IllegalStateException("Cannot register FirepitRecipe JEI entries without a loaded client level");
        }
        List<RecipeHolder<FirepitRecipe>> recipes =
                minecraft.level.getRecipeManager().getAllRecipesFor(FirepitRegistries.FIREPIT_RECIPE_TYPE.get());
        registration.addRecipes(FIREPIT_RECIPE_TYPE, recipes);
        registration.addRecipes(METEOR_RECIPE_TYPE, Tori.meteors(minecraft.level.getRecipeManager()));
        registration.addRecipes(RecipeTypes.CRAFTING, DroneRecipes.displayRecipes());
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
        registration.addRecipeCatalyst(Tori.ITEM.get().getDefaultInstance(), METEOR_RECIPE_TYPE);
        registration.addRecipeCatalyst(Tori.CHIP.get().getDefaultInstance(), METEOR_RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(Hostile.Blocks.DATA_CENTER.value()), DataCenterCategory.TYPE);
    }
}
