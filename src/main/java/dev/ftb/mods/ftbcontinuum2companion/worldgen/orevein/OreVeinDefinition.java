package dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;

public record OreVeinDefinition(
        IntProvider clusterSize,
        float density,
        int weight,
        OreVeinLayer layer,
        List<ResourceKey<Level>> dimensionFilter,
        HeightRangePlacement heightRange,
        float discardChanceOnAirExposure,
        HolderSet<Biome> biomes,
        VeinGenerator generator,
        List<IndicatorDefinition> indicators,
        Optional<Integer> groundCover) {
    public static final Codec<OreVeinDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    IntProvider.NON_NEGATIVE_CODEC.fieldOf("cluster_size").forGetter(OreVeinDefinition::clusterSize),
                    Codec.floatRange(0.0F, 1.0F).fieldOf("density").forGetter(OreVeinDefinition::density),
                    Codec.intRange(0, Integer.MAX_VALUE).fieldOf("weight").forGetter(OreVeinDefinition::weight),
                    OreVeinLayer.CODEC.fieldOf("layer").forGetter(OreVeinDefinition::layer),
                    ResourceKey.codec(Registries.DIMENSION)
                            .listOf()
                            .fieldOf("dimension_filter")
                            .forGetter(OreVeinDefinition::dimensionFilter),
                    HeightRangePlacement.CODEC.fieldOf("height_range").forGetter(OreVeinDefinition::heightRange),
                    Codec.floatRange(0.0F, 1.0F)
                            .optionalFieldOf("discard_chance_on_air_exposure", 0.0F)
                            .forGetter(OreVeinDefinition::discardChanceOnAirExposure),
                    RegistryCodecs.homogeneousList(Registries.BIOME)
                            .optionalFieldOf("biomes", HolderSet.empty())
                            .forGetter(OreVeinDefinition::biomes),
                    VeinGenerator.CODEC.fieldOf("generator").forGetter(OreVeinDefinition::generator),
                    IndicatorDefinition.CODEC
                            .listOf()
                            .optionalFieldOf("indicators", List.of())
                            .forGetter(OreVeinDefinition::indicators),
                    Codec.intRange(0, 256).optionalFieldOf("ground_cover").forGetter(OreVeinDefinition::groundCover))
            .apply(instance, OreVeinDefinition::new));

    public boolean isForDimension(ResourceKey<Level> dimension) {
        return dimensionFilter.contains(dimension);
    }

    public boolean isForBiome(Holder<Biome> biome) {
        return biomes.size() == 0 || biomes.contains(biome);
    }

    public boolean canGenerate() {
        return weight > 0 && !dimensionFilter.isEmpty();
    }

    public int indicatorRadius() {
        int max = 0;
        for (IndicatorDefinition indicator : indicators) {
            max = Math.max(max, indicator.radius().getMaxValue());
        }
        return max;
    }
}
