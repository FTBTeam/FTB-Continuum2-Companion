package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BiolithDimensions {
    private static final Logger LOGGER = LoggerFactory.getLogger(BiolithDimensions.class);

    private static final ResourceKey<LevelStem> PREHISTORIC =
        ResourceKey.create(Registries.LEVEL_STEM, ResourceLocation.fromNamespaceAndPath("ftb", "prehistoric"));

    private BiolithDimensions() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(BiolithDimensions::onServerAboutToStart);
    }

    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        if (!ModList.get().isLoaded("biolith")) {
            return;
        }
        LevelStem stem = event.getServer().registryAccess().registryOrThrow(Registries.LEVEL_STEM).get(PREHISTORIC);
        if (stem == null) {
            return;
        }
        Holder<?> overworldType = event.getServer().registryAccess()
            .registryOrThrow(Registries.DIMENSION_TYPE)
            .getHolderOrThrow(BuiltinDimensionTypes.OVERWORLD);
        BiomeSource source = stem.generator().getBiomeSource();
        try {
            source.getClass().getMethod("biolith$setDimensionType", Holder.class).invoke(source, overworldType);
            LOGGER.info("Registered {} biome source with Biolith as overworld-type", PREHISTORIC.location());
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Could not register {} with Biolith: {}", PREHISTORIC.location(), e.toString());
        }
    }
}
