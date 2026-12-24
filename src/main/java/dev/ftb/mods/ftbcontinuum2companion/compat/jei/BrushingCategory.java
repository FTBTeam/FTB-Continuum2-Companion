package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbunearthed.crafting.IHideableRecipe;
import dev.ftb.mods.ftbunearthed.crafting.ItemWithChance;
import dev.ftb.mods.ftbunearthed.crafting.recipe.UneartherRecipe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

public final class BrushingCategory implements IRecipeCategory<UneartherRecipe> {
    public static final RecipeType<UneartherRecipe> TYPE =
            RecipeType.create("continuum2", "brushing", UneartherRecipe.class);

    private static final ResourceLocation ICON_ITEM =
            ResourceLocation.fromNamespaceAndPath("ftbunearthed", "crude_brush");
    private static final int SLOT = 18;
    private static final int PAD = 1;
    private static final int COLUMNS = 5;
    private static final int ROWS = 2;
    private static final int BRUSH_X = PAD;
    private static final int BLOCK_X = BRUSH_X + SLOT + 4;
    private static final int ARROW_X = BLOCK_X + SLOT + 4;
    private static final int OUTPUT_X = ARROW_X + 28;
    private static final int WIDTH = OUTPUT_X + COLUMNS * SLOT + PAD;
    private static final int HEIGHT = ROWS * SLOT + PAD * 2;
    private static final int MIDDLE_Y = (HEIGHT - SLOT) / 2;
    private static final float LABEL_SCALE = 0.5F;

    private final IDrawable icon;
    private final Map<UneartherRecipe, List<Find>> finds = new IdentityHashMap<>();

    public BrushingCategory(IGuiHelper guiHelper) {
        Item brush = BuiltInRegistries.ITEM.get(ICON_ITEM);
        this.icon = guiHelper.createDrawableItemLike(brush == Items.AIR ? Items.BRUSH : brush);
    }

    public static List<UneartherRecipe> recipes() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return List.of();
        }
        List<RecipeHolder<?>> holders =
                new ArrayList<>(minecraft.level.getRecipeManager().getRecipes());
        holders.sort(Comparator.comparing(holder -> holder.id().toString()));
        List<UneartherRecipe> recipes = new ArrayList<>();
        for (RecipeHolder<?> holder : holders) {
            if (holder.value() instanceof UneartherRecipe recipe
                    && IHideableRecipe.shouldShow(recipe)
                    && !recipe.getInputsForDisplay().isEmpty()) {
                recipes.add(recipe);
            }
        }
        return recipes;
    }

    public static List<ItemStack> brushes() {
        Set<Item> items = new LinkedHashSet<>();
        for (UneartherRecipe recipe : recipes()) {
            for (ItemStack stack : recipe.getToolItem().getItems()) {
                items.add(stack.getItem());
            }
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (Item item : items) {
            stacks.add(new ItemStack(item));
        }
        return stacks;
    }

    @Override
    public RecipeType<UneartherRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.continuum2.brushing");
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
    public void setRecipe(IRecipeLayoutBuilder builder, UneartherRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, BRUSH_X + 1, MIDDLE_Y + 1)
                .setStandardSlotBackground()
                .addIngredients(recipe.getToolItem())
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.continuum2.brushing.brush").withStyle(ChatFormatting.GRAY)));
        IRecipeSlotBuilder input = builder.addSlot(RecipeIngredientRole.INPUT, BLOCK_X + 1, MIDDLE_Y + 1)
                .setStandardSlotBackground();
        recipe.getInputsForDisplay()
                .forEach(
                        shown -> shown.ifLeft(input::addItemStack).ifRight(fluid -> input.addFluidStack(fluid, 1000L)));
        List<Find> found = finds(recipe);
        for (int i = 0; i < found.size(); i++) {
            Find find = found.get(i);
            Component chance = find.stacks().size() > 1
                    ? Component.translatable(
                            "jei.continuum2.brushing.chance_each",
                            percent(find.chance()),
                            find.stacks().size())
                    : Component.translatable("jei.continuum2.brushing.chance", percent(find.chance()));
            builder.addSlot(RecipeIngredientRole.OUTPUT, slotX(i) + 1, slotY(i, found.size()) + 1)
                    .setStandardSlotBackground()
                    .addItemStacks(find.stacks())
                    .addRichTooltipCallback(
                            (view, tooltip) -> tooltip.add(chance.copy().withStyle(ChatFormatting.GOLD)));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, UneartherRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(ARROW_X, MIDDLE_Y + 1);
    }

    @Override
    public void draw(
            UneartherRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        List<Find> found = finds(recipe);
        for (int i = 0; i < found.size(); i++) {
            graphics.pose().pushPose();
            graphics.pose().translate(slotX(i) + 1, slotY(i, found.size()) + 1, 300.0F);
            graphics.pose().scale(LABEL_SCALE, LABEL_SCALE, 1.0F);
            graphics.drawString(font, percent(found.get(i).chance()), 0, 0, 0xFFFFFF55);
            graphics.pose().popPose();
        }
    }

    private List<Find> finds(UneartherRecipe recipe) {
        return finds.computeIfAbsent(recipe, BrushingCategory::group);
    }

    private static List<Find> group(UneartherRecipe recipe) {
        List<Find> found = new ArrayList<>();
        for (ItemWithChance output : recipe.getOutputs()) {
            Find match = null;
            for (Find find : found) {
                ItemStack first = find.stacks().get(0);
                if (find.chance() == output.chance()
                        && first.getCount() == output.item().getCount()
                        && ItemStack.isSameItem(first, output.item())) {
                    match = find;
                    break;
                }
            }
            if (match == null) {
                match = new Find(new ArrayList<>(), output.chance());
                found.add(match);
            }
            match.stacks().add(output.item());
        }
        return found;
    }

    private static int slotX(int index) {
        return OUTPUT_X + index % COLUMNS * SLOT;
    }

    private static int slotY(int index, int count) {
        int rows = Math.min(ROWS, (count + COLUMNS - 1) / COLUMNS);
        return PAD + (ROWS - rows) * SLOT / 2 + index / COLUMNS * SLOT;
    }

    private static String percent(double chance) {
        double percent = chance * 100.0;
        if (percent >= 10.0 || Math.abs(percent - Math.rint(percent)) < 0.05) {
            return String.format("%d%%", Math.round(percent));
        }
        return String.format("%.1f%%", percent);
    }

    private record Find(List<ItemStack> stacks, double chance) {}
}
