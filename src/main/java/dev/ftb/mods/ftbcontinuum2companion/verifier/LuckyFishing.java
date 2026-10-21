package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.mojang.datafixers.util.Either;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForgeEventHandler;
import net.neoforged.neoforge.common.loot.AddTableLootModifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class LuckyFishing {
    static final ResourceLocation TYPE = ResourceLocation.parse("continuum2:fishing_loot");

    private static final ResourceLocation TABLE = ResourceLocation.parse("nautec:gameplay/lucky_fishing_zone");
    private static final ResourceLocation SKYBLOCK = ResourceLocation.parse("nautec:skyblock_option");
    private static final Set<Either<ResourceKey<Biome>, TagKey<Biome>>> WATERS =
            Set.of(Either.right(BiomeTags.IS_OCEAN), Either.right(BiomeTags.IS_RIVER));
    private static final Logger LOGGER = LoggerFactory.getLogger(LuckyFishing.class);
    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final AtomicBoolean REPORTED = new AtomicBoolean();
    private static final int MAX_DEPTH = 12;

    private LuckyFishing() {}

    static int addTo(
            List<GraphRecipe> parsed, MinecraftServer server, Map<Node, MachineConditions.WorldNeed> worldNeeds) {
        if (!ModList.get().isLoaded(TABLE.getNamespace())) {
            return 0;
        }
        Set<Node> rods = new LinkedHashSet<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof FishingRodItem) {
                rods.add(Node.of(item));
            }
        }
        LootTable table = table(server, ResourceKey.create(Registries.LOOT_TABLE, TABLE));
        if (rods.isEmpty() || table == null) {
            return 0;
        }
        Map<ResourceLocation, Set<ResourceKey<Level>>> adders = adders();
        if (adders.isEmpty()) {
            LOGGER.info("[verifier] no loot modifier adds {}, so NauTec lucky fishing zones catch nothing", TABLE);
            return 0;
        }
        Map<Set<Either<ResourceKey<Biome>, TagKey<Biome>>>, Set<Node>> groups = new LinkedHashMap<>();
        Set<ResourceLocation> seen = new HashSet<>();
        seen.add(TABLE);
        expand(server, table, null, groups, new HashSet<>(seen), seen, 0);
        groups.values().forEach(drops -> drops.removeAll(rods));
        groups.values().removeIf(Set::isEmpty);
        if (groups.isEmpty()) {
            return 0;
        }
        int added = 0;
        for (Map.Entry<ResourceLocation, Set<ResourceKey<Level>>> adder : adders.entrySet()) {
            ResourceLocation modifier = adder.getKey();
            Set<ResourceKey<Level>> excluded = adder.getValue();
            String kind = "fishing_zone/" + modifier.getNamespace() + "/" + modifier.getPath();
            ResourceLocation base = TABLE.withPrefix("fishing_loot/");
            if (adders.size() > 1) {
                base = base.withSuffix("/" + modifier.getNamespace() + "/" + modifier.getPath());
            }
            int catches = 0;
            for (Map.Entry<Set<Either<ResourceKey<Biome>, TagKey<Biome>>>, Set<Node>> group : groups.entrySet()) {
                Set<Node> places = new LinkedHashSet<>();
                for (Either<ResourceKey<Biome>, TagKey<Biome>> biome : group.getKey()) {
                    Node node = biome.map(
                            key -> MachineConditions.worldNode(kind + "/biome", key.location()),
                            tag -> MachineConditions.worldNode(kind + "/biome_tag", tag.location()));
                    String name = biome.map(key -> "biome " + key.location(), tag -> "biome tag #" + tag.location());
                    worldNeeds.putIfAbsent(
                            node,
                            new MachineConditions.WorldNeed(
                                    null, biome, name + " (NauTec lucky fishing zones, " + modifier + ")", excluded));
                    places.add(node);
                }
                parsed.add(new GraphRecipe(
                        base.withSuffix("/" + slug(group.getKey())),
                        TYPE,
                        List.of(rods, places),
                        Set.copyOf(group.getValue())));
                catches += group.getValue().size();
                added++;
            }
            LOGGER.info(
                    "[verifier] NauTec lucky fishing zones, added by {} outside {}, read as {} fishing recipe(s): {}"
                            + " rod(s), {} catch(es) across {} loot table(s)",
                    modifier,
                    excluded.stream().map(ResourceKey::location).toList(),
                    groups.size(),
                    rods.size(),
                    catches,
                    seen.size());
        }
        return added;
    }

    private static Map<ResourceLocation, Set<ResourceKey<Level>>> adders() {
        Map<ResourceLocation, Set<ResourceKey<Level>>> out = new LinkedHashMap<>();
        Object manager;
        try {
            Method method = NeoForgeEventHandler.class.getDeclaredMethod("getLootModifierManager");
            method.setAccessible(true);
            manager = method.invoke(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            report(e);
            return out;
        }
        if (manager == null || !(read(manager, "registeredLootModifiers") instanceof Map<?, ?> modifiers)) {
            return out;
        }
        for (Map.Entry<?, ?> entry : modifiers.entrySet()) {
            if (entry.getKey() instanceof ResourceLocation id
                    && entry.getValue() instanceof AddTableLootModifier modifier
                    && TABLE.equals(modifier.table().location())) {
                Set<ResourceKey<Level>> excluded = new LinkedHashSet<>();
                for (Object condition : conditions(modifier)) {
                    if (condition instanceof InvertedLootItemCondition inverted) {
                        dimensions(inverted.term(), excluded, 0);
                    }
                }
                out.put(id, Set.copyOf(excluded));
            }
        }
        return out;
    }

    private static void dimensions(@Nullable Object condition, Set<ResourceKey<Level>> out, int depth) {
        if (condition == null || depth > MAX_DEPTH) {
            return;
        }
        if (condition instanceof LocationCheck check) {
            check.predicate().flatMap(LocationPredicate::dimension).ifPresent(out::add);
            return;
        }
        if (condition instanceof AnyOfCondition && read(condition, "terms") instanceof Collection<?> terms) {
            for (Object term : terms) {
                dimensions(term, out, depth + 1);
            }
        }
    }

    private static void expand(
            MinecraftServer server,
            @Nullable Object node,
            @Nullable Set<Either<ResourceKey<Biome>, TagKey<Biome>>> where,
            Map<Set<Either<ResourceKey<Biome>, TagKey<Biome>>>, Set<Node>> out,
            Set<ResourceLocation> path,
            Set<ResourceLocation> seen,
            int depth) {
        if (node == null || depth > MAX_DEPTH) {
            return;
        }
        if (node instanceof Collection<?> collection) {
            for (Object child : collection) {
                expand(server, child, where, out, path, seen, depth + 1);
            }
            return;
        }
        for (Object condition : conditions(node)) {
            where = both(where, where(condition, 0));
        }
        if (where != null && where.isEmpty()) {
            return;
        }
        Set<Either<ResourceKey<Biome>, TagKey<Biome>>> here = where;
        if (read(node, "contents") instanceof Either<?, ?> either) {
            either.left().ifPresent(left -> {
                if (left instanceof ResourceKey<?> key && path.add(key.location())) {
                    seen.add(key.location());
                    expand(
                            server,
                            table(server, ResourceKey.create(Registries.LOOT_TABLE, key.location())),
                            here,
                            out,
                            path,
                            seen,
                            depth + 1);
                    path.remove(key.location());
                }
            });
            either.right().ifPresent(inline -> expand(server, inline, here, out, path, seen, depth + 1));
            return;
        }
        boolean branch = false;
        for (String field : new String[] {"pools", "entries", "children"}) {
            Object children = read(node, field);
            if (children != null) {
                branch = true;
                expand(server, children, here, out, path, seen, depth + 1);
            }
        }
        if (!branch) {
            BlockLoot.collectDrops(node, out.computeIfAbsent(here == null ? WATERS : here, k -> new LinkedHashSet<>()));
        }
    }

    @Nullable
    private static Set<Either<ResourceKey<Biome>, TagKey<Biome>>> where(@Nullable Object condition, int depth) {
        if (condition == null || depth > MAX_DEPTH) {
            return null;
        }
        if (condition instanceof LootItemCondition loot
                && SKYBLOCK.equals(BuiltInRegistries.LOOT_CONDITION_TYPE.getKey(loot.getType()))) {
            return Set.of();
        }
        if (condition instanceof LocationCheck check) {
            return check.predicate()
                    .flatMap(LocationPredicate::biomes)
                    .map(LuckyFishing::biomes)
                    .orElse(null);
        }
        if (condition instanceof AnyOfCondition && read(condition, "terms") instanceof Collection<?> terms) {
            Set<Either<ResourceKey<Biome>, TagKey<Biome>>> union = new LinkedHashSet<>();
            for (Object term : terms) {
                Set<Either<ResourceKey<Biome>, TagKey<Biome>>> one = where(term, depth + 1);
                if (one == null) {
                    return null;
                }
                union.addAll(one);
            }
            return union;
        }
        if (condition instanceof AllOfCondition && read(condition, "terms") instanceof Collection<?> terms) {
            Set<Either<ResourceKey<Biome>, TagKey<Biome>>> all = null;
            for (Object term : terms) {
                all = both(all, where(term, depth + 1));
            }
            return all;
        }
        return null;
    }

    @Nullable
    private static Set<Either<ResourceKey<Biome>, TagKey<Biome>>> both(
            @Nullable Set<Either<ResourceKey<Biome>, TagKey<Biome>>> outer,
            @Nullable Set<Either<ResourceKey<Biome>, TagKey<Biome>>> inner) {
        if (outer == null) {
            return inner;
        }
        if (inner == null) {
            return outer;
        }
        if (outer.isEmpty() || inner.isEmpty()) {
            return Set.of();
        }
        return inner;
    }

    private static Set<Either<ResourceKey<Biome>, TagKey<Biome>>> biomes(HolderSet<Biome> set) {
        Set<Either<ResourceKey<Biome>, TagKey<Biome>>> out = new LinkedHashSet<>();
        if (set.unwrapKey().isPresent()) {
            out.add(Either.right(set.unwrapKey().get()));
            return out;
        }
        for (Holder<Biome> holder : set) {
            holder.unwrapKey().ifPresent(key -> out.add(Either.left(key)));
        }
        return out;
    }

    private static Collection<?> conditions(Object owner) {
        Object value = read(owner, "conditions");
        if (value instanceof Object[] array) {
            return Arrays.asList(array);
        }
        if (value instanceof Collection<?> collection) {
            return collection;
        }
        return List.of();
    }

    private static String slug(Set<Either<ResourceKey<Biome>, TagKey<Biome>>> biomes) {
        Set<String> names = new TreeSet<>();
        for (Either<ResourceKey<Biome>, TagKey<Biome>> biome : biomes) {
            ResourceLocation id = biome.map(ResourceKey::location, TagKey::location);
            names.add(id.getNamespace() + "." + id.getPath().replace('/', '.'));
        }
        return String.join("_or_", names);
    }

    @Nullable
    private static LootTable table(MinecraftServer server, ResourceKey<LootTable> key) {
        try {
            LootTable table = server.reloadableRegistries().getLootTable(key);
            return table == LootTable.EMPTY ? null : table;
        } catch (Exception | LinkageError e) {
            report(e);
            return null;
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
            LOGGER.warn("[verifier] could not read the NauTec lucky fishing zone loot; its catches stay invisible", e);
        }
    }
}
