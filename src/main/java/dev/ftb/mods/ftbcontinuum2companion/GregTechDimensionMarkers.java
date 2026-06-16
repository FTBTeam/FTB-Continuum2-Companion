package dev.ftb.mods.ftbcontinuum2companion;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GregTechDimensionMarkers {
    private static final Logger LOGGER = LoggerFactory.getLogger(GregTechDimensionMarkers.class);
    private static final String GTCEU = "gtceu";
    private static final String MARKERS_CLASS = "com.gregtechceu.gtceu.common.data.GTDimensionMarkers";
    private static final String CONFIG_FILE = "continuum2-dimension-markers.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private GregTechDimensionMarkers() {
    }

    public static void register() {
        if (!ModList.get().isLoaded(GTCEU)) {
            return;
        }

        JsonArray entries = loadOrCreateConfig();
        if (entries == null) {
            return;
        }

        try {
            Method createAndRegister = Class.forName(MARKERS_CLASS)
                .getMethod("createAndRegister", ResourceKey.class, int.class, Supplier.class, Component.class);

            for (JsonElement element : entries) {
                registerOne(createAndRegister, element.getAsJsonObject());
            }
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Failed to register GregTech dimension markers", e);
        }
    }

    private static void registerOne(Method createAndRegister, JsonObject entry) {
        try {
            ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.parse(entry.get("dimension").getAsString()));
            int tier = entry.has("tier") ? entry.get("tier").getAsInt() : 1;
            ResourceLocation iconId = ResourceLocation.parse(
                entry.has("icon") ? entry.get("icon").getAsString() : "minecraft:barrier");
            Component name = Component.literal(
                entry.has("name") ? entry.get("name").getAsString() : dim.location().toString());

            Supplier<ItemLike> iconSupplier =
                () -> BuiltInRegistries.ITEM.getOptional(iconId).orElse(Items.BARRIER);

            createAndRegister.invoke(null, dim, tier, iconSupplier, name);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Skipping invalid dimension marker entry: {}", entry, e);
        }
    }

    private static JsonArray loadOrCreateConfig() {
        Path path = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);
        try {
            if (Files.notExists(path)) {
                Files.writeString(path, GSON.toJson(defaultConfig()));
                LOGGER.info("Created default dimension marker config at {}", path);
            }
            return GSON.fromJson(Files.readString(path), JsonArray.class);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not read dimension marker config {}", path, e);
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
