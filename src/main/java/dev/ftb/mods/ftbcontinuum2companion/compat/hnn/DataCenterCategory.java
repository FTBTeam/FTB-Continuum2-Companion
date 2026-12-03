package dev.ftb.mods.ftbcontinuum2companion.compat.hnn;

import dev.ftb.mods.ftbcontinuum2companion.FTBContinuum2Companion;
import dev.shadowsoffire.hostilenetworks.Hostile;
import dev.shadowsoffire.hostilenetworks.HostileNetworks;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

// Adds a custom recipe category for Hostile Neural Networks Data Center, this is a requested feature found below and
// will be removed if HNN implements there own version
// https://github.com/Shadows-of-Fire/Hostile-Neural-Networks/issues/148

public class DataCenterCategory implements IRecipeCategory<DataCenterRecipe> {

    public static final RecipeType<DataCenterRecipe> TYPE =
            RecipeType.create(FTBContinuum2Companion.MOD_ID, "data_center", DataCenterRecipe.class);
    public static final ResourceLocation TEXTURES = HostileNetworks.loc("textures/jei/loot_fabricator.png");
    private static final int WIDTH = 103;
    private static final int HEIGHT = 30;

    private final IDrawable background;
    private final IDrawable icon;
    private final Component name;

    private int ticks = 0;
    private long lastTickTime = 0;

    public DataCenterCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createDrawable(TEXTURES, 0, 0, WIDTH, HEIGHT);
        this.icon =
                guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(Hostile.Items.DATA_CENTER));
        this.name = Component.translatable(Hostile.Blocks.DATA_CENTER.value().getDescriptionId());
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
        return this.icon;
    }

    @Override
    public Component getTitle() {
        return this.name;
    }

    @Override
    public RecipeType<DataCenterRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, DataCenterRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 9, 7).addItemStack(recipe.input);
        builder.addSlot(RecipeIngredientRole.OUTPUT, 79, 7).addItemStack(recipe.output);
    }

    @Override
    public void draw(
            DataCenterRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics gfx, double mouseX, double mouseY) {
        this.background.draw(gfx);
        Minecraft mc = Minecraft.getInstance();
        long time = mc.level.getGameTime();
        int width = Mth.ceil(36F * (this.ticks % 40 + mc.getTimer().getGameTimeDeltaPartialTick(true)) / 40);
        gfx.blit(TEXTURES, 34, 12, 0, 30, width, 6, 256, 256);
        if (time != this.lastTickTime) {
            ++this.ticks;
            this.lastTickTime = time;
        }
    }
}
