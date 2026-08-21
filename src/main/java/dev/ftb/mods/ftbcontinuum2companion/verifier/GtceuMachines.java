package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class GtceuMachines {
    private static final Logger LOGGER = LoggerFactory.getLogger(GtceuMachines.class);

    private static volatile Map<ResourceLocation, Set<Node>> byType;

    private GtceuMachines() {
    }

    static void reset() {
        byType = null;
    }

    static Set<Node> machinesFor(ResourceLocation typeId) {
        Map<ResourceLocation, Set<Node>> map = byType;
        if (map == null) {
            map = build();
            byType = map;
        }
        return map.getOrDefault(typeId, Set.of());
    }

    private static Map<ResourceLocation, Set<Node>> build() {
        Map<ResourceLocation, Set<Node>> map = new HashMap<>();
        try {
            Class<?> registries = Class.forName("com.gregtechceu.gtceu.api.registry.GTRegistries");
            Field machinesField = registries.getField("MACHINES");
            Object machines = machinesField.get(null);
            if (!(machines instanceof Iterable<?> iterable)) {
                LOGGER.warn("[verifier] GTRegistries.MACHINES is not iterable, skipping machine gating");
                return Map.of();
            }
            Method getRecipeTypes = null;
            Method getItem = null;
            Field registryName = null;
            for (Object definition : iterable) {
                if (definition == null) {
                    continue;
                }
                if (getRecipeTypes == null) {
                    getRecipeTypes = definition.getClass().getMethod("getRecipeTypes");
                    getItem = definition.getClass().getMethod("getItem");
                }
                Object types = getRecipeTypes.invoke(definition);
                if (types == null || !types.getClass().isArray()) {
                    continue;
                }
                Object itemLike = getItem.invoke(definition);
                if (!(itemLike instanceof Item item)) {
                    continue;
                }
                Node node = Node.of(item);
                int length = Array.getLength(types);
                for (int i = 0; i < length; i++) {
                    Object type = Array.get(types, i);
                    if (type == null) {
                        continue;
                    }
                    if (registryName == null) {
                        registryName = type.getClass().getField("registryName");
                    }
                    Object id = registryName.get(type);
                    if (id instanceof ResourceLocation location) {
                        map.computeIfAbsent(location, k -> new LinkedHashSet<>()).add(node);
                    }
                }
            }
        } catch (Exception | LinkageError e) {
            LOGGER.error("[verifier] could not index GregTech machines by recipe type: {}", e.toString());
            return Map.of();
        }
        LOGGER.info("[verifier] indexed GregTech machines for {} recipe types", map.size());
        return Map.copyOf(map);
    }
}
