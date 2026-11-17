package dev.ftb.mods.ftbcontinuum2companion.compat.hephaestustools;

import com.titammods.hephaestus_tools.materials.Material;
import com.titammods.hephaestus_tools.materials.MaterialManager;
import com.titammods.hephaestus_tools.materials.MaterialStats;
import com.titammods.hephaestus_tools.registry.ModBlocks;
import com.titammods.hephaestus_tools.table.ToolAssembly;
import com.titammods.hephaestus_tools.tools.helper.ToolBuildHandler;
import com.titammods.hephaestus_tools.tools.part.ToolPartItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ForgeTableRecipes {
    private ForgeTableRecipes() {}

    public record Recipe(Item tool, List<Item> parts) {}

    public static ItemStack table() {
        return new ItemStack(ModBlocks.ARSENAL_TABLE.get());
    }

    public static List<Recipe> all() {
        ToolAssembly.init();
        List<Recipe> recipes = new ArrayList<>();
        for (ToolAssembly assembly : ToolAssembly.REGISTRY) {
            recipes.add(new Recipe(assembly.result(), List.copyOf(assembly.parts())));
        }
        return recipes;
    }

    public static List<ItemStack> toolVariants(Item tool) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Material material : materials()) {
            if (isHead(material)) {
                stacks.add(ToolBuildHandler.buildSingleMaterial(tool, material.id()));
            }
        }
        return stacks.isEmpty() ? List.of(new ItemStack(tool)) : stacks;
    }

    public static List<ItemStack> partVariants(Item part) {
        if (!(part instanceof ToolPartItem partItem)) {
            return List.of(new ItemStack(part));
        }
        int slot = partItem.getPartSlot();
        List<ItemStack> stacks = new ArrayList<>();
        for (Material material : materials()) {
            MaterialStats own = material.getStatsForSlot(slot);
            if (isHead(material) || own != null && !own.equals(MaterialStats.emptyFor(slot))) {
                stacks.add(partItem.withMaterial(material.id()));
            }
        }
        return stacks.isEmpty() ? List.of(new ItemStack(part)) : stacks;
    }

    private static List<Material> materials() {
        List<Material> materials = new ArrayList<>(MaterialManager.getInstance().getAllMaterials());
        materials.sort(Comparator.comparing(material -> material.id().toString()));
        return materials;
    }

    private static boolean isHead(Material material) {
        return material.headStats() != null && !material.headStats().equals(MaterialStats.EMPTY);
    }
}
