package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.lost.BuildingInfo;

public final class LostCityPostTodos {
    private static final ThreadLocal<BuildingInfo> GENERATING = new ThreadLocal<>();

    private LostCityPostTodos() {}

    public static void begin(BuildingInfo info) {
        GENERATING.set(info);
    }

    public static void end() {
        GENERATING.remove();
    }

    public static BuildingInfo generating(ChunkCoord coord) {
        BuildingInfo info = GENERATING.get();
        return info != null && info.coord.equals(coord) ? info : null;
    }
}
