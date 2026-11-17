package dev.ftb.mods.ftbcontinuum2companion.compat.lostcities;

import mcjty.lostcities.worldgen.ChunkDriver;
import mcjty.lostcities.worldgen.LostCityTerrainFeature;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.lost.Transform;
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
    private static final ResourceLocation CRUDE = ResourceLocation.fromNamespaceAndPath("oritech", "still_oil_block");
    private static final int CENTER = 8;
    private static final int RISER_X = 5;
    private static final int RISER_Z = 5;
    private static final double RADIUS_XZ = 5.0;
    private static final double RADIUS_Y = 4.0;
    private static final double SHELL = 1.5;
    private static final double WOBBLE = 0.25;
    private static final int COVER = 6;
    private static final int FLOOR_MARGIN = 6;

    private LostCityOilReservoirs() {}

    public static void place(
            LostCityTerrainFeature feature,
            BuildingInfo info,
            Building building,
            int lowestLevel,
            Transform transform) {
        if (!PLATFORM.equals(building.getName())) return;
        Block crude = BuiltInRegistries.BLOCK.get(CRUDE);
        if (crude == Blocks.AIR) return;
        BlockState oil = crude.defaultBlockState();
        ChunkDriver driver = feature.getDriver();
        int minY = driver.getPrimer().getMinBuildHeight();
        int riserX = transform.rotateX(RISER_X, RISER_Z);
        int riserZ = transform.rotateZ(RISER_X, RISER_Z);
        int seabed = findSeabed(driver, riserX, riserZ, lowestLevel - 1, minY);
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

        for (int x = Math.min(riserX, CENTER); x <= Math.max(riserX, CENTER); x++) {
            driver.current(x, centerY, riserZ).block(oil);
        }
        for (int z = Math.min(riserZ, CENTER); z <= Math.max(riserZ, CENTER); z++) {
            driver.current(CENTER, centerY, z).block(oil);
        }

        int top = isOpen(driver.current(riserX, seabed + 1, riserZ).getBlock()) ? seabed - 1 : seabed;
        for (int y = centerY + 1; y <= top; y++) {
            driver.current(riserX, y, riserZ).block(oil);
            seal(driver, riserX + 1, y, riserZ, oil);
            seal(driver, riserX - 1, y, riserZ, oil);
            seal(driver, riserX, y, riserZ + 1, oil);
            seal(driver, riserX, y, riserZ - 1, oil);
        }
    }

    private static int findSeabed(ChunkDriver driver, int x, int z, int startY, int minY) {
        BlockState riser = driver.current(x, startY, z).getBlock();
        for (int y = startY; y > minY; y--) {
            BlockState state = driver.current(x, y, z).getBlock();
            if (isOpen(state) || state == riser) continue;
            return y;
        }
        return Integer.MIN_VALUE;
    }

    private static void seal(ChunkDriver driver, int x, int y, int z, BlockState oil) {
        BlockState state = driver.current(x, y, z).getBlock();
        if (state != oil && isOpen(state)) {
            driver.block(rock(y));
        }
    }

    private static boolean isOpen(BlockState state) {
        return state.isAir() || !state.getFluidState().isEmpty();
    }

    private static BlockState rock(int y) {
        return y < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }
}
