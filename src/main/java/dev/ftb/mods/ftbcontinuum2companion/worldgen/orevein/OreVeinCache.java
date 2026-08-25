package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class OreVeinCache {
    public record CellKey(ResourceKey<Level> dimension, int cellX, int cellZ) {
    }

    private final Map<CellKey, Optional<GeneratedVein>> cells;

    public OreVeinCache(int capacity) {
        cells = new LinkedHashMap<>(64, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<CellKey, Optional<GeneratedVein>> eldest) {
                return size() > capacity;
            }
        };
    }

    public Optional<GeneratedVein> get(CellKey key, Supplier<Optional<GeneratedVein>> generator) {
        Optional<GeneratedVein> cached;
        synchronized (cells) {
            cached = cells.get(key);
        }
        if (cached != null) {
            return cached;
        }
        Optional<GeneratedVein> generated = generator.get();
        synchronized (cells) {
            Optional<GeneratedVein> race = cells.putIfAbsent(key, generated);
            return race != null ? race : generated;
        }
    }

    public void clear() {
        synchronized (cells) {
            cells.clear();
        }
    }
}
