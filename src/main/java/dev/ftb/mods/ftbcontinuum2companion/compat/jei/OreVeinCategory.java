package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.JsonOps;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.DimensionMarker;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.IndicatorDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.VeinTarget;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.gui.widgets.ITextWidget;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;

public final class OreVeinCategory implements IRecipeCategory<OreVeinRecipe> {
    public static final RecipeType<OreVeinRecipe> TYPE =
            RecipeType.create(CompanionRegistries.NAMESPACE, "ore_vein_diagram", OreVeinRecipe.class);

    private static final int WIDTH = 176;
    private static final int HEIGHT = 120;
    private static final int MARGIN = 5;
    private static final int SLOT = 18;
    private static final int MARKER = 16;
    private static final int MARKER_GAP = 2;
    private static final int LABEL_GAP = 4;
    private static final int LINE = 10;
    private static final int NAME_Y = 0;
    private static final int ORES_Y = 12;
    private static final int RANGE_Y = 34;
    private static final int WEIGHT_Y = 44;
    private static final int DIMENSIONS_Y = 54;
    private static final int BIOMES_Y = 72;
    private static final int LAYER_Y = 82;
    private static final int SIZE_Y = 92;
    private static final int INDICATOR_Y = 102;
    private static final int TEXT_COLOR = 0xFF404040;

    private final IDrawable icon;
    private final TierOverlay tierOverlay = new TierOverlay();

    public OreVeinCategory(IGuiHelper helper) {
        icon = helper.createDrawableItemLike(Items.RAW_IRON);
    }

