package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import javax.annotation.Nullable;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RocketryStructures {
    private static final ResourceKey<Registry<Object>> MULTIBLOCKS =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("adv_rocketry", "multiblock"));
    private static final char CONTROLLER = 'c';
    private static final char EMPTY = ' ';
    private static final Logger LOGGER = LoggerFactory.getLogger(RocketryStructures.class);

    private static volatile Map<ResourceLocation, List<Set<Node>>> byController = Map.of();

    private RocketryStructures() {}

    public static List<Set<Node>> groups(ResourceLocation controllerItem) {
        return byController.getOrDefault(controllerItem, List.of());
    }

    public static void load(RegistryAccess registries) {
        Optional<Registry<Object>> registry = registries.registry(MULTIBLOCKS);
        if (registry.isEmpty()) {
            byController = Map.of();
            return;
        }
        Map<ResourceLocation, List<Set<Node>>> loaded = new LinkedHashMap<>();
        Set<String> unbuildable = new TreeSet<>();
        int read = 0;
        for (Map.Entry<ResourceKey<Object>, Object> entry : registry.get().entrySet()) {
            Object multiblock = entry.getValue();
            if (!(call(multiblock, "controller") instanceof Block controller)
                    || !(call(multiblock, "layers") instanceof List<?> layers)
                    || !(call(multiblock, "keys") instanceof Map<?, ?> keys)) {
                continue;
            }
            Item controllerItem = controller.asItem();
            if (controllerItem == Items.AIR) {
                continue;
            }
            ResourceLocation controllerId = BuiltInRegistries.ITEM.getKey(controllerItem);
            if (loaded.containsKey(controllerId)) {
                continue;
            }
            List<Set<Node>> groups = new ArrayList<>();
            for (char symbol : symbols(layers)) {
                Object key = keys.get(symbol);
                if (key == null || Boolean.TRUE.equals(call(key, "air"))) {
                    continue;
                }
                Set<Node> group = new LinkedHashSet<>();
                if (call(key, "blocks") instanceof Collection<?> blocks) {
                    for (Object block : blocks) {
                        if (block instanceof Block found && found.asItem() != Items.AIR) {
                            group.add(Node.of(found.asItem()));
                        }
                    }
                }
                if (group.isEmpty()) {
                    unbuildable.add(entry.getKey().location() + " '" + symbol + "'");
                    group.add(Node.item(ResourceLocation.fromNamespaceAndPath(
                            "continuum2",
                            "verifier/structure/" + entry.getKey().location().getPath() + "/unbuildable_"
                                    + (int) symbol)));
                }
                groups.add(Set.copyOf(group));
            }
            loaded.put(controllerId, List.copyOf(groups));
            read++;
        }
        byController = Map.copyOf(loaded);
        LOGGER.info(
                "[verifier] Advanced Rocketry structures read for {} controller(s); a machine or travel requirement"
                        + " naming one also needs a block for every position in its structure",
                read);
        if (!unbuildable.isEmpty()) {
            LOGGER.warn(
                    "[verifier] {} Advanced Rocketry structure position(s) accept no block that has an item, so"
                            + " the structure can never be built: {}",
                    unbuildable.size(),
                    String.join(", ", unbuildable));
        }
    }

    private static Set<Character> symbols(List<?> layers) {
        Set<Character> symbols = new TreeSet<>();
        for (Object layer : layers) {
            if (!(layer instanceof List<?> rows)) {
                continue;
            }
            for (Object row : rows) {
                if (!(row instanceof String text)) {
                    continue;
                }
                for (char symbol : text.toCharArray()) {
                    if (symbol != CONTROLLER && symbol != EMPTY) {
                        symbols.add(symbol);
                    }
                }
            }
        }
        return symbols;
    }

    @Nullable
    private static Object call(Object target, String name) {
        try {
            Method method = target.getClass().getMethod(name);
            return method.invoke(target);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
