package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

public record VolcanoConfiguration(
    BlockStateProvider cone,
    BlockStateProvider ash,
    BlockStateProvider vent,
    BlockStateProvider lava,
    IntProvider baseRadius,
    IntProvider height,
    IntProvider lavaSphereRadius,
    IntProvider lavaSphereDepth
) implements FeatureConfiguration {
    public static final Codec<VolcanoConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        BlockStateProvider.CODEC.fieldOf("cone").forGetter(VolcanoConfiguration::cone),
        BlockStateProvider.CODEC.fieldOf("ash").forGetter(VolcanoConfiguration::ash),
        BlockStateProvider.CODEC.fieldOf("vent").forGetter(VolcanoConfiguration::vent),
        BlockStateProvider.CODEC.fieldOf("lava").forGetter(VolcanoConfiguration::lava),
        IntProvider.codec(4, 12).fieldOf("base_radius").forGetter(VolcanoConfiguration::baseRadius),
        IntProvider.codec(6, 32).fieldOf("height").forGetter(VolcanoConfiguration::height),
        IntProvider.codec(2, 6).fieldOf("lava_sphere_radius").forGetter(VolcanoConfiguration::lavaSphereRadius),
        IntProvider.codec(12, 48).fieldOf("lava_sphere_depth").forGetter(VolcanoConfiguration::lavaSphereDepth)
    ).apply(instance, VolcanoConfiguration::new));
}
