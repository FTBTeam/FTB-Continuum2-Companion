package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.JsonConfigLoader;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DimensionMarkers {
    private static final Logger LOGGER = LoggerFactory.getLogger(DimensionMarkers.class);
    private static final String CONFIG_FILE = "continuum2-dimension-markers.json";

    public static final DeferredItem<Item> PREHISTORIC_MARKER =
            CompanionRegistries.ITEMS.registerSimpleItem("prehistoric_marker");
    public static final DeferredItem<Item> MODERN_MARKER =
            CompanionRegistries.ITEMS.registerSimpleItem("modern_marker");
    public static final DeferredItem<Item> FUTURE_HUB_MARKER =
            CompanionRegistries.ITEMS.registerSimpleItem("future_hub_marker");

    private static Map<ResourceLocation, DimensionMarker> markers;

    private DimensionMarkers() {}

    public static void init() {}

    public static DimensionMarker get(ResourceKey<Level> dimension) {
        return get(dimension.location());
    }

    public static DimensionMarker get(ResourceLocation dimension) {
        DimensionMarker marker = all().get(dimension);
        if (marker != null) {
            return marker;
        }
        return new DimensionMarker(DimensionMarker.MAX_TIER, () -> Items.BARRIER, dimensionName(dimension));
    }

    public static List<DimensionMarker> sorted(List<ResourceKey<Level>> dimensions) {
        return dimensions.stream()
                .map(DimensionMarkers::get)
                .sorted(Comparator.comparingInt(DimensionMarker::tier))
                .toList();
    }

    public static Component dimensionName(ResourceLocation dimension) {
        return Component.translatableWithFallback(
                dimension.toLanguageKey(Level.TRANSLATION_PREFIX), dimension.toString());
    }

    private static synchronized Map<ResourceLocation, DimensionMarker> all() {
        if (markers == null) {
            markers = load();
        }
        return markers;
    }

    private static Map<ResourceLocation, DimensionMarker> load() {
        Map<ResourceLocation, DimensionMarker> out = new LinkedHashMap<>();
        JsonArray entries = JsonConfigLoader.loadOrCreate(
                LOGGER, "[markers]", CONFIG_FILE, DimensionMarkers::defaults, JsonArray.class);
        if (entries == null) {
            entries = defaults();
        }
        for (JsonElement element : entries) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject entry = element.getAsJsonObject();
            ResourceLocation dimension = ResourceLocation.tryParse(
                    entry.has("dimension") ? entry.get("dimension").getAsString() : "");
            if (dimension == null) {
                LOGGER.warn("[markers] skipping dimension marker with no dimension: {}", entry);
                continue;
            }
            int tier = entry.has("tier") ? entry.get("tier").getAsInt() : 0;
            ResourceLocation iconId = ResourceLocation.tryParse(
                    entry.has("icon") ? entry.get("icon").getAsString() : "minecraft:barrier");
            Supplier<ItemLike> icon = () -> {
                Item item = iconId == null
                        ? null
                        : BuiltInRegistries.ITEM.getOptional(iconId).orElse(null);
                if (item == null) {
                    LOGGER.warn("[markers] icon item {} for {} is not registered, using a barrier", iconId, dimension);
                    return Items.BARRIER;
                }
                return item;
            };
            Component name =
                    entry.has("name") ? Component.literal(entry.get("name").getAsString()) : dimensionName(dimension);
            try {
                out.put(
                        dimension,
                        new DimensionMarker(Math.max(0, Math.min(DimensionMarker.MAX_TIER, tier)), icon, name));
            } catch (RuntimeException e) {
                LOGGER.warn("[markers] skipping invalid dimension marker entry: {}", entry, e);
            }
        }
        LOGGER.info("[markers] loaded {} dimension marker(s)", out.size());
        return out;
    }

    private static JsonArray defaults() {
        JsonArray array = new JsonArray();
        array.add(entry("ftb:prehistoric", 1, PREHISTORIC_MARKER.getId()));
        array.add(entry("ftb:modern", 2, MODERN_MARKER.getId()));
        array.add(entry("ftb:future_hub", 3, FUTURE_HUB_MARKER.getId()));
        array.add(entry("minecraft:overworld", 0, ResourceLocation.withDefaultNamespace("grass_block")));
        array.add(entry("minecraft:the_nether", 0, ResourceLocation.withDefaultNamespace("netherrack")));
        array.add(entry("minecraft:the_end", 0, ResourceLocation.withDefaultNamespace("end_stone")));
        return array;
    }

    private static JsonObject entry(String dimension, int tier, ResourceLocation icon) {
        JsonObject object = new JsonObject();
        object.addProperty("dimension", dimension);
        object.addProperty("tier", tier);
        object.addProperty("icon", icon.toString());
        return object;
    }
}
