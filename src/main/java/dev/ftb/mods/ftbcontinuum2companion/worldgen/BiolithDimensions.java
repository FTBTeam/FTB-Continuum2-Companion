package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.lang.reflect.InvocationTargetException;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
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

    private BiolithDimensions() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(BiolithDimensions::onServerAboutToStart);
    }

    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        if (!ModList.get().isLoaded("biolith")) {
            return;
        }
        Holder<?> overworldType = event.getServer()
                .registryAccess()
                .registryOrThrow(Registries.DIMENSION_TYPE)
                .getHolderOrThrow(BuiltinDimensionTypes.OVERWORLD);
        Registry<LevelStem> stems = event.getServer().registryAccess().registryOrThrow(Registries.LEVEL_STEM);
        for (String id : CompanionConfig.biolithOverworldDimensions()) {
            ResourceLocation location = ResourceLocation.tryParse(id);
            if (location == null) {
                LOGGER.warn("Invalid dimension id in biolith.overworld_type_dimensions: {}", id);
                continue;
            }
            LevelStem stem = stems.get(ResourceKey.create(Registries.LEVEL_STEM, location));
            if (stem == null) {
                continue;
            }
            BiomeSource source = stem.generator().getBiomeSource();
            try {
                source.getClass()
                        .getMethod("biolith$setDimensionType", Holder.class)
                        .invoke(source, overworldType);
                LOGGER.info("Registered {} biome source with Biolith as overworld-type", location);
            } catch (ReflectiveOperationException e) {
                Throwable cause =
                        e instanceof InvocationTargetException ite && ite.getCause() != null ? ite.getCause() : e;
                LOGGER.warn("Could not register {} with Biolith", location, cause);
            }
        }
    }
}
