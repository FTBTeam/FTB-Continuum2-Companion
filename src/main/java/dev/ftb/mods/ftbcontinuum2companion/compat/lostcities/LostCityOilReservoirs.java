package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import mcjty.lostcities.worldgen.ChunkDriver;
import mcjty.lostcities.worldgen.LostCityTerrainFeature;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.lost.cityassets.Building;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

public final class LostCityOilReservoirs {
    private static final String PLATFORM = "ftb:offshore_platform";
    private static final ResourceLocation CRUDE =
            ResourceLocation.fromNamespaceAndPath("modern_industrialization", "crude_oil");
    private static final int CENTER = 8;
    private static final double RADIUS_XZ = 5.0;
    private static final double RADIUS_Y = 4.0;
    private static final double SHELL = 1.5;
    private static final double WOBBLE = 0.25;
    private static final int COVER = 6;
    private static final int FLOOR_MARGIN = 6;

    private LostCityOilReservoirs() {}

    public static void place(LostCityTerrainFeature feature, BuildingInfo info, Building building, int lowestLevel) {
        if (!PLATFORM.equals(building.getName())) return;
        Block crude = BuiltInRegistries.BLOCK.get(CRUDE);
        if (crude == Blocks.AIR) return;
        BlockState oil = crude.defaultBlockState();
        ChunkDriver driver = feature.getDriver();
        int minY = driver.getPrimer().getMinBuildHeight();
        int seabed = findSeabed(driver, lowestLevel - 1, minY);
        if (seabed == Integer.MIN_VALUE) return;

        int reachXZ = (int) Math.ceil(RADIUS_XZ * (1.0 + WOBBLE) + SHELL);
        int reachY = (int) Math.ceil(RADIUS_Y * (1.0 + WOBBLE) + SHELL);
        int centerY = seabed - COVER - reachY;
        if (centerY - reachY < minY + FLOOR_MARGIN) return;

        RandomSource random = RandomSource.create(
                feature.provider.getSeed() ^ info.coord.chunkX() * 341873128712L + info.coord.chunkZ() * 132897987541L);
        ImprovedNoise noise = new ImprovedNoise(random);

        for (int dx = -reachXZ; dx <= reachXZ; dx++) {
            for (int dz = -reachXZ; dz <= reachXZ; dz++) {
                int x = CENTER + dx;
                int z = CENTER + dz;
                if (x < 0 || x > 15 || z < 0 || z > 15) continue;
                for (int dy = -reachY; dy <= reachY; dy++) {
                    int y = centerY + dy;
                    double nx = dx / RADIUS_XZ;
                    double ny = dy / RADIUS_Y;
                    double nz = dz / RADIUS_XZ;
                    double distance = Math.sqrt(nx * nx + ny * ny + nz * nz);
                    double wobble = noise.noise(x * 0.3, y * 0.3, z * 0.3) * WOBBLE;
                    double inner = 1.0 + wobble;
                    double outer = inner + SHELL / RADIUS_Y;
                    if (distance <= inner) {
                        driver.current(x, y, z).block(oil);
                    } else if (distance <= outer) {
                        driver.current(x, y, z).block(rock(y));
                    }
                }
            }
        }

        for (int y = centerY + 1; y <= seabed; y++) {
            driver.current(CENTER, y, CENTER).block(oil);
            if (y < seabed) {
                seal(driver, CENTER + 1, y, CENTER, oil);
                seal(driver, CENTER - 1, y, CENTER, oil);
                seal(driver, CENTER, y, CENTER + 1, oil);
                seal(driver, CENTER, y, CENTER - 1, oil);
            }
        }
    }

    private static int findSeabed(ChunkDriver driver, int startY, int minY) {
        for (int y = startY; y > minY; y--) {
            BlockState state = driver.current(CENTER, y, CENTER).getBlock();
            if (!state.isAir() && state.getFluidState().isEmpty()) return y;
        }
        return Integer.MIN_VALUE;
    }

    private static void seal(ChunkDriver driver, int x, int y, int z, BlockState oil) {
        BlockState state = driver.current(x, y, z).getBlock();
        if (state != oil && (state.isAir() || !state.getFluidState().isEmpty())) {
            driver.block(rock(y));
        }
    }

    private static BlockState rock(int y) {
        return y < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }
}
