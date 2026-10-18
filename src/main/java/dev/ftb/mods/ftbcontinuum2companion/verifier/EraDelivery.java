package dev.ftb.mods.ftbcontinuum2companion.verifier;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

public final class EraDelivery {
    public static final ResourceLocation METEOR = ResourceLocation.parse("continuum2:meteor");

    private static RecipeGraph cachedGraph;
    private static int cachedGeneration = -1;
    private static final Set<Node>[] CACHE = newCache();

    private EraDelivery() {}

    @SuppressWarnings("unchecked")
    private static Set<Node>[] newCache() {
        return new Set[2];
    }

    public static Set<Node> withDeliveries(RecipeGraph graph, Set<Node> seeds, String era, boolean peaceful) {
        Set<Node> delivered = into(graph, era, peaceful);
        if (delivered.isEmpty()) {
            return seeds;
        }
        Set<Node> merged = new LinkedHashSet<>(seeds);
        merged.addAll(delivered);
        return merged;
    }

    public static Set<Node> into(RecipeGraph graph, String era, boolean peaceful) {
        if (!CompanionConfig.toriTargetEras().contains(era)) {
            return Set.of();
        }
        Optional<Era> source = TimeVaultEras.all().stream().max(Comparator.comparingInt(Era::order));
        if (source.isEmpty() || source.get().id().equals(era)) {
            return Set.of();
        }
        return delivered(graph, source.get().id(), peaceful);
    }

    private static synchronized Set<Node> delivered(RecipeGraph graph, String source, boolean peaceful) {
        int generation = TimeVaultEras.generation();
        if (graph != cachedGraph || generation != cachedGeneration) {
            cachedGraph = graph;
            cachedGeneration = generation;
            CACHE[0] = null;
            CACHE[1] = null;
        }
        int slot = peaceful ? 1 : 0;
        if (CACHE[slot] == null) {
            List<String> missing = new ArrayList<>();
            Set<Node> sourceSeeds = VerifierSeeds.resolve(source, peaceful, missing);
            RecipeTreeVerifier.Report report = RecipeTreeVerifier.run(graph, sourceSeeds, source, peaceful, missing);
            Set<Node> out = new LinkedHashSet<>();
            for (GraphRecipe recipe : graph.recipes()) {
                if (METEOR.equals(recipe.type()) && recipe.satisfiedBy(report.reachable())) {
                    out.addAll(recipe.outputs());
                }
            }
            CACHE[slot] = Set.copyOf(out);
        }
        return CACHE[slot];
    }
}
