package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VerifierSeeds extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "verifier_seed";
    public static final ResourceLocation GATED_TYPE =
            ResourceLocation.fromNamespaceAndPath("continuum2", "verifier_gated_seed");

    private static final Logger LOGGER = LoggerFactory.getLogger(VerifierSeeds.class);
    private static final Gson GSON = new Gson();

    private static volatile Map<String, SeedSet> byEra = Map.of();

    public VerifierSeeds() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        files = VerifierFiles.withPackFiles(DIRECTORY, files);
        Map<String, SeedSet> parsed = new LinkedHashMap<>();
        files.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)))
                .forEach(entry -> SeedSet.CODEC
                        .parse(JsonOps.INSTANCE, entry.getValue())
                        .resultOrPartial(error ->
                                LOGGER.error("[verifier] could not parse seed set {}: {}", entry.getKey(), error))
                        .ifPresent(set -> {
                            SeedSet previous = parsed.get(set.era());
                            if (previous == null) {
                                parsed.put(set.era(), set);
                            } else {
                                parsed.put(set.era(), previous.mergedWith(set));
                                LOGGER.info(
                                        "[verifier] {} adds to era {}, which another file already declares; "
                                                + "the sets are merged, so a seed only one of them names still counts",
                                        entry.getKey(),
                                        set.era());
                            }
                        }));
        byEra = Map.copyOf(parsed);
        LOGGER.info("[verifier] loaded {} seed sets: {}", byEra.size(), byEra.keySet());
    }

    public static Map<String, SeedSet> all() {
        return byEra;
    }

    public static Optional<SeedSet> forEra(String era) {
        return Optional.ofNullable(byEra.get(era));
    }

    public static Set<Node> resolve(String era, boolean peaceful, List<String> missingEras) {
        Optional<Era> target = TimeVaultEras.byId(era);
        if (target.isPresent()) {
            int order = target.get().order();
            return resolve(candidate -> candidate <= order, peaceful, missingEras);
        }
        SeedSet set = byEra.get(era);
        if (set == null) {
            missingEras.add(era);
            return new LinkedHashSet<>();
        }
        return contribute(List.of(set), peaceful);
    }

    public static Set<Node> resolve(IntPredicate scope, boolean peaceful, List<String> missingEras) {
        List<SeedSet> applicable = new ArrayList<>();
        for (Era candidate : TimeVaultEras.all()) {
            if (!scope.test(candidate.order())) {
                continue;
            }
            SeedSet set = byEra.get(candidate.id());
            if (set == null) {
                missingEras.add(candidate.id());
            } else {
                applicable.add(set);
            }
        }
        return contribute(applicable, peaceful);
    }

    private static Set<Node> contribute(List<SeedSet> applicable, boolean peaceful) {
        Set<Node> seeds = new LinkedHashSet<>();
        for (SeedSet set : applicable) {
            Set<Node> contributed = new LinkedHashSet<>();
            expand(set, peaceful, contributed);
            for (ResourceLocation id : set.excludedItems()) {
                contributed.remove(Node.item(id));
            }
            seeds.addAll(contributed);
        }
        return seeds;
    }

    public static List<GraphRecipe> gatedRecipes(String era) {
        Optional<Era> target = TimeVaultEras.byId(era);
        if (target.isPresent()) {
            int order = target.get().order();
            return gatedRecipes(candidate -> candidate <= order);
        }
        return gatedFor(entry -> entry.equals(era));
    }

    public static List<GraphRecipe> gatedRecipes(IntPredicate scope) {
        return gatedFor(entry -> TimeVaultEras.byId(entry)
                .map(candidate -> scope.test(candidate.order()))
                .orElse(Boolean.FALSE));
    }

    private static List<GraphRecipe> gatedFor(Predicate<String> applies) {
        List<GraphRecipe> recipes = new ArrayList<>();
        for (Map.Entry<String, SeedSet> entry : byEra.entrySet()) {
            if (!applies.test(entry.getKey())) {
                continue;
            }
            for (SeedSet.Gated gated : entry.getValue().gated()) {
                List<Set<Node>> inputs = new ArrayList<>();
                for (ResourceLocation id : gated.requires()) {
                    inputs.add(Set.of(Node.item(id)));
                    inputs.addAll(RocketryStructures.groups(id));
                }
                Set<Node> outputs = new LinkedHashSet<>();
                for (ResourceLocation id : gated.items()) {
                    if (BuiltInRegistries.ITEM.containsKey(id)) {
                        outputs.add(Node.item(id));
                    } else {
                        LOGGER.warn("[verifier] gated seed group {} names unknown item {}", gated.name(), id);
                    }
                }
                for (ResourceLocation tag : gated.itemTags()) {
                    forEachInTag(BuiltInRegistries.ITEM, Registries.ITEM, tag, Node::of, outputs);
                }
                for (ResourceLocation id : gated.fluids()) {
                    if (BuiltInRegistries.FLUID.containsKey(id)) {
                        outputs.add(Node.fluid(id));
                    } else {
                        LOGGER.warn("[verifier] gated seed group {} names unknown fluid {}", gated.name(), id);
                    }
                }
                recipes.add(new GraphRecipe(
                        ResourceLocation.fromNamespaceAndPath(
                                "continuum2", "verifier/gated/" + entry.getKey() + "/" + gated.name()),
                        GATED_TYPE,
                        List.copyOf(inputs),
                        Set.copyOf(outputs)));
            }
        }
        return recipes;
    }

    private static void expand(SeedSet set, boolean peaceful, Set<Node> into) {
        for (ResourceLocation id : set.items()) {
            if (BuiltInRegistries.ITEM.containsKey(id)) {
                into.add(Node.item(id));
            } else {
                LOGGER.warn("[verifier] seed set {} names unknown item {}", set.era(), id);
            }
        }
        for (ResourceLocation tag : set.itemTags()) {
            forEachInTag(BuiltInRegistries.ITEM, Registries.ITEM, tag, Node::of, into);
        }
        for (ResourceLocation id : set.fluids()) {
            if (BuiltInRegistries.FLUID.containsKey(id)) {
                into.add(Node.fluid(id));
            } else {
                LOGGER.warn("[verifier] seed set {} names unknown fluid {}", set.era(), id);
            }
        }
        for (ResourceLocation tag : set.fluidTags()) {
            forEachInTag(BuiltInRegistries.FLUID, Registries.FLUID, tag, Node::of, into);
        }
        for (ResourceLocation id : set.chemicals()) {
            into.add(Node.chemical(id));
        }

        if (peaceful) {
            return;
        }
        for (ResourceLocation id : set.hostileItems()) {
            if (BuiltInRegistries.ITEM.containsKey(id)) {
                into.add(Node.item(id));
            } else {
                LOGGER.warn("[verifier] seed set {} names unknown hostile item {}", set.era(), id);
            }
        }
        for (ResourceLocation tag : set.hostileItemTags()) {
            forEachInTag(BuiltInRegistries.ITEM, Registries.ITEM, tag, Node::of, into);
        }
    }

    private static <T> void forEachInTag(
            Registry<T> registry,
            ResourceKey<Registry<T>> registryKey,
            ResourceLocation tag,
            Function<T, Node> nodeOf,
            Set<Node> into) {
        registry.getTag(TagKey.create(registryKey, tag)).ifPresent(holders -> {
            for (Holder<T> holder : holders) {
                into.add(nodeOf.apply(holder.value()));
            }
        });
    }
}
