package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.compat.hephaestustools.ForgeTableRecipes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;

public final class ForgeTableCategory implements IRecipeCategory<ForgeTableRecipes.Recipe> {
    public static final RecipeType<ForgeTableRecipes.Recipe> TYPE =
            RecipeType.create(CompanionRegistries.NAMESPACE, "forge_table", ForgeTableRecipes.Recipe.class);

    private static final int SLOT = 18;
    private static final int PART_COLUMNS = 4;
    private static final int PAD = 1;
    private static final int ARROW_X = PAD + PART_COLUMNS * SLOT + 6;
    private static final int OUTPUT_X = ARROW_X + 30;
    private static final int WIDTH = OUTPUT_X + SLOT;
    private static final int HEIGHT = SLOT + 2 * PAD;

    private final IDrawable icon;

    public ForgeTableCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(ForgeTableRecipes.table());
    }

    @Override
    public RecipeType<ForgeTableRecipes.Recipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.hephaestus_tools.arsenal_table");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ForgeTableRecipes.Recipe recipe, IFocusGroup focuses) {
        for (int i = 0; i < recipe.parts().size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, PAD + 1 + i * SLOT, PAD + 1)
                    .setStandardSlotBackground()
                    .addItemStacks(ForgeTableRecipes.partVariants(recipe.parts().get(i)));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X + 1, PAD + 1)
                .setStandardSlotBackground()
                .addItemStacks(ForgeTableRecipes.toolVariants(recipe.tool()));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ForgeTableRecipes.Recipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(ARROW_X, PAD + 1);
    }
}
