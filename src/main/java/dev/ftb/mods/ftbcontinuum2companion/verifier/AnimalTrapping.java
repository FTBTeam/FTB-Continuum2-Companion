package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.mojang.datafixers.util.Either;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootTable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AnimalTrapping {
    public static final ResourceLocation TYPE = ResourceLocation.parse("continuum2:trapping_loot");

    private static final String RECIPE_TYPE = "horsepowered:trapping";
    private static final Logger LOGGER = LoggerFactory.getLogger(AnimalTrapping.class);
    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    private AnimalTrapping() {}

    public static boolean isTrapping(ResourceLocation typeId) {
        return RECIPE_TYPE.equals(typeId.toString());
    }

    public static boolean addTo(
            List<GraphRecipe> parsed,
            RecipeHolder<?> holder,
            MinecraftServer server,
            Map<Node, MachineConditions.WorldNeed> worldNeeds) {
        Recipe<?> recipe = holder.value();
        Set<Node> bait = baitNodes(recipe);
        Set<Node> drops = entityDrops(recipe, server);
        if (bait.isEmpty() || drops.isEmpty()) {
            return false;
        }
        List<Set<Node>> inputs = new ArrayList<>();
        inputs.add(bait);
        Set<Node> dimensions = dimensionNodes(recipe, worldNeeds);
        if (!dimensions.isEmpty()) {
            inputs.add(dimensions);
        }
        if (read(recipe, "biome") instanceof Optional<?> biome
                && biome.isPresent()
                && biome.get() instanceof TagKey<?> tag) {
            TagKey<Biome> biomeTag = TagKey.create(Registries.BIOME, tag.location());
            Node node = MachineConditions.worldNode("biome_tag", biomeTag.location());
            worldNeeds.putIfAbsent(
                    node,
                    new MachineConditions.WorldNeed(null, Either.right(biomeTag), "biome tag #" + tag.location()));
            inputs.add(Set.of(node));
        }
        parsed.add(new GraphRecipe(holder.id(), TYPE, List.copyOf(inputs), Set.copyOf(drops)));
        return true;
    }

    private static Set<Node> dimensionNodes(Recipe<?> recipe, Map<Node, MachineConditions.WorldNeed> worldNeeds) {
        Set<Node> nodes = new LinkedHashSet<>();
        if (read(recipe, "dimensions") instanceof List<?> dimensions) {
            for (Object entry : dimensions) {
                if (entry instanceof ResourceKey<?> key) {
                    ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, key.location());
                    Node node = MachineConditions.worldNode("dimension", key.location());
                    worldNeeds.putIfAbsent(
                            node, new MachineConditions.WorldNeed(dimension, null, "dimension " + key.location()));
                    nodes.add(node);
                }
            }
        }
        return nodes;
    }

    private static Set<Node> baitNodes(Recipe<?> recipe) {
        Set<Node> nodes = new LinkedHashSet<>();
        if (read(recipe, "bait") instanceof Ingredient ingredient) {
            for (ItemStack stack : ingredient.getItems()) {
                if (!stack.isEmpty()) {
                    nodes.add(Node.of(stack));
                }
            }
        }
        return nodes;
    }

    private static Set<Node> entityDrops(Recipe<?> recipe, MinecraftServer server) {
        Set<Node> drops = new LinkedHashSet<>();
        if (!(read(recipe, "entityId") instanceof ResourceLocation entityId)) {
            return drops;
        }
        Optional<EntityType<?>> entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(entityId);
        if (entityType.isEmpty()) {
            return drops;
        }
        ResourceKey<LootTable> key = entityType.get().getDefaultLootTable();
        if (key == null || key.location().equals(ResourceLocation.withDefaultNamespace("empty"))) {
            return drops;
        }
        try {
            LootTable table = server.reloadableRegistries().getLootTable(key);
            if (table != null && table != LootTable.EMPTY) {
                BlockLoot.collectDrops(table, drops);
            }
        } catch (Exception | LinkageError e) {
            report(e);
        }
        return drops;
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
            LOGGER.warn("[verifier] could not read animal trapping recipes; trapped drops stay invisible", e);
        }
    }
}
