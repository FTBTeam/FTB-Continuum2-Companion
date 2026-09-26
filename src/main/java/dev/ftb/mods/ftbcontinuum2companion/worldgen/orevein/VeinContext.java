package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public record VeinContext(
        long seed,
        int minBuildHeight,
        int maxBuildHeight,
        NormalNoise toggleNoise,
        NormalNoise ridgeNoiseA,
        NormalNoise ridgeNoiseB,
        NormalNoise dikeNoise) {
    public static VeinContext create(long seed, int minBuildHeight, int maxBuildHeight) {
        return new VeinContext(
                seed,
                minBuildHeight,
                maxBuildHeight,
                NormalNoise.create(new XoroshiroRandomSource(seed ^ 0x5EED0A11L), -8, 1.0, 1.0),
                NormalNoise.create(new XoroshiroRandomSource(seed ^ 0x2BA5E11L), -7, 1.0),
                NormalNoise.create(new XoroshiroRandomSource(seed ^ 0x7C0FFEEL), -7, 1.0),
                NormalNoise.create(new XoroshiroRandomSource(seed ^ 0xD11E5L), -2, 4.0));
    }

    public boolean insideBuildHeight(int y) {
        return y >= minBuildHeight && y < maxBuildHeight;
    }
}