    @Override
    public RecipeType<OreVeinRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("continuum2.jei.ore_vein_diagram");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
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
    public ResourceLocation getRegistryName(OreVeinRecipe recipe) {
        return recipe.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, OreVeinRecipe recipe, IFocusGroup focuses) {
        List<VeinTarget> targets = recipe.targets();
        int perRow = (WIDTH - 2 * MARGIN) / SLOT;
        int count = Math.min(targets.size(), perRow);
        int startX = (WIDTH - SLOT * count) / 2;
        for (int i = 0; i < count; i++) {
            VeinTarget target = targets.get(i);
            float share = recipe.totalWeight() > 0 ? 100.0F * target.weight() / recipe.totalWeight() : 0.0F;
            String chance = String.format(Locale.ROOT, "%.0f%%", share);
            builder.addOutputSlot(startX + i * SLOT + 1, ORES_Y + 1)
                    .setStandardSlotBackground()
                    .addItemStack(new ItemStack(target.block()))
                    .addRichTooltipCallback((view, tooltip) ->
                            tooltip.add(Component.translatable("continuum2.jei.ore_vein_diagram.chance", chance)));
        }
        builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStacks(recipe.containedOresAndBlocks());

        List<DimensionMarker> markers = recipe.dimensionMarkers();
        int markersX = MARGIN + labelWidth("continuum2.jei.ore_vein_diagram.dimensions") + LABEL_GAP;
        int markersPerRow = Math.max(1, (WIDTH - MARGIN - markersX + MARKER_GAP) / (MARKER + MARKER_GAP));
        boolean showTier = CompanionConfig.jeiShowDimensionTier();
        for (int i = 0; i < markers.size(); i++) {
            DimensionMarker marker = markers.get(i);
            int row = i / markersPerRow;
            int column = i - row * markersPerRow;
            IRecipeSlotBuilder slot = builder.addSlot(
                            RecipeIngredientRole.CATALYST,
                            markersX + column * (MARKER + MARKER_GAP),
                            centred(DIMENSIONS_Y, MARKER) + row * SLOT)
                    .addItemStack(marker.icon());
            if (showTier) {
                slot.setOverlay(tierOverlay.of(marker.tier()), 0, 0);
            }
        }

        List<IndicatorDefinition> indicators = recipe.definition().indicators();
        if (!indicators.isEmpty()) {
            int slotX = MARGIN + labelWidth("continuum2.jei.ore_vein_diagram.indicator") + LABEL_GAP;
            IRecipeSlotBuilder slot =
                    builder.addInputSlot(slotX, centred(INDICATOR_Y, SLOT)).setStandardSlotBackground();
            for (IndicatorDefinition indicator : indicators) {
                slot.addItemStack(new ItemStack(indicator.block()));
            }
            slot.addRichTooltipCallback((view, tooltip) ->
                    tooltip.add(Component.translatable("continuum2.jei.ore_vein_diagram.indicator_tooltip")
                            .withStyle(ChatFormatting.GRAY)));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, OreVeinRecipe recipe, IFocusGroup focuses) {
        OreVeinDefinition definition = recipe.definition();
        int width = WIDTH - 2 * MARGIN;
        text(builder, NAME_Y, width, veinName(recipe).copy().withStyle(ChatFormatting.BOLD), null);
        text(
                builder,
                RANGE_Y,
                width,
                Component.translatable(
                        "continuum2.jei.ore_vein_diagram.spawn_range", spawnRange(definition.heightRange())),
                null);
        text(
                builder,
                WEIGHT_Y,
                width,
                Component.translatable("continuum2.jei.ore_vein_diagram.weight", definition.weight()),
                null);
        MutableComponent dimensions = Component.translatable("continuum2.jei.ore_vein_diagram.dimensions");
        if (recipe.dimensionMarkers().isEmpty()) {
            dimensions.append(" ").append(Component.translatable("continuum2.jei.ore_vein_diagram.any"));
        }
        text(builder, DIMENSIONS_Y, width, dimensions, null);
        text(
                builder,
                BIOMES_Y,
                width,
                Component.translatable("continuum2.jei.ore_vein_diagram.biomes", biomes(definition.biomes())),
                biomeList(definition.biomes()));
        text(
                builder,
                LAYER_Y,
                width,
                Component.translatable(
                        "continuum2.jei.ore_vein_diagram.layer",
                        Component.translatable("continuum2.jei.ore_vein_diagram.layer."
                                + definition.layer().getSerializedName())),
                null);
        text(
                builder,
                SIZE_Y,
                width,
                Component.translatable(
                                "continuum2.jei.ore_vein_diagram.size",
                                definition.clusterSize().getMinValue() + " - "
                                        + definition.clusterSize().getMaxValue())
                        .append("   ")
                        .append(Component.translatable(
                                "continuum2.jei.ore_vein_diagram.density",
                                String.format(Locale.ROOT, "%.0f%%", definition.density() * 100.0F))),
                null);
        if (!definition.indicators().isEmpty()) {
            text(
                    builder,
                    INDICATOR_Y,
                    width,
                    Component.translatable("continuum2.jei.ore_vein_diagram.indicator"),
                    null);
        }
    }

    private static int labelWidth(String key) {
        return Minecraft.getInstance().font.width(Component.translatable(key));
    }

    private static int centred(int lineY, int size) {
        return lineY + LINE / 2 - size / 2;
    }

    private static void text(IRecipeExtrasBuilder builder, int y, int width, Component text, List<Component> tooltip) {
        ITextWidget widget = builder.addText(text, width, LINE)
                .setPosition(MARGIN, y)
                .setTextAlignment(HorizontalAlignment.LEFT)
                .setColor(TEXT_COLOR);
        if (tooltip != null && !tooltip.isEmpty()) {
            widget.setTooltip(tooltip);
        }
    }

    private static Component veinName(OreVeinRecipe recipe) {
        String key = recipe.nameKey();
        if (I18n.exists(key)) {
            return Component.translatable(key);
        }
        return Component.literal(prettify(recipe.id().getPath()));
    }

    private static Component biomes(HolderSet<Biome> biomes) {
        Either<TagKey<Biome>, List<Holder<Biome>>> unwrapped = biomes.unwrap();
        Optional<TagKey<Biome>> tag = unwrapped.left();
        if (tag.isPresent()) {
            ResourceLocation id = tag.get().location();
            String langKey = "tag.worldgen.biome." + id.getNamespace() + "."
                    + id.getPath().replace('/', '.');
            return I18n.exists(langKey) ? Component.translatable(langKey) : Component.literal("#" + id);
        }
        if (biomes.size() == 0) {
            return Component.translatable("continuum2.jei.ore_vein_diagram.any");
        }
        return Component.translatable("continuum2.jei.ore_vein_diagram.biomes.count", biomes.size());
    }

    private static List<Component> biomeList(HolderSet<Biome> biomes) {
        List<Component> out = new ArrayList<>();
        for (Holder<Biome> holder : biomes) {
            holder.unwrapKey().ifPresent(key -> {
                ResourceLocation id = key.location();
                out.add(Component.translatable("biome." + id.getNamespace() + "." + id.getPath())
                        .withStyle(ChatFormatting.GRAY));
            });
        }
        return out;
    }

    private static String spawnRange(HeightRangePlacement placement) {
        JsonElement json = HeightRangePlacement.CODEC
                .codec()
                .encodeStart(JsonOps.INSTANCE, placement)
                .result()
                .orElse(null);
        if (json == null || !json.isJsonObject()) {
            return "?";
        }
        JsonElement height = json.getAsJsonObject().get("height");
        if (height == null || !height.isJsonObject()) {
            return "?";
        }
        JsonObject provider = height.getAsJsonObject();
        if (provider.has("min_inclusive") && provider.has("max_inclusive")) {
            return anchor(provider.get("min_inclusive")) + " - " + anchor(provider.get("max_inclusive"));
        }
        return anchor(provider);
    }

    private static String anchor(JsonElement element) {
        if (!element.isJsonObject()) {
            return element.toString();
        }
        JsonObject object = element.getAsJsonObject();
        if (object.has("absolute")) {
            return object.get("absolute").getAsString();
        }
        if (object.has("above_bottom")) {
            return "bottom+" + object.get("above_bottom").getAsString();
        }
        if (object.has("below_top")) {
            return "top-" + object.get("below_top").getAsString();
        }
        return object.toString();
    }

    private static String prettify(String path) {
        StringBuilder out = new StringBuilder();
        for (String part : path.replace('/', '_').split("_")) {
            if (part.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    private static final class TierOverlay {
        private static final float SCALE = 0.75F;

        IDrawable of(int tier) {
            String label = "T" + (tier >= DimensionMarker.MAX_TIER ? "?" : Integer.toString(tier));
            return new IDrawable() {
                @Override
                public int getWidth() {
                    return MARKER;
                }

                @Override
                public int getHeight() {
                    return MARKER;
                }

                @Override
                public void draw(GuiGraphics graphics, int x, int y) {
                    var font = Minecraft.getInstance().font;
                    graphics.pose().pushPose();
                    graphics.pose()
                            .translate(
                                    x + MARKER - font.width(label) * SCALE,
                                    y + MARKER - font.lineHeight * SCALE,
                                    200.0F);
                    graphics.pose().scale(SCALE, SCALE, 1.0F);
                    graphics.drawString(font, label, 0, 0, 0xFFFFFF, true);
                    graphics.pose().popPose();
                }
            };
        }
    }
}
