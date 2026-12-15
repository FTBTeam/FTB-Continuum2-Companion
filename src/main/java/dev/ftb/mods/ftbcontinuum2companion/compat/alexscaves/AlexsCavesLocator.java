package dev.ftb.mods.ftbcontinuum2companion.compat.alexscaves;

import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationConfig;
import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationNoiseCondition;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRarity;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.misc.VoronoiGenerator;
import dev.ftb.mods.ftbcontinuum2companion.mixin.compat.alexscaves.BiomeGenerationConditionAccessor;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AlexsCavesLocator {
    private static final int STEP = 64;
    private static final int MAX_RADIUS = 12000;
    private static final int SKIP_RADIUS = 500;

    private static final int Y_STEP = 16;

    private AlexsCavesLocator() {}

    public record Result(BlockPos pos, int samples) {}

    @Nullable
    public static Result find(ServerLevel level, BlockPos start, ResourceLocation biomeId, List<BlockPos> previous) {
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, biomeId);
        BiomeGenerationNoiseCondition condition =
                BiomeGenerationConfig.getBiomesSnapshot().get(key);
        if (condition == null || condition.isDisabledCompletely()) {
            return null;
        }
        List<String> dimensions = ((BiomeGenerationConditionAccessor) condition).continuum2$dimensions();
        ResourceKey<net.minecraft.world.level.Level> dimension = level.dimension();
        if (dimensions != null
                && !dimensions.isEmpty()
                && !dimensions.contains(dimension.location().toString())) {
            return null;
        }

        long seed = level.getSeed();
        Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
        Map<Vec3, Boolean> verifiedCells = new HashMap<>();
        BlockPos fallback = null;
        int samples = 0;

        for (int radius = 0; radius <= MAX_RADIUS; radius += STEP) {
            for (int dx = -radius; dx <= radius; dx += STEP) {
                for (int dz = -radius; dz <= radius; dz += STEP) {
                    if (radius > 0 && Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    samples++;
                    int x = start.getX() + dx;
                    int z = start.getZ() + dz;
                    VoronoiGenerator.VoronoiInfo info = ACBiomeRarity.getRareBiomeInfoForQuad(seed, x >> 2, z >> 2);
                    if (info == null || ACBiomeRarity.getRareBiomeOffsetId(info) != condition.getRarityOffset()) {
                        continue;
                    }
                    Vec3 center = ACBiomeRarity.getRareBiomeCenter(info);
                    if (center == null || nearPrevious(x, z, previous)) {
                        continue;
                    }
                    int spawn = condition.getDistanceFromSpawn();
                    long cx = (long) center.x * 4;
                    long cz = (long) center.z * 4;
                    if (cx * cx + cz * cz < (long) spawn * spawn) {
                        continue;
                    }
                    BlockPos candidate = new BlockPos(x, start.getY(), z);
                    boolean ok = verifiedCells.computeIfAbsent(
                            center, c -> generates(level, sampler, dimension, condition, key, info, x, z));
                    if (ok) {
                        return new Result(candidate, samples);
                    }
                    if (fallback == null) {
                        fallback = candidate;
                    }
                }
            }
        }
        return fallback == null ? null : new Result(fallback, samples);
    }

    private static boolean nearPrevious(int x, int z, List<BlockPos> previous) {
        for (BlockPos pos : previous) {
            long dx = pos.getX() - x;
            long dz = pos.getZ() - z;
            if (dx * dx + dz * dz < (long) SKIP_RADIUS * SKIP_RADIUS) {
                return true;
            }
        }
        return false;
    }

    private static boolean generates(
            ServerLevel level,
            Climate.Sampler sampler,
            ResourceKey<net.minecraft.world.level.Level> dimension,
            BiomeGenerationNoiseCondition condition,
            ResourceKey<Biome> key,
            VoronoiGenerator.VoronoiInfo info,
            int x,
            int z) {
        int qx = x >> 2;
        int qz = z >> 2;
        for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y += Y_STEP) {
            int qy = y >> 2;
            Climate.TargetPoint point = sampler.sample(qx, qy, qz);
            float depth = Climate.unquantizeCoord(point.depth());
            if (!condition.test(qx, qy, qz, depth, sampler, dimension, info)) {
                continue;
            }
            if (key == ACBiomeRegistry.ABYSSAL_CHASM && Climate.unquantizeCoord(point.continentalness()) > -0.5F) {
                continue;
            }
            return true;
        }
        return false;
    }
}
