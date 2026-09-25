package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.machines.recipe.condition.MachineProcessCondition;
import aztech.modern_industrialization.machines.recipe.condition.MachineProcessConditions;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;

public final class MachineConditions {
    private MachineConditions() {
    }

    public static boolean isMachineRecipe(Recipe<?> recipe) {
        return recipe instanceof MachineRecipe;
    }

    public static List<ResourceLocation> idsOf(Recipe<?> recipe) {
        if (!(recipe instanceof MachineRecipe machineRecipe) || machineRecipe.conditions == null) {
            return List.of();
        }
        List<ResourceLocation> out = new ArrayList<>();
        for (MachineProcessCondition condition : machineRecipe.conditions) {
            ResourceLocation id = idOf(condition);
            if (id != null) {
                out.add(id);
            }
        }
        return out;
    }

    public static void addTo(Recipe<?> recipe, List<Set<Node>> inputs) {
        for (ResourceLocation id : idsOf(recipe)) {
            VerifierMachines.noteConditionRequested(id);
            Set<Node> satisfiers = VerifierMachines.conditionNodes(id);
            if (satisfiers.isEmpty()) {
                VerifierMachines.noteUngatedCondition(id);
            } else {
                inputs.add(satisfiers);
            }
        }
    }

    private static ResourceLocation idOf(MachineProcessCondition condition) {
        try {
            return MachineProcessConditions.getId(condition.codec());
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }
}
