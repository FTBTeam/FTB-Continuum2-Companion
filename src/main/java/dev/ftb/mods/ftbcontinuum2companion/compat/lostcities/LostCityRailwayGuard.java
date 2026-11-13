package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRails.RailCell;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;

public final class LostCityRailwayGuard {
    private static final int RAIL_TOP = 24;

    private LostCityRailwayGuard() {}

    public static boolean crossesRailway(WorldGenLevel level, BlockPos origin, int reach) {
        if (!LostCityRails.available() || !LostCityRails.isLostCityLevel(level.getLevel())) {
            return false;
        }
        int x0 = (origin.getX() - reach) >> 4;
        int x1 = (origin.getX() + reach) >> 4;
        int z0 = (origin.getZ() - reach) >> 4;
        int z1 = (origin.getZ() + reach) >> 4;
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                Optional<RailCell> cell = LostCityRails.cell(level.getLevel(), cx, cz);
                if (cell.isPresent()
                        && origin.getY() + reach >= cell.get().y()
                        && origin.getY() - reach <= cell.get().y() + RAIL_TOP) {
                    return true;
                }
            }
        }
        return false;
    }
}
