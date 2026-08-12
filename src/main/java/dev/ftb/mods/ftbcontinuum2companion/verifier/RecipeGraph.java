package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import net.neoforged.neoforge.fluids.FluidStack;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RecipeGraph {
    private static final Logger LOGGER = LoggerFactory.getLogger(RecipeGraph.class);

    private static final int MAX_OBJECT_DEPTH = 5;

    private final List<GraphRecipe> recipes;
    private final Map<String, Integer> unreadableByType;
    private final int total;

    private RecipeGraph(List<GraphRecipe> recipes, Map<String, Integer> unreadableByType, int total) {
        this.recipes = recipes;
        this.unreadableByType = unreadableByType;
        this.total = total;
    }

    public List<GraphRecipe> recipes() {
        return recipes;
    }

    public Map<String, Integer> unreadableByType() {
        return unreadableByType;
    }

    public int total() {
        return total;
    }

    public int unreadable() {
        return unreadableByType.values().stream().mapToInt(Integer::intValue).sum();
    }

    public static RecipeGraph build(MinecraftServer server) {
        HolderLookup.Provider registries = server.registryAccess();
        List<GraphRecipe> parsed = new ArrayList<>();
        Map<String, Integer> unreadable = new TreeMap<>();
        int count = 0;

        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            count++;
            Recipe<?> recipe = holder.value();
            ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
            ResourceLocation typeId = type == null ? ResourceLocation.parse("minecraft:unknown") : type;

            List<Set<Node>> inputs = new ArrayList<>();
            Set<Node> outputs = new LinkedHashSet<>();

            readVanilla(recipe, registries, inputs, outputs);

            if (inputs.isEmpty() || outputs.isEmpty()) {
                readReflectively(recipe, inputs, outputs);
            }

            if (outputs.isEmpty()) {
                unreadable.merge(typeId.toString(), 1, Integer::sum);
                continue;
            }
            parsed.add(new GraphRecipe(holder.id(), typeId, List.copyOf(inputs), Set.copyOf(outputs)));
        }

        LOGGER.info("[verifier] built recipe graph: {} of {} recipes readable, {} unreadable types",
            parsed.size(), count, unreadable.size());
        return new RecipeGraph(List.copyOf(parsed), Map.copyOf(unreadable), count);
    }

    private static void readVanilla(Recipe<?> recipe, HolderLookup.Provider registries,
                                    List<Set<Node>> inputs, Set<Node> outputs) {
        try {
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (!ingredient.isEmpty()) {
                    inputs.add(nodesOf(ingredient));
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            ItemStack result = recipe.getResultItem(registries);
            if (result != null && !result.isEmpty()) {
                outputs.add(Node.of(result));
            }
        } catch (Throwable ignored) {
        }
    }

    private static Set<Node> nodesOf(Ingredient ingredient) {
        Set<Node> nodes = new LinkedHashSet<>();
        for (ItemStack stack : ingredient.getItems()) {
            if (!stack.isEmpty()) {
                nodes.add(Node.of(stack));
            }
        }
        return nodes;
    }

    private static void readReflectively(Recipe<?> recipe, List<Set<Node>> inputs, Set<Node> outputs) {
        Map<Object, Boolean> seen = new IdentityHashMap<>();
        for (Class<?> type = recipe.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                Bucket bucket = bucketFor(field.getName());
                if (bucket == Bucket.IGNORE) {
                    continue;
                }
                Object value = readField(field, recipe);
                if (value == null) {
                    continue;
                }
                if (bucket == Bucket.INPUT) {
                    List<Set<Node>> collected = new ArrayList<>();
                    collect(value, collected, null, 0, seen);
                    inputs.addAll(collected);
                } else {
                    Set<Node> collected = new LinkedHashSet<>();
                    collect(value, null, collected, 0, seen);
                    outputs.addAll(collected);
                }
            }
        }
    }

    private enum Bucket { INPUT, OUTPUT, IGNORE }

    private static Bucket bucketFor(String fieldName) {
        String name = fieldName.toLowerCase();
        if (name.contains("input") || name.contains("ingredient")) {
            return Bucket.INPUT;
        }
        if (name.contains("output") || name.contains("result")) {
            return Bucket.OUTPUT;
        }
        return Bucket.IGNORE;
    }

    private static Object readField(Field field, Object owner) {
        try {
            field.setAccessible(true);
            return field.get(owner);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void collect(Object value, List<Set<Node>> inputs, Set<Node> outputs,
                                int depth, Map<Object, Boolean> seen) {
        if (value == null || depth > MAX_OBJECT_DEPTH) {
            return;
        }
        if (value instanceof Ingredient ingredient) {
            Set<Node> nodes = nodesOf(ingredient);
            if (inputs != null) {
                inputs.add(nodes);
            } else if (outputs != null) {
                outputs.addAll(nodes);
            }
            return;
        }
        if (value instanceof ItemStack stack) {
            if (!stack.isEmpty()) {
                if (outputs != null) {
                    outputs.add(Node.of(stack));
                } else if (inputs != null) {
                    inputs.add(Set.of(Node.of(stack)));
                }
            }
            return;
        }
        if (value instanceof FluidStack fluid) {
            if (!fluid.isEmpty()) {
                Node node = Node.of(fluid.getFluid());
                if (outputs != null) {
                    outputs.add(node);
                } else if (inputs != null) {
                    inputs.add(Set.of(node));
                }
            }
            return;
        }
        if (value instanceof Collection<?> collection) {
            for (Object element : collection) {
                collect(element, inputs, outputs, depth, seen);
            }
            return;
        }
        if (value instanceof Map<?, ?> map) {
            for (Object element : map.values()) {
                collect(element, inputs, outputs, depth, seen);
            }
            return;
        }
        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            for (int i = 0; i < length; i++) {
                collect(Array.get(value, i), inputs, outputs, depth, seen);
            }
            return;
        }
        if (!shouldDescend(value) || seen.putIfAbsent(value, Boolean.TRUE) != null) {
            return;
        }
        for (Class<?> type = value.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                collect(readField(field, value), inputs, outputs, depth + 1, seen);
            }
        }
    }

    private static boolean shouldDescend(Object value) {
        Class<?> type = value.getClass();
        if (type.isPrimitive() || type.isEnum()) {
            return false;
        }
        String name = type.getName();
        if (name.startsWith("java.") || name.startsWith("javax.") || name.startsWith("sun.")
            || name.startsWith("jdk.") || name.startsWith("it.unimi.dsi")) {
            return false;
        }

        return !name.startsWith("net.minecraft.") || name.contains("crafting");
    }
}
