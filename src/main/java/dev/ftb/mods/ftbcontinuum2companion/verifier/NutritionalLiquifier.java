package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;

final class NutritionalLiquifier {
    static final ResourceLocation GATE = ResourceLocation.parse("mekanism:nutritional_liquifying");

    private static final ResourceLocation ID = ResourceLocation.parse("mekanism:nutritional_liquifier/food");
    private static final ResourceLocation PASTE = ResourceLocation.parse("mekanism:nutritional_paste");

    private NutritionalLiquifier() {}

    @Nullable
    static GraphRecipe recipe() {
        if (!ModList.get().isLoaded(PASTE.getNamespace())) {
            return null;
        }
        Optional<Fluid> paste = BuiltInRegistries.FLUID.getOptional(PASTE);
        if (paste.isEmpty()) {
            return null;
        }
        Set<Node> food = new LinkedHashSet<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (nourishes(item)) {
                food.add(Node.of(item));
            }
        }
        if (food.isEmpty()) {
            return null;
        }
        return new GraphRecipe(ID, GATE, List.of(food), Set.of(Node.of(paste.get())));
    }

    private static boolean nourishes(Item item) {
        try {
            ItemStack stack = new ItemStack(item);
            if (stack.isEmpty()) {
                return false;
            }
            FoodProperties properties = stack.getFoodProperties(null);
            return properties != null && properties.nutrition() > 0;
        } catch (Exception | LinkageError e) {
            return false;
        }
    }
}
