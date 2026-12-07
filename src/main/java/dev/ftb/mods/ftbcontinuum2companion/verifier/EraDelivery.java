package dev.ftb.mods.ftbcontinuum2companion.verifier;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ContainerItems;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class EraDelivery {
    public static final ResourceLocation METEOR = ResourceLocation.parse("continuum2:meteor");

    private record Returnable(int eraOrder, int pass) {}

    private record Source(Set<Node> meteor, Map<Node, Returnable> vault) {}

    private static RecipeGraph cachedGraph;
    private static int cachedGeneration = -1;
    private static final Map<String, Source> CACHE = new HashMap<>();

    private EraDelivery() {}

    public static Set<Node> withDeliveries(RecipeGraph graph, Set<Node> seeds, String era, boolean peaceful) {
        Set<Node> delivered = meteorInto(graph, era, peaceful);
        if (delivered.isEmpty()) {
            return seeds;
        }
        Set<Node> merged = new LinkedHashSet<>(seeds);
        merged.addAll(delivered);
        return merged;
    }

    public static Set<Node> meteorInto(RecipeGraph graph, String era, boolean peaceful) {
        if (!CompanionConfig.toriTargetEras().contains(era)) {
            return Set.of();
        }
        return source(graph, era, peaceful).map(Source::meteor).orElse(Set.of());
    }

    public static Map<Node, Integer> vaultArrivals(RecipeGraph graph, String era, boolean peaceful) {
        Optional<Era> target = TimeVaultEras.byId(era);
        Optional<Source> source = source(graph, era, peaceful);
        if (target.isEmpty() || source.isEmpty()) {
            return Map.of();
        }
        int order = target.get().order();
        Map<Node, Integer> out = new LinkedHashMap<>();
        source.get().vault().forEach((node, returnable) -> {
            if (returnable.eraOrder() <= order) {
                out.put(node, returnable.pass());
            }
        });
        return Collections.unmodifiableMap(out);
    }

    public static Optional<String> sourceEra(String era) {
        Optional<Era> source = TimeVaultEras.all().stream().max(Comparator.comparingInt(Era::order));
        if (source.isEmpty() || source.get().id().equals(era)) {
            return Optional.empty();
        }
        return Optional.of(source.get().id());
    }

    private static Optional<Source> source(RecipeGraph graph, String era, boolean peaceful) {
        Optional<Era> target = TimeVaultEras.byId(era);
        Optional<Era> source = sourceEra(era).flatMap(TimeVaultEras::byId);
        if (target.isEmpty() || source.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(delivered(graph, target.get(), source.get(), peaceful));
    }

    private static synchronized Source delivered(RecipeGraph graph, Era target, Era source, boolean peaceful) {
        int generation = TimeVaultEras.generation();
        if (graph != cachedGraph || generation != cachedGeneration) {
            cachedGraph = graph;
            cachedGeneration = generation;
            CACHE.clear();
        }
        return CACHE.computeIfAbsent(target.id() + (peaceful ? "/peaceful" : ""), key -> {
            int targetOrder = target.order();
            int sourceOrder = source.order();
            IntPredicate scope = order -> order <= targetOrder || order == sourceOrder;
            List<String> missing = new ArrayList<>();
            Set<Node> sourceSeeds = VerifierSeeds.resolve(scope, peaceful, missing);
            RecipeTreeVerifier.Report report =
                    RecipeTreeVerifier.runScoped(graph, sourceSeeds, source.id(), peaceful, missing, scope);
            Set<Node> meteor = new LinkedHashSet<>();
            for (GraphRecipe recipe : graph.recipes()) {
                if (METEOR.equals(recipe.type()) && recipe.satisfiedBy(report.reachable())) {
                    meteor.addAll(recipe.outputs());
                }
            }
            return new Source(Set.copyOf(meteor), vaultable(report));
        });
    }

    private static Map<Node, Returnable> vaultable(RecipeTreeVerifier.Report report) {
        Map<Node, Returnable> out = new LinkedHashMap<>();
        for (Node node : report.reachable()) {
            if (node.kind() != Node.Kind.ITEM) {
                continue;
            }
            Optional<ItemStack> stack = BuiltInRegistries.ITEM
                    .getOptional(DataModelNodes.vaultItem(node))
                    .map(ItemStack::new)
                    .filter(s -> !s.isEmpty());
            if (stack.isEmpty() || ItemEraResolver.isForbidden(stack.get()) || ContainerItems.holdsItems(stack.get())) {
                continue;
            }
            int pass = report.firstPass().getOrDefault(node, 0);
            ItemEraResolver.resolve(stack.get()).ifPresent(era -> out.put(node, new Returnable(era.order(), pass)));
        }
        return Collections.unmodifiableMap(out);
    }
}
