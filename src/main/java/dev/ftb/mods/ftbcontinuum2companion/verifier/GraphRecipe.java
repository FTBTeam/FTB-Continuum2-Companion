package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.util.List;
import java.util.Set;

import net.minecraft.resources.ResourceLocation;

public record GraphRecipe(ResourceLocation id, ResourceLocation type, List<Set<Node>> inputs, Set<Node> outputs) {
    public boolean satisfiedBy(Set<Node> reachable) {
        for (Set<Node> group : inputs) {
            if (!satisfies(group, reachable)) {
                return false;
            }
        }
        return true;
    }

    public static boolean satisfies(Set<Node> group, Set<Node> reachable) {
        for (Node node : group) {
            if (reachable.contains(node)) {
                return true;
            }
        }
        return false;
    }
}
