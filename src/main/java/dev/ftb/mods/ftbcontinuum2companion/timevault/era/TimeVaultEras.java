package dev.ftb.mods.ftbcontinuum2companion.timevault.era;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TimeVaultEras extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "time_vault_era";
    public static final String UNANCHORED_KEY = "continuum2.era.unanchored";

    private static final Logger LOGGER = LoggerFactory.getLogger(TimeVaultEras.class);
    private static final Gson GSON = new Gson();

    private static volatile List<Era> eras = List.of();
    private static volatile int generation;

    public TimeVaultEras() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Era> byId = new LinkedHashMap<>();
        files.entrySet().stream()
            .sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)))
            .forEach(entry -> Era.CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                .resultOrPartial(error -> LOGGER.error("[timevault] could not parse era {}: {}", entry.getKey(), error))
                .ifPresent(era -> byId.put(era.id(), era)));

        List<Era> parsed = new ArrayList<>(byId.values());
        parsed.sort(Comparator.comparingInt(Era::order));
        eras = List.copyOf(parsed);
        generation++;
        LOGGER.info("[timevault] loaded {} eras: {}", eras.size(), eras.stream().map(Era::id).toList());
    }

    public static List<Era> all() {
        return eras;
    }

    public static int generation() {
        return generation;
    }

    public static Optional<Era> byId(@Nullable String id) {
        if (id == null) {
            return Optional.empty();
        }
        return eras.stream().filter(era -> era.id().equals(id)).findFirst();
    }

    /**
     * Resolution order per the design plan: excluded_dimensions, exact dimensions,
     * dimension_patterns, then dimension_types. Anything unmatched is unanchored.
     */
    public static Optional<Era> eraFor(Level level) {
        ResourceLocation dimension = level.dimension().location();
        ResourceLocation dimensionType = level.dimensionTypeRegistration().unwrapKey()
            .map(ResourceKey::location)
            .orElse(null);
        return eraFor(dimension, dimensionType);
    }

    public static Optional<Era> eraFor(ResourceLocation dimension, @Nullable ResourceLocation dimensionType) {
        List<Era> candidates = eras.stream().filter(era -> !era.isExcluded(dimension)).toList();

        for (Era era : candidates) {
            if (era.matchesExactly(dimension)) {
                return Optional.of(era);
            }
        }
        for (Era era : candidates) {
            if (era.matchesPattern(dimension)) {
                return Optional.of(era);
            }
        }
        if (dimensionType != null) {
            for (Era era : candidates) {
                if (era.matchesType(dimensionType)) {
                    return Optional.of(era);
                }
            }
        }
        return Optional.empty();
    }

    public static ResourceKey<DimensionType> dimensionTypeKey(Level level) {
        return level.dimensionTypeRegistration().unwrapKey()
            .orElse(ResourceKey.create(Registries.DIMENSION_TYPE, ResourceLocation.withDefaultNamespace("overworld")));
    }

    /**
     * An item recorded as {@code itemEra} is visible in {@code vaultEra} when the item
     * originates no later than the era being viewed from.
     */
    public static boolean visibleIn(@Nullable Era itemEra, @Nullable Era vaultEra) {
        if (vaultEra == null) {
            return false;
        }
        if (itemEra == null) {
            return true;
        }
        return itemEra.order() <= vaultEra.order();
    }

    /**
     * The "never reduce visibility" invariant: a recorded era may only ever move earlier.
     */
    public static String minEra(@Nullable String recorded, @Nullable String current) {
        if (recorded == null) {
            return current;
        }
        if (current == null) {
            return recorded;
        }
        Optional<Era> a = byId(recorded);
        Optional<Era> b = byId(current);
        if (a.isEmpty()) {
            return current;
        }
        if (b.isEmpty()) {
            return recorded;
        }
        return a.get().order() <= b.get().order() ? recorded : current;
    }
}
