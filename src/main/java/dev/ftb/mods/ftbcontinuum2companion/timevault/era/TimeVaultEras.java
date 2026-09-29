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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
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
    private static volatile Map<String, Era> erasById = Map.of();
    private static final Map<String, Optional<Era>> eraByDimension = new ConcurrentHashMap<>();
    private static final AtomicInteger generation = new AtomicInteger();

    public TimeVaultEras() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, Era> byId = new LinkedHashMap<>();
        files.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)))
                .forEach(entry -> Era.CODEC
                        .parse(JsonOps.INSTANCE, entry.getValue())
                        .resultOrPartial(
                                error -> LOGGER.error("[timevault] could not parse era {}: {}", entry.getKey(), error))
                        .ifPresent(era -> byId.put(era.id(), era)));

        List<Era> parsed = new ArrayList<>(byId.values());
        parsed.sort(Comparator.comparingInt(Era::order));
        eras = List.copyOf(parsed);
        erasById = Map.copyOf(byId);
        eraByDimension.clear();
        generation.incrementAndGet();
        LOGGER.info(
                "[timevault] loaded {} eras: {}",
                eras.size(),
                eras.stream().map(Era::id).toList());
    }

    public static List<Era> all() {
        return eras;
    }

    public static int generation() {
        return generation.get();
    }

    public static Optional<Era> byId(@Nullable String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(erasById.get(id));
    }

    public static Optional<Era> eraFor(Level level) {
        ResourceLocation dimension = level.dimension().location();
        ResourceLocation dimensionType = level.dimensionTypeRegistration()
                .unwrapKey()
                .map(ResourceKey::location)
                .orElse(null);
        return eraFor(dimension, dimensionType);
    }

    public static Optional<Era> eraFor(ResourceLocation dimension, @Nullable ResourceLocation dimensionType) {
        String key = dimensionType == null ? dimension.toString() : dimension + "|" + dimensionType;
        Optional<Era> cached = eraByDimension.get(key);
        if (cached != null) {
            return cached;
        }
        Optional<Era> resolved = resolveEra(eras, dimension, dimensionType);
        eraByDimension.put(key, resolved);
        return resolved;
    }

    public static Optional<Era> eraFor(List<Era> eras, Level level) {
        return resolveEra(
                eras,
                level.dimension().location(),
                level.dimensionTypeRegistration()
                        .unwrapKey()
                        .map(ResourceKey::location)
                        .orElse(null));
    }

    private static Optional<Era> resolveEra(
            List<Era> eras, ResourceLocation dimension, @Nullable ResourceLocation dimensionType) {
        for (Era era : eras) {
            if (!era.isExcluded(dimension) && era.matchesExactly(dimension)) {
                return Optional.of(era);
            }
        }
        for (Era era : eras) {
            if (!era.isExcluded(dimension) && era.matchesPattern(dimension)) {
                return Optional.of(era);
            }
        }
        if (dimensionType != null) {
            for (Era era : eras) {
                if (!era.isExcluded(dimension) && era.matchesType(dimensionType)) {
                    return Optional.of(era);
                }
            }
        }
        return Optional.empty();
    }

    public static ResourceKey<DimensionType> dimensionTypeKey(Level level) {
        return level.dimensionTypeRegistration()
                .unwrapKey()
                .orElse(ResourceKey.create(
                        Registries.DIMENSION_TYPE, ResourceLocation.withDefaultNamespace("overworld")));
    }

    public static boolean visibleIn(@Nullable Era itemEra, @Nullable Era vaultEra) {
        if (vaultEra == null) {
            return false;
        }
        if (itemEra == null) {
            return true;
        }
        return itemEra.order() <= vaultEra.order();
    }

    @Nullable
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
