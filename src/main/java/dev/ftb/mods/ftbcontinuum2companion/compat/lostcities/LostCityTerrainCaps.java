package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import java.util.LinkedHashMap;
import java.util.Map;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.lost.BuildingInfo;

public final class LostCityTerrainCaps {
    private static final int CAPACITY = 1 << 18;

    private static final Map<ChunkCoord, long[]> CAPS = new LinkedHashMap<>(1 << 12, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ChunkCoord, long[]> eldest) {
            return size() > CAPACITY;
        }
    };

    private LostCityTerrainCaps() {}

    public static BuildingInfo.MinMax settle(ChunkCoord coord, BuildingInfo.MinMax computed) {
        long[] kept;
        synchronized (CAPS) {
            kept = CAPS.get(coord);
            if (kept == null) {
                CAPS.put(coord, new long[] {computed.min, computed.max});
                return computed;
            }
        }
        return new BuildingInfo.MinMax((int) kept[0], (int) kept[1]);
    }

    public static void clear() {
        synchronized (CAPS) {
            CAPS.clear();
        }
    }
}
