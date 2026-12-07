package dev.ftb.mods.ftbcontinuum2companion.compat.jei;

import dev.ftb.mods.ftbcontinuum2companion.worldgen.DimensionMarker;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.DimensionMarkers;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.VeinTarget;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

public record OreVeinRecipe(
        ResourceLocation id,
        OreVeinDefinition definition,
        List<VeinTarget> targets,
        int totalWeight,
        List<DimensionMarker> dimensionMarkers) {
    private static final String DEEPSLATE_PREFIX = "deepslate_";
    private static final String ORE_SUFFIX = "_ore";

    public static OreVeinRecipe of(ResourceLocation id, OreVeinDefinition definition) {
        Map<Block, Integer> merged = new LinkedHashMap<>();
        for (VeinTarget target : definition.generator().displayTargets()) {
            merged.merge(target.block(), target.weight(), Integer::sum);
        }
        List<VeinTarget> targets = new ArrayList<>();
        int total = 0;
        for (Map.Entry<Block, Integer> entry : merged.entrySet()) {
            targets.add(new VeinTarget(entry.getKey(), entry.getValue()));
            total += entry.getValue();
        }
        return new OreVeinRecipe(
                id, definition, List.copyOf(targets), total, DimensionMarkers.sorted(definition.dimensionFilter()));
    }

    public String nameKey() {
        return "ore_vein." + id.getNamespace() + "." + id.getPath().replace('/', '.');
    }

    public int lowestTier() {
        return dimensionMarkers.isEmpty()
                ? DimensionMarker.MAX_TIER
                : dimensionMarkers.getFirst().tier();
    }

    public List<ItemStack> containedOresAndBlocks() {
        Set<Item> items = new LinkedHashSet<>();
        for (VeinTarget target : targets) {
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(target.block());
            items.add(target.block().asItem());
            String path = blockId.getPath();
            String plain = path.startsWith(DEEPSLATE_PREFIX) ? path.substring(DEEPSLATE_PREFIX.length()) : path;
            item(blockId.withPath(plain)).ifPresent(items::add);
            item(blockId.withPath(DEEPSLATE_PREFIX + plain)).ifPresent(items::add);
            if (plain.endsWith(ORE_SUFFIX)) {
                String material = plain.substring(0, plain.length() - ORE_SUFFIX.length());
                item(blockId.withPath("raw_" + material)).ifPresent(items::add);
                item(ResourceLocation.withDefaultNamespace("raw_" + material)).ifPresent(items::add);
            }
        }
        items.remove(Items.AIR);
        List<ItemStack> out = new ArrayList<>();
        for (Item item : items) {
            out.add(new ItemStack(item));
        }
        return out;
    }

    private static Optional<Item> item(ResourceLocation id) {
        return BuiltInRegistries.ITEM.getOptional(id);
    }
}
