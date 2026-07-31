package dev.ftb.mods.ftbcontinuum2companion;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GregTechOreVeinLayers {
    private static final Logger LOGGER = LoggerFactory.getLogger(GregTechOreVeinLayers.class);
    private static final String GTCEU = "gtceu";
    private static final String LAYERS_CLASS = "com.gregtechceu.gtceu.api.data.worldgen.WorldGenLayers";
    private static final String CONFIG_FILE = "continuum2-ore-vein-dimensions.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private GregTechOreVeinLayers() {
    }

    public static void register() {
        if (!ModList.get().isLoaded(GTCEU)) {
            return;
        }
        NeoForge.EVENT_BUS.addListener(GregTechOreVeinLayers::onServerAboutToStart);
    }

    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        JsonObject config = loadOrCreateConfig();
        if (config == null) {
            return;
        }

        try {
            Class<?> layers = Class.forName(LAYERS_CLASS);
            Method getByName = layers.getMethod("getByName", String.class);
            Method getLevels = layers.getMethod("getLevels");
            Method setLevels = layers.getMethod("setLevels", Set.class);

            for (Map.Entry<String, JsonElement> entry : config.entrySet()) {
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(entry.getKey()));
                for (JsonElement layerName : entry.getValue().getAsJsonArray()) {
                    enableLayer(getByName, getLevels, setLevels, layerName.getAsString(), dim);
                }
            }
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[ore-layers] could not access GregTech WorldGenLayers", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void enableLayer(Method getByName, Method getLevels, Method setLevels, String layerName, ResourceKey<Level> dim) {
        try {
            Object layer = getByName.invoke(null, layerName);
            if (layer == null) {
                LOGGER.warn("[ore-layers] unknown world gen layer '{}'", layerName);
                return;
            }

            Set<ResourceKey<Level>> current = (Set<ResourceKey<Level>>) getLevels.invoke(layer);
            if (current.contains(dim)) {
                return;
            }

            Set<ResourceKey<Level>> updated = new HashSet<>(current);
            updated.add(dim);
            setLevels.invoke(layer, updated);
            LOGGER.info("[ore-layers] enabled layer '{}' for dimension {}", layerName, dim.location());
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[ore-layers] failed to enable layer '{}' for {}", layerName, dim.location(), e);
        }
    }

    private static JsonObject loadOrCreateConfig() {
        Path path = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);
        try {
            if (Files.notExists(path)) {
                Files.writeString(path, GSON.toJson(defaultConfig()));
                LOGGER.info("[ore-layers] created default config at {}", path);
            }
            return GSON.fromJson(Files.readString(path), JsonObject.class);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("[ore-layers] could not read config {}", path, e);
            return null;
        }
    }

    private static JsonObject defaultConfig() {
        JsonObject root = new JsonObject();
        JsonArray layers = new JsonArray();
        layers.add("stone");
        layers.add("deepslate");
        root.add("fossilslegacy:prehistory", layers);
        return root;
    }
}
