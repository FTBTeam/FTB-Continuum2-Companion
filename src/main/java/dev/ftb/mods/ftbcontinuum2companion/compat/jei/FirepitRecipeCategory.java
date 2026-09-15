package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitRecipe;
import dev.ftb.mods.ftbcontinuum2companion.firepit.FirepitRegistries;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

public final class FirepitRecipeCategory implements IRecipeCategory<RecipeHolder<FirepitRecipe>> {
    private static final int WIDTH = 120;
    private static final int HEIGHT = 45;
    private final IDrawable icon;

    public FirepitRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(FirepitRegistries.FIREPIT_ITEM.get());
    }

    @Override
    public mezz.jei.api.recipe.RecipeType<RecipeHolder<FirepitRecipe>> getRecipeType() {
        return Continuum2JeiPlugin.FIREPIT_RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.continuum2.firepit");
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
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<FirepitRecipe> holder, IFocusGroup focuses) {
        FirepitRecipe recipe = holder.value();
        builder.addSlot(RecipeIngredientRole.INPUT, 20, 15).addIngredients(recipe.ingredient());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 84, 15).addItemStack(recipe.result());
    }

    @Override
    public void draw(RecipeHolder<FirepitRecipe> holder, mezz.jei.api.gui.ingredient.IRecipeSlotsView slots,
                     GuiGraphics graphics, double mouseX, double mouseY) {
    }
}
