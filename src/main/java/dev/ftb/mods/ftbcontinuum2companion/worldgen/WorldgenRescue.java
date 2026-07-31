package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WorldgenRescue {
    public static final Logger LOGGER = LoggerFactory.getLogger(WorldgenRescue.class);

    private static final java.util.concurrent.atomic.AtomicLong LIGHT_ISSUES = new java.util.concurrent.atomic.AtomicLong();

    private WorldgenRescue() {
    }

    public static void logLightDataIssue(String kind) {
        long n = LIGHT_ISSUES.incrementAndGet();
        if (n <= 5 || n % 10000 == 0) {
            LOGGER.warn("Tolerated {} on missing light data section (occurrence #{})", kind, n);
        }
    }

    public static Object stubFor(ResourceKey<? extends Registry<?>> registryKey) {
        if (registryKey.equals(Registries.CONFIGURED_FEATURE)) {
            return new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE);
        }
        if (registryKey.equals(Registries.PLACED_FEATURE)) {
            return new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE)), List.of());
        }
        return null;
    }
}
