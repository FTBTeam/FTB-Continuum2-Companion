package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class StrainerRecipes {
    public static final ResourceLocation TYPE = ResourceLocation.parse("strainers:strainer");

    private static final Logger LOGGER = LoggerFactory.getLogger(StrainerRecipes.class);
    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    private StrainerRecipes() {}

    public static boolean isStrainer(ResourceLocation typeId) {
        return TYPE.equals(typeId);
    }

    public static List<GraphRecipe> steps(RecipeHolder<?> holder) {
        Recipe<?> recipe = holder.value();
        Set<Node> input = read(recipe, "input") instanceof Ingredient ingredient ? nodesOf(ingredient) : Set.of();
        if (input.isEmpty() || !(read(recipe, "results") instanceof List<?> results)) {
            return List.of();
        }
        Set<Node> above = aboveNodes(read(recipe, "aboveBlock"));
        Map<Set<Node>, Set<Node>> byMesh = new LinkedHashMap<>();
        for (Object result : results) {
            if (result == null || !(read(result, "mesh") instanceof Ingredient mesh)) {
                continue;
            }
            Set<Node> meshes = nodesOf(mesh);
            Object chance = read(result, "chanceResult");
            if (meshes.isEmpty() || chance == null) {
                continue;
            }
            if (read(chance, "stack") instanceof ItemStack stack && !stack.isEmpty()) {
                byMesh.computeIfAbsent(meshes, key -> new LinkedHashSet<>()).add(Node.of(stack));
            }
        }
        List<GraphRecipe> steps = new ArrayList<>();
        Set<String> suffixes = new HashSet<>();
        for (Map.Entry<Set<Node>, Set<Node>> entry : byMesh.entrySet()) {
            List<Set<Node>> inputs = new ArrayList<>();
            inputs.add(input);
            inputs.add(entry.getKey());
            if (!above.isEmpty()) {
                inputs.add(above);
            }
            String suffix = entry.getKey().iterator().next().id().getPath();
            if (!suffixes.add(suffix)) {
                suffix = suffix + "_" + suffixes.size();
            }
            steps.add(new GraphRecipe(
                    holder.id().withSuffix("/" + suffix), TYPE, List.copyOf(inputs), Set.copyOf(entry.getValue())));
        }
        return steps;
    }

    private static Set<Node> aboveNodes(@Nullable Object value) {
        if (!(value instanceof BlockState state) || state.isAir()) {
            return Set.of();
        }
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) {
            Fluid type = fluid.getType();
            if (type instanceof FlowingFluid flowing) {
                type = flowing.getSource();
            }
            return Set.of(Node.of(type));
        }
        Item item = state.getBlock().asItem();
        return item == Items.AIR ? Set.of() : Set.of(Node.of(item));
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
            LOGGER.warn("[verifier] could not read strainer recipes; they fall back to the generic reader", e);
        }
    }
}
