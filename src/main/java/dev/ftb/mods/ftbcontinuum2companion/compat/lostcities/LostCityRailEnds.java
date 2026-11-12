package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import java.util.List;
import mcjty.lostcities.api.RailChunkType;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.lost.Railway;

public final class LostCityRailEnds {
    public static final String SPLIT = "ftb:tunnel_3split";
    public static final String BEND = "ftb:tunnel_bend";

    private LostCityRailEnds() {}

    public static List<String> hallParts(
            List<String> parts, String base, BuildingInfo info, Railway.RailChunkInfo rail) {
        if (parts.size() != 1 || !parts.getFirst().equals(base)) {
            return parts;
        }
        String closed = closedSides(info.coord, info.provider, info.profile, rail.getType(), rail.getDirection());
        return closed.isEmpty() ? parts : List.of(base + "_closed_" + closed);
    }

    public static String closedSides(
            ChunkCoord coord,
            IDimensionInfo dimension,
            LostCityProfile profile,
            RailChunkType type,
            Railway.RailDirection direction) {
        boolean split = type == RailChunkType.THREE_SPLIT;
        if (!split && type != RailChunkType.DOUBLE_BEND) {
            return "";
        }
        int east = direction == Railway.RailDirection.EAST ? -1 : 1;
        StringBuilder closed = new StringBuilder();
        if (missing(coord.offset(0, -1), dimension, profile)) {
            closed.append('n');
        }
        if (missing(coord.offset(0, 1), dimension, profile)) {
            closed.append('s');
        }
        if (split && missing(coord.offset(east, 0), dimension, profile)) {
            closed.append('e');
        }
        if (missing(coord.offset(-east, 0), dimension, profile)) {
            closed.append('w');
        }
        return closed.toString();
    }

    private static boolean missing(ChunkCoord coord, IDimensionInfo dimension, LostCityProfile profile) {
        return Railway.getRailChunkType(coord, dimension, profile).getType() == RailChunkType.NONE;
    }
}
