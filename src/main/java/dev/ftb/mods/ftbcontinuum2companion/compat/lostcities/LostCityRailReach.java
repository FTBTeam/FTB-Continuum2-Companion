package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.BuildingInfo;

public final class LostCityRailReach {
    private LostCityRailReach() {}

    public static boolean betweenCities(
            ChunkCoord node, ChunkCoord probe, IDimensionInfo dimension, LostCityProfile profile) {
        int reach = CompanionConfig.railwayCityReach();
        if (reach <= 0
                || !profile.RAILWAYS_CAN_END
                || probe.chunkZ() != node.chunkZ()
                || probe.chunkX() == node.chunkX()) {
            return false;
        }
        return cityWithin(probe, 1, reach, dimension, profile) && cityWithin(probe, -1, reach, dimension, profile);
    }

    private static boolean cityWithin(
            ChunkCoord node, int direction, int reach, IDimensionInfo dimension, LostCityProfile profile) {
        int spacing = Math.max(1, profile.RAILWAY_SPACING_EAST_WEST);
        int step = Math.max(1, spacing / 2);
        int rows = profile.RAILWAY_SPACING_NORTH_SOUTH;
        int[] offsets = {0, -rows, rows};
        for (int distance = step; distance <= reach * spacing; distance += step) {
            for (int dz : offsets) {
                if (BuildingInfo.isCityRaw(node.offset(direction * distance, dz), dimension, profile)) {
                    return true;
                }
            }
        }
        return false;
    }
}
