package dev.ftb.mods.ftbcontinuum2companion;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.registries.RegisterEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GregTechDimensionMarkers {
    private static final Logger LOGGER = LoggerFactory.getLogger(GregTechDimensionMarkers.class);
    private static final String GTCEU = "gtceu";
    private static final String REGISTRIES_CLASS = "com.gregtechceu.gtceu.api.registry.GTRegistries";
    private static final String MARKER_CLASS = "com.gregtechceu.gtceu.api.data.DimensionMarker";
    private static final String CONFIG_FILE = "continuum2-dimension-markers.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static ResourceKey<? extends Registry<?>> markerRegistryKey;
    private static Constructor<?> markerConstructor;

    private GregTechDimensionMarkers() {
    }

    @SuppressWarnings("unchecked")
    public static void register(IEventBus modBus) {
        if (!ModList.get().isLoaded(GTCEU)) {
            LOGGER.info("[markers] GTCEU not present; skipping dimension markers");
            return;
        }

        try {
            markerRegistryKey = (ResourceKey<? extends Registry<?>>)
                Class.forName(REGISTRIES_CLASS).getField("DIMENSION_MARKER_REGISTRY").get(null);
            markerConstructor = Class.forName(MARKER_CLASS)
                .getConstructor(int.class, Supplier.class, Component.class);
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[markers] GregTech dimension marker API not found; skipping", e);
            return;
        }

        modBus.addListener(GregTechDimensionMarkers::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(markerRegistryKey)) {
            return;
        }

        JsonArray entries = loadOrCreateConfig();
        if (entries == null) {
            return;
        }

        LOGGER.info("[markers] registering {} dimension marker(s) directly into {}", entries.size(),
            markerRegistryKey.location());
        for (JsonElement element : entries) {
            registerOne(event, element.getAsJsonObject());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerOne(RegisterEvent event, JsonObject entry) {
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

    private static JsonArray loadOrCreateConfig() {
        Path path = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);
        try {
            if (Files.notExists(path)) {
                Files.writeString(path, GSON.toJson(defaultConfig()));
                LOGGER.info("[markers] created default dimension marker config at {}", path);
            }
            return GSON.fromJson(Files.readString(path), JsonArray.class);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("[markers] could not read dimension marker config {}", path, e);
            return null;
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
