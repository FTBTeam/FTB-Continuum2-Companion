package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.util.LinkedHashSet;
import java.util.Set;

import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.chemical.ChemicalIngredient;

import net.minecraft.resources.ResourceLocation;

final class ChemicalNodes {
    private ChemicalNodes() {
    }

    static Set<Node> nodesOf(Object value) {
        if (value instanceof ChemicalStack stack) {
            return single(stack.isEmpty() ? null : stack.getChemical());
        }
        if (value instanceof ChemicalStackIngredient ingredient) {
            return fromChemicals(ingredient.getRepresentations());
        }
        if (value instanceof ChemicalIngredient ingredient) {
            Set<Node> nodes = new LinkedHashSet<>();
            for (Chemical chemical : ingredient.getChemicals()) {
                add(nodes, chemical);
            }
            return nodes;
        }
        return Set.of();
    }

    private static Set<Node> fromChemicals(Iterable<ChemicalStack> stacks) {
        Set<Node> nodes = new LinkedHashSet<>();
        for (ChemicalStack stack : stacks) {
            if (!stack.isEmpty()) {
                add(nodes, stack.getChemical());
            }
        }
        return nodes;
    }

    private static Set<Node> single(Chemical chemical) {
        Set<Node> nodes = new LinkedHashSet<>();
        add(nodes, chemical);
        return nodes;
    }

    private static void add(Set<Node> nodes, Chemical chemical) {
        if (chemical == null || chemical.isEmptyType()) {
            return;
        }
        ResourceLocation id = chemical.getRegistryName();
        if (id != null) {
            nodes.add(Node.chemical(id));
        }
    }
}
