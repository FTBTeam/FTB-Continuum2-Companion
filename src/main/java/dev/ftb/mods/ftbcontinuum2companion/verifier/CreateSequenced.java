package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Nullable;

public final class CreateSequenced {
    private static final String CLASS = "com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe";

    private CreateSequenced() {}

    public static boolean isSequencedAssembly(Recipe<?> recipe) {
        return recipe.getClass().getName().equals(CLASS);
    }

    public static void addSteps(
            Recipe<?> recipe,
            List<Set<Node>> inputs,
            Set<Node> outputs,
            BiConsumer<Recipe<?>, List<Set<Node>>> readInputs,
            BiConsumer<Recipe<?>, Set<Node>> readOutputs) {
        Node loop = loopNode(read(recipe, "transitionalItem"));
        Object sequence = read(recipe, "sequence");
        if (sequence instanceof Collection<?> steps) {
            for (Object step : steps) {
                if (read(step, "wrapped") instanceof Recipe<?> wrapped) {
                    readInputs.accept(wrapped, inputs);
                }
            }
        }
        if (loop != null) {
            inputs.removeIf(set -> set.size() == 1 && set.contains(loop));
        }
        readOutputs.accept(recipe, outputs);
        if (loop != null) {
            outputs.remove(loop);
        }
    }

    @Nullable
    private static Node loopNode(@Nullable Object transitional) {
        if (transitional instanceof ItemStack stack) {
            return stack.isEmpty() ? null : Node.of(stack);
        }
        if (read(transitional, "item") instanceof Item item && item != Items.AIR) {
            return Node.of(item);
        }
        return null;
    }

    @Nullable
    private static Object read(@Nullable Object owner, String name) {
        if (owner == null) {
            return null;
        }
        for (Class<?> type = owner.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(owner);
            } catch (NoSuchFieldException ignored) {
            } catch (Exception | LinkageError e) {
                return null;
            }
        }
        return null;
    }
}
