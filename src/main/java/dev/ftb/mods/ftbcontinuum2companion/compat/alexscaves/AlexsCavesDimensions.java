package dev.ftb.mods.ftbcontinuum2companion.compat.alexscaves;

import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationConfig;
import com.github.alexmodguy.alexscaves.server.config.BiomeGenerationNoiseCondition;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeMapHolder;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRarity;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.level.biome.MultiNoiseBiomeSourceAccessor;
import com.github.alexmodguy.alexscaves.server.misc.VoronoiGenerator;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

public final class AlexsCavesDimensions {
    private AlexsCavesDimensions() {}

    public static void bind(ServerLevel level) {
        BiomeSource source = level.getChunkSource().getGenerator().getBiomeSource();
        long seed = level.getSeed();
        if (source instanceof MultiNoiseBiomeSourceAccessor accessor) {
            accessor.setLastSampledSeed(seed);
            accessor.setLastSampledDimension(level.dimension());
        }
        if (source instanceof AlexsCavesBiomeSource bindable) {
            bindable.continuum2$bindLevel(level.dimension(), seed);
        }
    }

    public static Holder<Biome> pick(
            ResourceKey<Level> dimension, long seed, int x, int y, int z, Climate.Sampler sampler) {
        if (dimension == null || Level.OVERWORLD.equals(dimension) || !ACBiomeMapHolder.isInitialized()) {
            return null;
        }
        Map<ResourceKey<Biome>, Holder<Biome>> biomes = ACBiomeMapHolder.getBiomeMap();
        if (biomes == null || biomes.isEmpty()) {
            return null;
        }
        VoronoiGenerator.VoronoiInfo info = ACBiomeRarity.getRareBiomeInfoForQuad(seed, x, z);
        if (info == null) {
            return null;
        }
        int offset = ACBiomeRarity.getRareBiomeOffsetId(info);
        Climate.TargetPoint point = sampler.sample(x, y, z);
        float depth = Climate.unquantizeCoord(point.depth());
        for (Map.Entry<ResourceKey<Biome>, BiomeGenerationNoiseCondition> entry :
                BiomeGenerationConfig.getBiomesSnapshot().entrySet()) {
            BiomeGenerationNoiseCondition condition = entry.getValue();
            if (condition.getRarityOffset() != offset || !condition.test(x, y, z, depth, sampler, dimension, info)) {
                continue;
            }
            if (entry.getKey() == ACBiomeRegistry.ABYSSAL_CHASM
                    && Climate.unquantizeCoord(point.continentalness()) > -0.5F) {
                continue;
            }
            Holder<Biome> biome = biomes.get(entry.getKey());
            if (biome != null) {
                return biome;
            }
        }
        return null;
    }
}
