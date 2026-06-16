package dev.ftb.mods.ftbcontinuum2companion;

import java.lang.reflect.Method;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import net.neoforged.fml.ModList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GregTechDimensionMarkers {
    private static final Logger LOGGER = LoggerFactory.getLogger(GregTechDimensionMarkers.class);
    private static final String GTCEU = "gtceu";
    private static final String MARKERS_CLASS = "com.gregtechceu.gtceu.common.data.GTDimensionMarkers";

    private GregTechDimensionMarkers() {
    }

    public static void register() {
        if (!ModList.get().isLoaded(GTCEU)) {
            return;
        }

        try {
            Method createAndRegister = Class.forName(MARKERS_CLASS)
                .getMethod("createAndRegister", ResourceKey.class, int.class, Supplier.class, Component.class);

            createAndRegister.invoke(null,
                dimension("fossilslegacy", "prehistory"), 1, icon(Blocks.BONE_BLOCK),
                Component.translatable("continuum2.dimension_marker.prehistory"));

            createAndRegister.invoke(null,
                dimension("lostcities", "lostcity"), 2, icon(Blocks.CRACKED_STONE_BRICKS),
                Component.translatable("continuum2.dimension_marker.lost_city"));
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Failed to register GregTech dimension markers", e);
        }
    }

    private static ResourceKey<Level> dimension(String namespace, String path) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    private static Supplier<ItemLike> icon(ItemLike item) {
        return () -> item;
    }
}
