package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.annotation.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BlockLoot {
    public static final ResourceLocation TYPE = ResourceLocation.parse("continuum2:block_loot");

    private static final Logger LOGGER = LoggerFactory.getLogger(BlockLoot.class);
    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final AtomicBoolean REPORTED = new AtomicBoolean();
    private static final int MAX_DEPTH = 6;

    private BlockLoot() {
    }

    public static int addTo(List<GraphRecipe> parsed, MinecraftServer server) {
        int added = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceKey<LootTable> key = block.getLootTable();
            if (key == null || key.location().equals(ResourceLocation.withDefaultNamespace("empty"))) {
                continue;
            }
            ItemStack self = new ItemStack(block);
            if (self.isEmpty()) {
                continue;
            }
            LootTable table;
            try {
                table = server.reloadableRegistries().getLootTable(key);
            } catch (Exception | LinkageError e) {
                report(e);
                continue;
            }
            if (table == null || table == LootTable.EMPTY) {
                continue;
            }
            Set<Node> drops = new LinkedHashSet<>();
            collect(table, drops, 0);
            Node source = Node.of(self);
            drops.remove(source);
            if (drops.isEmpty()) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (id == null) {
                continue;
            }
            parsed.add(new GraphRecipe(id.withPrefix("block_loot/"), TYPE,
                List.of(Set.of(source)), Set.copyOf(drops)));
            added++;
        }
        return added;
    }

    static void collectDrops(@Nullable Object table, Set<Node> out) {
        collect(table, out, 0);
    }

    private static void addItem(@Nullable Object item, Set<Node> out) {
        Item value = null;
        if (item instanceof Holder<?> holder && holder.value() instanceof Item held) {
            value = held;
        } else if (item instanceof Item direct) {
            value = direct;
        } else if (item instanceof ResourceLocation id) {
            value = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        } else if (item instanceof String text) {
            ResourceLocation id = ResourceLocation.tryParse(text);
            value = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        }
        if (value == null) {
            return;
        }
        ItemStack stack = new ItemStack(value);
        if (!stack.isEmpty()) {
            out.add(Node.of(stack));
        }
    }

    private static void collect(@Nullable Object node, Set<Node> out, int depth) {
        if (node == null || depth > MAX_DEPTH) {
            return;
        }
        if (node instanceof Collection<?> collection) {
            for (Object child : collection) {
                collect(child, out, depth + 1);
            }
            return;
        }
        addItem(read(node, "item"), out);
        addItem(read(node, "name"), out);
        // `results` is not vanilla. Fossils and Archaeology's `loot_one_item_of_many_random` entry
        // holds its drops there, which is why scarab gems, fossils and relic scrap all read as
        // having no source while fossil ore drops them every time it is mined.
        for (String field : new String[] { "pools", "entries", "children", "terms", "results" }) {
            Object nested = read(node, field);
            if (nested != null) {
                collect(nested, out, depth + 1);
            }
        }
        if (node.getClass().isArray()) {
            int length = java.lang.reflect.Array.getLength(node);
            for (int i = 0; i < length && i < 64; i++) {
                collect(java.lang.reflect.Array.get(node, i), out, depth + 1);
            }
        }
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
            LOGGER.warn("[verifier] could not read block loot tables; mined drops stay invisible to the graph", e);
        }
    }
}
