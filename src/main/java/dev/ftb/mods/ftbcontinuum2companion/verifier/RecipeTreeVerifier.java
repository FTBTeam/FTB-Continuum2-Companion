package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public final class RecipeTreeVerifier {
    private static final int DESCRIBE_SAMPLE = 4;

    private RecipeTreeVerifier() {}

    public record Blocked(Node node, int recipeCount, ResourceLocation closestRecipe, List<Set<Node>> missingGroups) {}

    public record Report(
            String era,
            boolean peaceful,
            int seedCount,
            int recipeCount,
            int readableRecipes,
            int usableRecipes,
            int passes,
            Set<Node> reachable,
            Map<Node, Integer> firstPass,
            List<Blocked> blocked,
            List<Node> unseeded,
            int ignoredCount,
            Map<String, Integer> unreadableByType,
            List<String> missingSeedEras,
            Set<Node> vaulted) {
        public int blockedCount() {
            return blocked.size();
        }

        public int unseededCount() {
            return unseeded.size();
        }
    }

    public static Report run(
            RecipeGraph graph, Set<Node> seeds, String era, boolean peaceful, List<String> missingSeedEras) {
        return run(graph, seeds, era, peaceful, missingSeedEras, recipe -> true);
    }

    public static Report run(
            RecipeGraph graph,
            Set<Node> seeds,
            String era,
            boolean peaceful,
            List<String> missingSeedEras,
            Predicate<GraphRecipe> keep) {
        return run(graph, seeds, era, peaceful, missingSeedEras, keep, Map.of());
    }

    public static Report run(
            RecipeGraph graph,
            Set<Node> seeds,
            String era,
            boolean peaceful,
            List<String> missingSeedEras,
            Predicate<GraphRecipe> keep,
            Map<Node, Integer> arrivals) {
        return run(
                graph,
                seeds,
                era,
                peaceful,
                missingSeedEras,
                keep,
                arrivals,
                graph.worldNodes(era),
                VerifierSeeds.gatedRecipes(era));
    }

    public static Report runScoped(
            RecipeGraph graph,
            Set<Node> seeds,
            String label,
            boolean peaceful,
            List<String> missingSeedEras,
            IntPredicate scope) {
        return run(
                graph,
                seeds,
                label,
                peaceful,
                missingSeedEras,
                recipe -> true,
                Map.of(),
                graph.worldNodes(scope),
                VerifierSeeds.gatedRecipes(scope));
    }

    private static Report run(
            RecipeGraph graph,
            Set<Node> seeds,
            String era,
            boolean peaceful,
            List<String> missingSeedEras,
            Predicate<GraphRecipe> keep,
            Map<Node, Integer> arrivals,
            Set<Node> world,
            List<GraphRecipe> gated) {
        Set<Node> reachable = new LinkedHashSet<>(seeds);
        reachable.addAll(world);
        Map<Node, Integer> firstPass = new HashMap<>();
        for (Node seed : reachable) {
            firstPass.put(seed, 0);
        }
        List<GraphRecipe> pending = new ArrayList<>();
        for (GraphRecipe recipe : graph.recipes()) {
            if (keep.test(recipe)) {
                pending.add(recipe);
            }
        }
        pending.addAll(gated);
        Map<Node, List<GraphRecipe>> producers = indexProducers(pending);
        List<GraphRecipe> usable = new ArrayList<>();
        int passes = 0;
        Set<Node> vaulted = new LinkedHashSet<>();
        java.util.TreeMap<Integer, List<Node>> waiting = new java.util.TreeMap<>();
        arrivals.forEach((node, pass) ->
                waiting.computeIfAbsent(pass, k -> new ArrayList<>()).add(node));

        boolean changed = true;
        while (changed) {
            changed = false;
            passes++;
            Set<Node> snapshot = Set.copyOf(reachable);
            Set<Node> gained = new LinkedHashSet<>();
            List<GraphRecipe> stillPending = new ArrayList<>(pending.size());
            for (GraphRecipe recipe : pending) {
                if (recipe.satisfiedBy(snapshot)) {
                    usable.add(recipe);
                    for (Node out : recipe.outputs()) {
                        if (!snapshot.contains(out)) {
                            gained.add(out);
                        }
                    }
                } else {
                    stillPending.add(recipe);
                }
            }
            pending = stillPending;
            if (!gained.isEmpty()) {
                reachable.addAll(gained);
                changed = true;
                for (Node out : gained) {
                    firstPass.putIfAbsent(out, passes);
                }
            }
            while (!changed && !waiting.isEmpty()) {
                for (Node node : waiting.pollFirstEntry().getValue()) {
                    if (reachable.add(node)) {
                        vaulted.add(node);
                        firstPass.putIfAbsent(node, passes);
                        changed = true;
                    }
                }
            }
        }

        List<Blocked> blocked = new ArrayList<>();
        List<Node> unseeded = new ArrayList<>();
        int ignored = 0;

        for (Item item : BuiltInRegistries.ITEM) {
            Node node = Node.of(item);
            if (reachable.contains(node)) {
                continue;
            }
            if (VerifierIgnores.ignored(node)) {
                ignored++;
                continue;
            }
            List<GraphRecipe> recipes = producers.get(node);
            if (recipes == null || recipes.isEmpty()) {
                unseeded.add(node);
                continue;
            }
            GraphRecipe closest = null;
            List<Set<Node>> missing = List.of();
            int fewest = Integer.MAX_VALUE;
            for (GraphRecipe recipe : recipes) {
                List<Set<Node>> unsatisfied = unsatisfiedGroups(recipe, reachable);
                if (unsatisfied.size() < fewest) {
                    fewest = unsatisfied.size();
                    closest = recipe;
                    missing = unsatisfied;
                }
            }
            blocked.add(new Blocked(node, recipes.size(), closest == null ? null : closest.id(), missing));
        }

        blocked.sort(Comparator.comparing(entry -> entry.node().id()));
        unseeded.sort(Comparator.naturalOrder());

        return new Report(
                era,
                peaceful,
                seeds.size(),
                graph.total(),
                graph.recipes().size(),
                usable.size(),
                passes,
                reachable,
                Map.copyOf(firstPass),
                List.copyOf(blocked),
                List.copyOf(unseeded),
                ignored,
                graph.unreadableByType(),
                List.copyOf(missingSeedEras),
                Set.copyOf(vaulted));
    }

    public static List<Set<Node>> unsatisfiedGroups(GraphRecipe recipe, Set<Node> reachable) {
        List<Set<Node>> missing = new ArrayList<>();
        for (Set<Node> group : recipe.inputs()) {
            if (!GraphRecipe.satisfies(group, reachable)) {
                missing.add(group);
            }
        }
        return missing;
    }

    public static Map<Node, List<GraphRecipe>> indexProducers(RecipeGraph graph) {
        return indexProducers(graph.recipes());
    }

    private static Map<Node, List<GraphRecipe>> indexProducers(Iterable<GraphRecipe> recipes) {
        Map<Node, List<GraphRecipe>> producers = new HashMap<>();
        for (GraphRecipe recipe : recipes) {
            for (Node output : recipe.outputs()) {
                producers.computeIfAbsent(output, key -> new ArrayList<>()).add(recipe);
            }
        }
        return producers;
    }

    public static List<GraphRecipe> producersOf(RecipeGraph graph, Node node) {
        return indexProducers(graph).getOrDefault(node, List.of());
    }

    public static String describe(Set<Node> group) {
        if (group.isEmpty()) {
            return "<nothing matches this ingredient>";
        }
        List<String> names = group.stream()
                .map(Node::toString)
                .sorted()
                .limit(DESCRIBE_SAMPLE)
                .toList();
        String joined = String.join(" or ", names);
        return group.size() > DESCRIBE_SAMPLE ? joined + " (+" + (group.size() - DESCRIBE_SAMPLE) + " more)" : joined;
    }
}
