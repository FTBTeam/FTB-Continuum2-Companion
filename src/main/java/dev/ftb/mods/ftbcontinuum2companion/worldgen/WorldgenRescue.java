package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import javax.annotation.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WorldgenRescue {
    public static final Logger LOGGER = LoggerFactory.getLogger(WorldgenRescue.class);

    private static final AtomicLong LIGHT_ISSUES = new AtomicLong();
    private static final AtomicLong ORE_INDICATOR_SKIPS = new AtomicLong();

    private WorldgenRescue() {
    }

    public static void logLightDataIssue(String kind) {
        logLightDataIssue(kind, null);
    }

    public static void logLightDataIssue(String kind, @Nullable Throwable cause) {
        long n = LIGHT_ISSUES.incrementAndGet();
        if (n <= 5 || n % 10000 == 0) {
            if (cause != null) {
                LOGGER.warn("Tolerated {} on missing light data section (occurrence #{})", kind, n, cause);
            } else {
                LOGGER.warn("Tolerated {} on missing light data section (occurrence #{})", kind, n);
            }
        }
    }

    public static void logOreIndicatorSkip(ChunkPos chunkPos, String message) {
        long n = ORE_INDICATOR_SKIPS.incrementAndGet();
        if (n <= 5 || n % 1000 == 0) {
            LOGGER.info("Skipped GTCEU ore indicators for chunk {} (occurrence #{}): {}", chunkPos, n, message);
        }
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public static <T> T stubFor(ResourceKey<? extends Registry<T>> registryKey) {
        if (registryKey.equals(Registries.CONFIGURED_FEATURE)) {
            return (T) new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE);
        }
        if (registryKey.equals(Registries.PLACED_FEATURE)) {
            return (T) new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE)), List.of());
        }
        return null;
    }
}
