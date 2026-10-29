package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.Criterion;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ArchieTrades {
    static final ResourceLocation TYPE = ResourceLocation.parse("ec_ad:archie_trade");

    private static final Logger LOGGER = LoggerFactory.getLogger(ArchieTrades.class);
    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final AtomicBoolean REPORTED = new AtomicBoolean();
    private static final int MAX_DEPTH = 16;

    private final MinecraftServer server;
    private final Map<ResourceLocation, Set<Node>> requirements = new HashMap<>();
    private final Set<ResourceLocation> unresolved = new TreeSet<>();
    private int gated;
    private int open;

    ArchieTrades(MinecraftServer server) {
        this.server = server;
    }

    static boolean isTrade(ResourceLocation typeId) {
        return TYPE.equals(typeId);
    }

    @Nullable
    GraphRecipe step(ResourceLocation id, Object recipe) {
        Set<Node> input = stackNodes(read(recipe, "input"));
        Set<Node> outputs = new LinkedHashSet<>();
        if (read(recipe, "output") instanceof List<?> list) {
            for (Object stack : list) {
                outputs.addAll(stackNodes(stack));
            }
        }
        if (input.isEmpty() || outputs.isEmpty()) {
            return null;
        }
        List<Set<Node>> inputs = new ArrayList<>();
        inputs.add(input);
        if (read(recipe, "addition") instanceof Optional<?> addition && addition.isPresent()) {
            Set<Node> extra = stackNodes(addition.get());
            if (!extra.isEmpty()) {
                inputs.add(extra);
            }
        }
        if (read(recipe, "requirement") instanceof Optional<?> requirement
                && requirement.isPresent()
                && requirement.get() instanceof ResourceLocation advancement) {
            Set<Node> creature = requirements.computeIfAbsent(advancement, this::creatureDrops);
            if (creature.isEmpty()) {
                unresolved.add(advancement);
                open++;
            } else {
                inputs.add(creature);
                gated++;
            }
        } else {
            open++;
        }
        return new GraphRecipe(id, TYPE, List.copyOf(inputs), Set.copyOf(outputs));
    }

    void logSummary() {
        if (gated == 0 && open == 0) {
            return;
        }
        LOGGER.info(
                "[verifier] Archie trades: {} gated on the creature their advancement names, read through that"
                        + " creature's own drops; {} run with no requirement",
                gated,
                open);
        if (!unresolved.isEmpty()) {
            LOGGER.warn(
                    "[verifier] {} Archie trade requirement(s) name no creature with drops, so those trades run"
                            + " ungated: {}",
                    unresolved.size(),
                    unresolved);
        }
    }

    private Set<Node> creatureDrops(ResourceLocation advancement) {
        AdvancementHolder holder = server.getAdvancements().get(advancement);
        if (holder == null) {
            return Set.of();
        }
        Set<EntityType<?>> entities = new LinkedHashSet<>();
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (Criterion<?> criterion : holder.value().criteria().values()) {
            Criterion.CODEC.encodeStart(ops, criterion).result().ifPresent(json -> collectEntities(json, entities, 0));
        }
        Set<Node> drops = new LinkedHashSet<>();
        for (EntityType<?> entity : entities) {
            drops.addAll(ownDrops(entity));
        }
        return Set.copyOf(drops);
    }

    private Set<Node> ownDrops(EntityType<?> entity) {
        ResourceKey<LootTable> key = entity.getDefaultLootTable();
        Set<Node> all = new LinkedHashSet<>();
        try {
            LootTable table = server.reloadableRegistries().getLootTable(key);
            if (table != null && table != LootTable.EMPTY) {
                BlockLoot.collectDrops(table, all);
            }
        } catch (Exception | LinkageError e) {
            report(e);
            return Set.of();
        }
        String namespace = BuiltInRegistries.ENTITY_TYPE.getKey(entity).getNamespace();
        Set<Node> own = new LinkedHashSet<>();
        for (Node node : all) {
            if (namespace.equals(node.id().getNamespace())) {
                own.add(node);
            }
        }
        return own.isEmpty() ? all : own;
    }

    private static void collectEntities(JsonElement json, Set<EntityType<?>> out, int depth) {
        if (json == null || depth > MAX_DEPTH) {
            return;
        }
        if (json instanceof JsonObject object) {
            object.entrySet().forEach(entry -> collectEntities(entry.getValue(), out, depth + 1));
        } else if (json instanceof JsonArray array) {
            array.forEach(element -> collectEntities(element, out, depth + 1));
        } else if (json instanceof JsonPrimitive primitive && primitive.isString()) {
            String text = primitive.getAsString();
            if (text.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(text.substring(1));
                if (tag != null) {
                    BuiltInRegistries.ENTITY_TYPE
                            .getTag(TagKey.create(Registries.ENTITY_TYPE, tag))
                            .ifPresent(set -> set.forEach(holder -> out.add(holder.value())));
                }
                return;
            }
            ResourceLocation id = ResourceLocation.tryParse(text);
            if (id != null && !id.equals(ResourceLocation.withDefaultNamespace("player"))) {
                BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(out::add);
            }
        }
    }

    private static Set<Node> stackNodes(@Nullable Object stack) {
        Object item = stack == null ? null : read(stack, "item");
        if (item instanceof Holder<?> holder) {
            item = holder.value();
        }
        if (!(item instanceof Item value)) {
            return Set.of();
        }
        ItemStack itemStack = new ItemStack(value);
        return itemStack.isEmpty() ? Set.of() : Set.of(Node.of(itemStack));
    }

    @Nullable
    private static Object read(Object owner, String name) {
        Class<?> type = owner.getClass();
        Field field = FIELDS.computeIfAbsent(type.getName() + "#" + name, k -> find(type, name));
        if (field == null) {
            return null;
        }
        try {
            return field.get(owner);
        } catch (Exception | LinkageError e) {
            report(e);
            return null;
        }
    }

    @Nullable
    private static Field find(Class<?> type, String name) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                continue;
            } catch (Exception | LinkageError e) {
                report(e);
                return null;
            }
        }
        return null;
    }

    private static void report(Throwable e) {
        if (REPORTED.compareAndSet(false, true)) {
            LOGGER.warn("[verifier] could not read Archie trades; they fall back to the generic reader", e);
        }
    }
}
