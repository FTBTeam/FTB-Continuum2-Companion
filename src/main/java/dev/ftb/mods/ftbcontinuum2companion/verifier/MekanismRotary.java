package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.RotaryRecipe;

import net.neoforged.neoforge.fluids.FluidStack;

final class MekanismRotary {
    private MekanismRotary() {
    }

    record Direction(List<Set<Node>> inputs, Set<Node> outputs, String suffix) {
    }

    static boolean isRotary(Object recipe) {
        return recipe instanceof RotaryRecipe;
    }

    static List<Direction> directions(Object value) {
        if (!(value instanceof RotaryRecipe recipe)) {
            return List.of();
        }
        List<Direction> out = new ArrayList<>(2);

        if (recipe.hasChemicalToFluid()) {
            Set<Node> from = ChemicalNodes.nodesOf(recipe.getChemicalInput());
            Set<Node> to = fluidNodes(recipe.getFluidOutputDefinition());
            if (!from.isEmpty() && !to.isEmpty()) {
                out.add(new Direction(List.of(from), to, "chemical_to_fluid"));
            }
        }
        if (recipe.hasFluidToChemical()) {
            Set<Node> from = fluidInputNodes(recipe.getFluidInput());
            Set<Node> to = chemicalNodes(recipe.getChemicalOutputDefinition());
            if (!from.isEmpty() && !to.isEmpty()) {
                out.add(new Direction(List.of(from), to, "fluid_to_chemical"));
            }
        }
        return out;
    }

    private static Set<Node> fluidInputNodes(mekanism.api.recipes.ingredients.FluidStackIngredient ingredient) {
        return ingredient == null ? Set.of() : fluidNodes(ingredient.getRepresentations());
    }

    private static Set<Node> fluidNodes(List<FluidStack> stacks) {
        Set<Node> nodes = new LinkedHashSet<>();
        if (stacks != null) {
            for (FluidStack stack : stacks) {
                if (!stack.isEmpty()) {
                    nodes.add(Node.of(stack.getFluid()));
                }
            }
        }
        return nodes;
    }

    private static Set<Node> chemicalNodes(List<ChemicalStack> stacks) {
        Set<Node> nodes = new LinkedHashSet<>();
        if (stacks != null) {
            for (ChemicalStack stack : stacks) {
                nodes.addAll(ChemicalNodes.nodesOf(stack));
            }
        }
        return nodes;
    }
}
