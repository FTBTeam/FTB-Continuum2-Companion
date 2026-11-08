package dev.ftb.mods.ftbcontinuum2companion.verifier;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ContainerItems;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class EraDelivery {
    public static final ResourceLocation METEOR = ResourceLocation.parse("continuum2:meteor");

    private record Source(Set<Node> meteor, Map<Node, Integer> vault) {}

    private static RecipeGraph cachedGraph;
    private static int cachedGeneration = -1;
    private static final Source[] CACHE = new Source[2];

    private EraDelivery() {}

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
        Set<Node> out = new LinkedHashSet<>(meteorInto(graph, era, peaceful));
        out.addAll(vaultReturned(graph, era, peaceful));
        return out;
    }

    public static Set<Node> meteorInto(RecipeGraph graph, String era, boolean peaceful) {
        if (!CompanionConfig.toriTargetEras().contains(era)) {
            return Set.of();
        }
        return source(graph, era, peaceful).map(Source::meteor).orElse(Set.of());
    }

    public static Set<Node> vaultOnly(RecipeGraph graph, Set<Node> seeds, String era, boolean peaceful) {
        Set<Node> returned = vaultReturned(graph, era, peaceful);
        if (returned.isEmpty()) {
            return Set.of();
        }
        Set<Node> localSeeds = new LinkedHashSet<>(seeds);
        localSeeds.addAll(meteorInto(graph, era, peaceful));
        RecipeTreeVerifier.Report local = RecipeTreeVerifier.run(graph, localSeeds, era, peaceful, new ArrayList<>());
        Set<Node> out = new LinkedHashSet<>(returned);
        out.removeAll(local.reachable());
        return out;
    }

    public static Set<Node> vaultReturned(RecipeGraph graph, String era, boolean peaceful) {
        Optional<Era> target = TimeVaultEras.byId(era);
        Optional<Source> source = source(graph, era, peaceful);
        if (target.isEmpty() || source.isEmpty()) {
            return Set.of();
        }
        int order = target.get().order();
        Set<Node> out = new LinkedHashSet<>();
        source.get().vault().forEach((node, itemOrder) -> {
            if (itemOrder <= order) {
                out.add(node);
            }
        });
        return out;
    }

    public static Optional<String> sourceEra(String era) {
        Optional<Era> source = TimeVaultEras.all().stream().max(Comparator.comparingInt(Era::order));
        if (source.isEmpty() || source.get().id().equals(era)) {
            return Optional.empty();
        }
        return Optional.of(source.get().id());
    }

    private static Optional<Source> source(RecipeGraph graph, String era, boolean peaceful) {
        return sourceEra(era).map(id -> delivered(graph, id, peaceful));
    }

    private static synchronized Source delivered(RecipeGraph graph, String source, boolean peaceful) {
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
            Set<Node> meteor = new LinkedHashSet<>();
            for (GraphRecipe recipe : graph.recipes()) {
                if (METEOR.equals(recipe.type()) && recipe.satisfiedBy(report.reachable())) {
                    meteor.addAll(recipe.outputs());
                }
            }
            CACHE[slot] = new Source(Set.copyOf(meteor), vaultable(report.reachable()));
        }
        return CACHE[slot];
    }

    private static Map<Node, Integer> vaultable(Set<Node> reachable) {
        Map<Node, Integer> out = new LinkedHashMap<>();
        for (Node node : reachable) {
            if (node.kind() != Node.Kind.ITEM) {
                continue;
            }
            Optional<ItemStack> stack = BuiltInRegistries.ITEM
                    .getOptional(node.id())
                    .map(ItemStack::new)
                    .filter(s -> !s.isEmpty());
            if (stack.isEmpty() || ItemEraResolver.isForbidden(stack.get()) || ContainerItems.holdsItems(stack.get())) {
                continue;
            }
            ItemEraResolver.resolve(stack.get()).ifPresent(era -> out.put(node, era.order()));
        }
        return Collections.unmodifiableMap(out);
    }
}
