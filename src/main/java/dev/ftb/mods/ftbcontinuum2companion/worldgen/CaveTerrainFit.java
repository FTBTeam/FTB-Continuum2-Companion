package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import java.util.function.IntBinaryOperator;

/** Terrain sampling shared by the cave placement check and its regression tests. */
public final class CaveTerrainFit {
    private static final int SAMPLE_STEP = 4;

    private CaveTerrainFit() {}

    public static boolean fits(int minX, int minZ, int maxX, int maxZ, int requiredY, IntBinaryOperator surfaceHeight) {
        // Check the far edges explicitly: a template's dimensions need not be multiples of four.
        if (surfaceHeight.applyAsInt(minX, minZ) < requiredY
                || surfaceHeight.applyAsInt(minX, maxZ) < requiredY
                || surfaceHeight.applyAsInt(maxX, minZ) < requiredY
                || surfaceHeight.applyAsInt(maxX, maxZ) < requiredY) {
            return false;
        }
        for (int x = minX; ; x = Math.min(x + SAMPLE_STEP, maxX)) {
            for (int z = minZ; ; z = Math.min(z + SAMPLE_STEP, maxZ)) {
                if (surfaceHeight.applyAsInt(x, z) < requiredY) {
                    return false;
                }
                if (z == maxZ) {
                    break;
                }
            }
            if (x == maxX) {
                return true;
            }
        }
    }
}
