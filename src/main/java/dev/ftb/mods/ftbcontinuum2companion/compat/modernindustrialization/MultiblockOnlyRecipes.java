package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.compat.rei.machines.MachineCategoryParams;
import aztech.modern_industrialization.compat.rei.machines.ReiMachineRecipes;
import aztech.modern_industrialization.compat.rei.machines.SteamMode;
import aztech.modern_industrialization.inventory.SlotPositions;
import aztech.modern_industrialization.machines.guicomponents.ProgressBar;
import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.machines.recipe.MachineRecipeType;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.LoadingModList;

public final class MultiblockOnlyRecipes {
    private static final String MI_TWEAKS = "mi_tweaks";

    private MultiblockOnlyRecipes() {}

    public static void register() {
        if (LoadingModList.get().getModFileById(MI_TWEAKS) == null) {
            return;
        }
        split(
                "Industrial Mixing Machine",
                "industrial_mixing_machine",
                MIMachineRecipeTypes.MIXER,
                ResourceLocation.fromNamespaceAndPath(MI_TWEAKS, "industrial_mixing_machine"),
                List.of("bronze_mixer", "steel_mixer", "electric_mixer"),
                new ProgressBar.Params(103, 33, "arrow"),
                new SlotPositions.Builder().addSlots(42, 27, 3, 2).build(),
                new SlotPositions.Builder().addSlots(129, 27, 1, 2).build(),
                new SlotPositions.Builder().addSlots(22, 27, 1, 2).build(),
                new SlotPositions.Builder().addSlots(149, 27, 1, 2).build());
    }

    private static void split(
            String english,
            String id,
            MachineRecipeType type,
            ResourceLocation multiblock,
            List<String> singleBlockCategories,
            ProgressBar.Params progressBar,
            SlotPositions itemInputs,
            SlotPositions itemOutputs,
            SlotPositions fluidInputs,
            SlotPositions fluidOutputs) {
        Predicate<MachineRecipe> fitsSingleBlock = null;
        for (String name : singleBlockCategories) {
            ResourceLocation key = MI.id(name);
            MachineCategoryParams stock = ReiMachineRecipes.categories.get(key);
            if (stock == null) {
                continue;
            }
            Predicate<MachineRecipe> fits = recipe -> fits(recipe, stock);
            fitsSingleBlock = fits;
            MachineCategoryParams narrowed = new MachineCategoryParams(
                    stock.englishName,
                    stock.category,
                    stock.itemInputs,
                    stock.itemOutputs,
                    stock.fluidInputs,
                    stock.fluidOutputs,
                    stock.progressBarParams,
                    stock.recipeType,
                    stock.recipePredicate == null ? fits : stock.recipePredicate.and(fits),
                    stock.isMultiblock,
                    stock.steamMode);
            narrowed.workstations.addAll(stock.workstations);
            ReiMachineRecipes.categories.put(key, narrowed);
        }
        if (fitsSingleBlock == null) {
            return;
        }
        ResourceLocation category = MI.id(id);
        ReiMachineRecipes.registerCategory(
                category,
                new MachineCategoryParams(
                        english,
                        category,
                        itemInputs,
                        itemOutputs,
                        fluidInputs,
                        fluidOutputs,
                        progressBar,
                        type,
                        fitsSingleBlock.negate(),
                        true,
                        SteamMode.ELECTRIC_ONLY));
        ReiMachineRecipes.registerWorkstation(category, multiblock);
        ReiMachineRecipes.registerRecipeCategoryForMachine(
                multiblock, category, ReiMachineRecipes.MachineScreenPredicate.MULTIBLOCK);
    }

    private static boolean fits(MachineRecipe recipe, MachineCategoryParams slots) {
        return recipe.itemInputs.size() <= slots.itemInputs.size()
                && recipe.itemOutputs.size() <= slots.itemOutputs.size()
                && recipe.fluidInputs.size() <= slots.fluidInputs.size()
                && recipe.fluidOutputs.size() <= slots.fluidOutputs.size();
    }
}
