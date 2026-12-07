package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import java.util.List;
import mcjty.lostcities.api.RailChunkType;
import net.minecraft.world.level.block.state.BlockState;

public final class LostCityTunnels {
    public static final String RAMP = "ftb:tunnel_down2";
    private static final int FLOOR_HEIGHT = 6;
    private static final int[] SHALLOW_STREETS = {12, 18};

    private LostCityTunnels() {}

    public static int trackCount(int rails) {
        return rails >= 1 ? 2 : rails;
    }

    public static List<String> rampParts(List<String> parts, int cityLevel, int railLevel) {
        if (parts.size() != 1 || !RAMP.equals(parts.get(0))) {
            return parts;
        }
        int street = (cityLevel - railLevel) * FLOOR_HEIGHT;
        for (int shallow : SHALLOW_STREETS) {
            if (street == shallow) {
                return List.of(RAMP + "_s" + shallow);
            }
        }
        return parts;
    }

    public static boolean isRamp(RailChunkType type) {
        return type == RailChunkType.GOING_DOWN_ONE_FROM_SURFACE
                || type == RailChunkType.GOING_DOWN_TWO_FROM_SURFACE
                || type == RailChunkType.GOING_DOWN_FURTHER;
    }

    public static int buildingClearance(int partLevel, RailChunkType type) {
        return isRamp(type) ? Integer.MAX_VALUE / 2 : partLevel;
    }

    public static boolean isTrack(Object state) {
        return state instanceof BlockState blockState && blockState.is(LostCityRailSites.TRACKS);
    }
}
