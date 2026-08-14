package dev.ftb.mods.ftbcontinuum2companion;

import java.lang.reflect.Constructor;
import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.RegisterEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GregTechDimensionMarkers {
    static final String GTCEU = "gtceu";

    private static final Logger LOGGER = LoggerFactory.getLogger(GregTechDimensionMarkers.class);
    private static final String REGISTRIES_CLASS = "com.gregtechceu.gtceu.api.registry.GTRegistries";
    private static final String MARKER_CLASS = "com.gregtechceu.gtceu.api.data.DimensionMarker";
    private static final String CONFIG_FILE = "continuum2-dimension-markers.json";

    private GregTechDimensionMarkers() {
    }

    @SuppressWarnings("unchecked")
    public static void register(IEventBus modBus) {
        if (!ModList.get().isLoaded(GTCEU)) {
            LOGGER.info("[markers] GTCEU not present; skipping dimension markers");
            return;
        }

        ResourceKey<? extends Registry<?>> markerRegistryKey;
        Constructor<?> markerConstructor;
        try {
            markerRegistryKey = (ResourceKey<? extends Registry<?>>)
                Class.forName(REGISTRIES_CLASS).getField("DIMENSION_MARKER_REGISTRY").get(null);
            markerConstructor = Class.forName(MARKER_CLASS)
                .getConstructor(int.class, Supplier.class, Component.class);
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[markers] GregTech dimension marker API not found; skipping", e);
            return;
        }

        modBus.addListener((RegisterEvent event) -> onRegister(event, markerRegistryKey, markerConstructor));
    }

    private static void onRegister(RegisterEvent event, ResourceKey<? extends Registry<?>> markerRegistryKey,
                                   Constructor<?> markerConstructor) {
        if (!event.getRegistryKey().equals(markerRegistryKey)) {
            return;
        }

        JsonArray entries = JsonConfigLoader.loadOrCreate(LOGGER, "[markers]", CONFIG_FILE,
            GregTechDimensionMarkers::defaultConfig, JsonArray.class);
        if (entries == null) {
            return;
        }

        LOGGER.info("[markers] registering {} dimension marker(s) directly into {}", entries.size(),
            markerRegistryKey.location());
        for (JsonElement element : entries) {
            registerOne(event, element.getAsJsonObject(), markerRegistryKey, markerConstructor);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerOne(RegisterEvent event, JsonObject entry,
                                    ResourceKey<? extends Registry<?>> markerRegistryKey,
                                    Constructor<?> markerConstructor) {
        try {
            ResourceLocation dim = ResourceLocation.parse(entry.get("dimension").getAsString());
            int tier = entry.has("tier") ? entry.get("tier").getAsInt() : 1;
            ResourceLocation iconId = ResourceLocation.parse(
                entry.has("icon") ? entry.get("icon").getAsString() : "minecraft:barrier");
            Component name = Component.literal(
                entry.has("name") ? entry.get("name").getAsString() : dim.toString());

            Supplier<ItemLike> iconSupplier = () -> {
                var item = BuiltInRegistries.ITEM.getOptional(iconId);
                if (item.isEmpty()) {
                    LOGGER.warn("[markers] icon item {} not found; using barrier", iconId);
                }
                return item.map(i -> (ItemLike) i).orElse(Items.BARRIER);
            };

            Object marker = markerConstructor.newInstance(tier, iconSupplier, name);
            Supplier<Object> markerSupplier = () -> marker;
            event.register((ResourceKey) markerRegistryKey, dim, markerSupplier);
            LOGGER.info("[markers] registered marker for {} (tier {}, icon {})", dim, tier, iconId);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[markers] skipping invalid dimension marker entry: {}", entry, e);
        }
    }

    private static JsonArray defaultConfig() {
        JsonArray array = new JsonArray();
        array.add(markerEntry("fossilslegacy:prehistory", 1, "minecraft:bone_block", "Prehistory"));
        array.add(markerEntry("lostcities:lostcity", 2, "minecraft:cracked_stone_bricks", "Lost City"));
        return array;
    }

    private static JsonObject markerEntry(String dimension, int tier, String icon, String name) {
        JsonObject object = new JsonObject();
        object.addProperty("dimension", dimension);
        object.addProperty("tier", tier);
        object.addProperty("icon", icon);
        object.addProperty("name", name);
        return object;
    }
}
