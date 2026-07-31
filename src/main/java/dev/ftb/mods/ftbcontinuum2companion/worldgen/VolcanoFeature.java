package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.material.Fluids;

public class VolcanoFeature extends Feature<VolcanoConfiguration> {
    public VolcanoFeature(Codec<VolcanoConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<VolcanoConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        VolcanoConfiguration config = ctx.config();
        BlockPos origin = ctx.origin();

        int cx = origin.getX();
        int cz = origin.getZ();
        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx, cz) - 1;
        if (surfaceY <= level.getMinBuildHeight() + 16) {
            return false;
        }
        BlockPos surfacePos = new BlockPos(cx, surfaceY, cz);
        if (!level.getFluidState(surfacePos).isEmpty() || !level.getFluidState(surfacePos.above()).isEmpty()) {
            return false;
        }

        ChunkPos chunk = new ChunkPos(origin);
        Bounds bounds = new Bounds(
            chunk.getMinBlockX() - 16, chunk.getMaxBlockX() + 16,
            chunk.getMinBlockZ() - 16, chunk.getMaxBlockZ() + 16);

        int baseRadius = config.baseRadius().sample(random);
        int height = config.height().sample(random);
        int craterRadius = Math.max(2, baseRadius / 4);
        int rimY = surfaceY + height;
        int craterFloorY = rimY - 3;
        int sphereRadius = config.lavaSphereRadius().sample(random);
        int sphereDepth = config.lavaSphereDepth().sample(random);
        int sphereY = Math.max(surfaceY - sphereDepth, level.getMinBuildHeight() + sphereRadius + 6);

        buildCone(level, random, config, cx, cz, surfaceY, baseRadius, height, rimY, bounds);
        placeLavaSphere(level, random, config, cx, sphereY, cz, sphereRadius, bounds);
        placeConduit(level, random, config, cx, cz, sphereY, craterFloorY);
        carveCrater(level, random, config, cx, cz, baseRadius, height, craterRadius, rimY, craterFloorY, bounds);
        placeAsh(level, random, config, cx, cz, baseRadius, bounds);
        return true;
    }

    private void buildCone(WorldGenLevel level, RandomSource random, VolcanoConfiguration config,
                           int cx, int cz, int surfaceY, int baseRadius, int height, int rimY, Bounds bounds) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -baseRadius - 1; dx <= baseRadius + 1; dx++) {
            for (int dz = -baseRadius - 1; dz <= baseRadius + 1; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                if (!bounds.contains(x, z)) {
                    continue;
                }
                double d = Math.sqrt(dx * dx + dz * dz);
                double edge = baseRadius + random.nextDouble() * 2.0 - 1.0;
                if (d > edge) {
                    continue;
                }
                int colTop = Math.min(rimY, rimY - (int) Math.round(d / baseRadius * height) + random.nextInt(2));
                int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                int bottom = Math.min(ground - 2, surfaceY - 2);
                for (int y = bottom; y <= colTop; y++) {
                    pos.set(x, y, z);
                    if (!level.getBlockState(pos).is(Blocks.BEDROCK)) {
                        this.setBlock(level, pos, config.cone().getState(random, pos));
                    }
                }
            }
        }
    }

    private void carveCrater(WorldGenLevel level, RandomSource random, VolcanoConfiguration config,
                             int cx, int cz, int baseRadius, int height, int craterRadius,
                             int rimY, int craterFloorY, Bounds bounds) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int outer = craterRadius + 2;
        for (int dx = -outer; dx <= outer; dx++) {
            for (int dz = -outer; dz <= outer; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                if (!bounds.contains(x, z)) {
                    continue;
                }
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= craterRadius) {
                    for (int y = craterFloorY + 1; y <= rimY + 1; y++) {
                        pos.set(x, y, z);
                        this.setBlock(level, pos, Blocks.AIR.defaultBlockState());
                    }
                    pos.set(x, craterFloorY, z);
                    this.setBlock(level, pos, config.lava().getState(random, pos));
                    level.scheduleTick(pos, Fluids.LAVA, 0);
                    pos.set(x, craterFloorY - 1, z);
                    this.setBlock(level, pos, config.vent().getState(random, pos));
                } else {
                    int top = rimY - (int) Math.round(d / baseRadius * height);
                    for (int y = top - 1; y <= top + 1; y++) {
                        pos.set(x, y, z);
                        if (level.getBlockState(pos).is(Blocks.AIR)) {
                            continue;
                        }
                        this.setBlock(level, pos, config.vent().getState(random, pos));
                    }
                }
            }
        }
    }

    private void placeAsh(WorldGenLevel level, RandomSource random, VolcanoConfiguration config,
                          int cx, int cz, int baseRadius, Bounds bounds) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int skirt = Math.max(3, baseRadius / 2);
        int outer = baseRadius + skirt;
        for (int dx = -outer; dx <= outer; dx++) {
            for (int dz = -outer; dz <= outer; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                if (!bounds.contains(x, z)) {
                    continue;
                }
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d <= baseRadius - 2 || d > outer) {
                    continue;
                }
                double p = d <= baseRadius ? 0.9 : 1.0 - (d - baseRadius) / skirt;
                if (random.nextDouble() > p) {
                    continue;
                }
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                pos.set(x, top, z);
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || !level.getFluidState(pos).isEmpty()) {
                    continue;
                }
                this.setBlock(level, pos, config.ash().getState(random, pos));
            }
        }
    }

    private void placeLavaSphere(WorldGenLevel level, RandomSource random, VolcanoConfiguration config,
                                 int cx, int sphereY, int cz, int radius, Bounds bounds) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        double shell = radius + 1.5;
        int extent = radius + 2;
        for (int dx = -extent; dx <= extent; dx++) {
            for (int dy = -extent; dy <= extent; dy++) {
                for (int dz = -extent; dz <= extent; dz++) {
                    int x = cx + dx;
                    int y = sphereY + dy;
                    int z = cz + dz;
                    if (!bounds.contains(x, z) || y <= level.getMinBuildHeight() + 2) {
                        continue;
                    }
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > shell) {
                        continue;
                    }
                    pos.set(x, y, z);
                    if (level.getBlockState(pos).is(Blocks.BEDROCK)) {
                        continue;
                    }
                    if (dist <= radius) {
                        this.setBlock(level, pos, config.lava().getState(random, pos));
                    } else {
                        this.setBlock(level, pos, config.cone().getState(random, pos));
                    }
                }
            }
        }
    }

    private void placeConduit(WorldGenLevel level, RandomSource random, VolcanoConfiguration config,
                              int cx, int cz, int sphereY, int craterFloorY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = sphereY; y < craterFloorY; y++) {
            pos.set(cx, y, cz);
            if (!level.getBlockState(pos).is(Blocks.BEDROCK)) {
                this.setBlock(level, pos, config.lava().getState(random, pos));
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    pos.set(cx + dx, y, cz + dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || !state.getFluidState().isEmpty() || state.canBeReplaced()) {
                        this.setBlock(level, pos, config.cone().getState(random, pos));
                    }
                }
            }
        }
    }

    private record Bounds(int minX, int maxX, int minZ, int maxZ) {
        boolean contains(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }
}
