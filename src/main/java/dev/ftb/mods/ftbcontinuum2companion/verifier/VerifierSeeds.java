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

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VerifierSeeds extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "verifier_seed";

    private static final Logger LOGGER = LoggerFactory.getLogger(VerifierSeeds.class);
    private static final Gson GSON = new Gson();

    private static volatile Map<String, SeedSet> byEra = Map.of();

    public VerifierSeeds() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, SeedSet> parsed = new LinkedHashMap<>();
        files.entrySet().stream()
            .sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)))
            .forEach(entry -> SeedSet.CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                .resultOrPartial(error -> LOGGER.error("[verifier] could not parse seed set {}: {}", entry.getKey(), error))
                .ifPresent(set -> parsed.put(set.era(), set)));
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
        List<SeedSet> applicable = new ArrayList<>();

        if (target.isPresent()) {
            int order = target.get().order();
            for (Era candidate : TimeVaultEras.all()) {
                if (candidate.order() > order) {
                    continue;
                }
                SeedSet set = byEra.get(candidate.id());
                if (set == null) {
                    missingEras.add(candidate.id());
                } else {
                    applicable.add(set);
                }
            }
        } else {
            SeedSet set = byEra.get(era);
            if (set == null) {
                missingEras.add(era);
            } else {
                applicable.add(set);
            }
        }

        Set<Node> seeds = new LinkedHashSet<>();
        for (SeedSet set : applicable) {
            expand(set, peaceful, seeds);
        }
        return seeds;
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
            forEachItemInTag(tag, into);
        }
        for (ResourceLocation id : set.fluids()) {
            if (BuiltInRegistries.FLUID.containsKey(id)) {
                into.add(Node.fluid(id));
            } else {
                LOGGER.warn("[verifier] seed set {} names unknown fluid {}", set.era(), id);
            }
        }
        for (ResourceLocation tag : set.fluidTags()) {
            forEachFluidInTag(tag, into);
        }

        if (peaceful) {
            return;
        }
        for (ResourceLocation id : set.hostileItems()) {
            if (BuiltInRegistries.ITEM.containsKey(id)) {
                into.add(Node.item(id));
            }
        }
        for (ResourceLocation tag : set.hostileItemTags()) {
            forEachItemInTag(tag, into);
        }
    }

    private static void forEachItemInTag(ResourceLocation tag, Set<Node> into) {
        TagKey<Item> key = TagKey.create(Registries.ITEM, tag);
        BuiltInRegistries.ITEM.getTag(key).ifPresent(holders -> {
            for (Holder<Item> holder : holders) {
                into.add(Node.of(holder.value()));
            }
        });
    }

    private static void forEachFluidInTag(ResourceLocation tag, Set<Node> into) {
        TagKey<Fluid> key = TagKey.create(Registries.FLUID, tag);
        BuiltInRegistries.FLUID.getTag(key).ifPresent(holders -> {
            for (Holder<Fluid> holder : holders) {
                into.add(Node.of(holder.value()));
            }
        });
    }
}
