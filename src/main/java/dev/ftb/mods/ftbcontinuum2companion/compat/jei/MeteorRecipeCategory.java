package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbcontinuum2companion.tori.MeteorRecipe;
import dev.ftb.mods.ftbcontinuum2companion.tori.Tori;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

public final class MeteorRecipeCategory implements IRecipeCategory<RecipeHolder<MeteorRecipe>> {
    private static final int WIDTH = 160;
    private static final int HEIGHT = 74;
    private static final int COLUMNS = 6;
    private final IDrawable icon;

    public MeteorRecipeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemLike(Tori.ITEM.get());
    }

    @Override
    public mezz.jei.api.recipe.RecipeType<RecipeHolder<MeteorRecipe>> getRecipeType() {
        return Continuum2JeiPlugin.METEOR_RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.continuum2.meteor");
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
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MeteorRecipe> holder, IFocusGroup focuses) {
        MeteorRecipe recipe = holder.value();
        builder.addSlot(RecipeIngredientRole.CATALYST, 1, 1).addItemStack(new ItemStack(Tori.CHIP.get()));
        builder.addSlot(RecipeIngredientRole.CATALYST, 19, 1).addItemStack(new ItemStack(Tori.ITEM.get()));
        int total = recipe.totalWeight();
        for (int i = 0; i < recipe.composition().size(); i++) {
            MeteorRecipe.Part part = recipe.composition().get(i);
            String share = String.format("%.1f", part.weight() * 100.0 / total);
            builder.addSlot(RecipeIngredientRole.OUTPUT, 1 + (i % COLUMNS) * 18, 40 + (i / COLUMNS) * 18)
                    .addItemStack(new ItemStack(part.block()))
                    .addRichTooltipCallback(
                            (view, tooltip) -> tooltip.add(Component.translatable("jei.continuum2.meteor.share", share)
                                    .withStyle(ChatFormatting.GOLD)));
        }
        recipe.core().ifPresent(core -> {
            int i = recipe.composition().size();
            builder.addSlot(RecipeIngredientRole.OUTPUT, 1 + (i % COLUMNS) * 18, 40 + (i / COLUMNS) * 18)
                    .addItemStack(new ItemStack(core))
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                            Component.translatable("jei.continuum2.meteor.core").withStyle(ChatFormatting.GOLD)));
        });
    }

    @Override
    public void draw(
            RecipeHolder<MeteorRecipe> holder,
            IRecipeSlotsView slots,
            GuiGraphics graphics,
            double mouseX,
            double mouseY) {
        MeteorRecipe recipe = holder.value();
        var font = Minecraft.getInstance().font;
        graphics.drawString(font, recipe.name(), 40, 1, 0xFF404040, false);
        graphics.drawString(
                font,
                Component.translatable("continuum2.tori.cost", Tori.tierName(recipe.eu()), recipe.eu()),
                40,
                11,
                0xFF404040,
                false);
        graphics.drawString(
                font,
                Component.translatable(
                        "jei.continuum2.meteor.detail",
                        recipe.chronons(),
                        String.format("%.1f", recipe.duration() / 20.0),
                        recipe.radius()),
                1,
                24,
                0xFF404040,
                false);
    }
}
