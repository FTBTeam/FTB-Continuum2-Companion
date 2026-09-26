package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LycheeRecipes {
    private static final String PACKAGE = "snownee.lychee";
    private static final Logger LOGGER = LoggerFactory.getLogger(LycheeRecipes.class);

    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final Field ABSENT = absentMarker();
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    private LycheeRecipes() {}

    public static boolean isLychee(Recipe<?> recipe) {
        return recipe.getClass().getName().startsWith(PACKAGE);
    }

    public static Set<Node> outputsOf(Recipe<?> recipe) {
        Set<Node> out = new LinkedHashSet<>();
        try {
            Object common = read(recipe, "commonProperties");
            Object actions = common == null ? null : read(common, "postActions");
            if (actions instanceof Collection<?> list) {
                for (Object action : list) {
                    collectAction(action, out, 0);
                }
            }
        } catch (Exception | LinkageError e) {
            report(e);
        }
        return out;
    }

    private static void collectAction(@Nullable Object action, Set<Node> out, int depth) {
        if (action == null || depth > 4) {
            return;
        }
        Object stack = read(action, "itemStack");
        if (stack instanceof ItemStack item && !item.isEmpty()) {
            out.add(Node.of(item));
        }
        Object block = read(action, "block");
        if (block instanceof BlockPredicate predicate) {
            addBlocks(predicate, out);
        }
        for (String nested : new String[] {"actions", "children", "entries"}) {
            Object value = read(action, nested);
            if (value instanceof Collection<?> list) {
                for (Object child : list) {
                    collectAction(child, out, depth + 1);
                }
            }
        }
    }

    private static void addBlocks(BlockPredicate predicate, Set<Node> out) {
        Optional<HolderSet<Block>> blocks = predicate.blocks();
        if (blocks.isEmpty()) {
            return;
        }
        for (Holder<Block> holder : blocks.get()) {
            ItemStack stack = new ItemStack(holder.value());
            if (!stack.isEmpty()) {
                out.add(Node.of(stack));
            }
        }
    }

    @Nullable
    private static Object read(Object owner, String name) {
        Class<?> type = owner.getClass();
        Field field = FIELDS.computeIfAbsent(type.getName() + "#" + name, k -> find(type, name));
        if (field == null || field == ABSENT) {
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
                return ABSENT;
            }
        }
        return ABSENT;
    }

    private static Field absentMarker() {
        try {
            return LycheeRecipes.class.getDeclaredField("PACKAGE");
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void report(Throwable e) {
        if (REPORTED.compareAndSet(false, true)) {
            LOGGER.warn(
                    "[verifier] could not read a Lychee recipe's post actions; "
                            + "its results stay invisible to the graph",
                    e);
        }
    }
}
