package dev.ftb.mods.ftbcontinuum2companion.verifier;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NuclearParticles {
    public static final ResourceLocation ION_SOURCE =
            ResourceLocation.fromNamespaceAndPath("nuclearcraft", "ion_source");

    private static final String NAMESPACE = "nuclearcraft";
    private static final String CATALOG = "igentuman.nc.particle.ParticleSourceCatalog";
    private static final Set<ResourceLocation> CHAMBERS = Set.of(
            ResourceLocation.fromNamespaceAndPath(NAMESPACE, "target_chamber"),
            ResourceLocation.fromNamespaceAndPath(NAMESPACE, "decay_chamber"),
            ResourceLocation.fromNamespaceAndPath(NAMESPACE, "collision_chamber"));

    private static final Logger LOGGER = LoggerFactory.getLogger(NuclearParticles.class);
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    private NuclearParticles() {}

    public static boolean handles(ResourceLocation typeId) {
        return CHAMBERS.contains(typeId);
    }

    public static boolean addParticles(Recipe<?> recipe, List<Set<Node>> inputs, Set<Node> outputs) {
        boolean read = false;
        Object single = call(recipe, "particleInput");
        if (single != null) {
            read |= addSpecies(single, inputs);
        }
        if (call(recipe, "particleInputs") instanceof List<?> many) {
            for (Object ingredient : many) {
                read |= addSpecies(ingredient, inputs);
            }
        }
        if (call(recipe, "particleOutputs") instanceof List<?> stacks) {
            for (Object stack : stacks) {
                if (stack != null && call(stack, "particleId") instanceof ResourceLocation id) {
                    outputs.add(Node.particle(id));
                    read = true;
                }
            }
        }
        return read;
    }

    public static List<GraphRecipe> sources() {
        Class<?> catalog;
        try {
            catalog = Class.forName(CATALOG);
        } catch (ClassNotFoundException | LinkageError e) {
            return List.of();
        }
        Set<Node> amplifiers = nuclearItemsEndingWith("_rf_amplifier");
        Set<Node> magnets = nuclearItemsEndingWith("_electromagnet");
        if (amplifiers.isEmpty() || magnets.isEmpty()) {
            LOGGER.warn(
                    "[verifier] NuclearCraft has a particle source catalog but no {} items, so no ion source can"
                            + " start a beam",
                    amplifiers.isEmpty() ? "*_rf_amplifier" : "*_electromagnet");
        }
        List<GraphRecipe> recipes = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        int items = addSources(recipes, staticCall(catalog, "itemSources"), false, amplifiers, magnets, missing);
        int fluids = addSources(recipes, staticCall(catalog, "fluidSources"), true, amplifiers, magnets, missing);
        LOGGER.info(
                "[verifier] NuclearCraft particles read as {}<species> nodes: {} ion source recipe(s) from the"
                        + " source catalog ({} item, {} fluid), each needing a Linear Accelerator with an ion source"
                        + " port, an RF amplifier and an electromagnet",
                Node.Kind.PARTICLE.prefix(),
                recipes.size(),
                items,
                fluids);
        if (!missing.isEmpty()) {
            missing.sort(null);
            LOGGER.warn(
                    "[verifier] {} NuclearCraft particle source(s) name an item or fluid that is not registered,"
                            + " so they can never be loaded: {}",
                    missing.size(),
                    String.join(", ", missing));
        }
        return recipes;
    }

    private static int addSources(
            List<GraphRecipe> recipes,
            @Nullable Object sources,
            boolean fluid,
            Set<Node> amplifiers,
            Set<Node> magnets,
            List<String> missing) {
        if (!(sources instanceof Map<?, ?> map)) {
            return 0;
        }
        int added = 0;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!(entry.getKey() instanceof ResourceLocation id)
                    || !(call(entry.getValue(), "particleId") instanceof ResourceLocation species)) {
                continue;
            }
            boolean registered =
                    fluid ? BuiltInRegistries.FLUID.containsKey(id) : BuiltInRegistries.ITEM.containsKey(id);
            if (!registered) {
                missing.add((fluid ? Node.Kind.FLUID.prefix() : "") + id);
                continue;
            }
            Node source = fluid ? Node.fluid(id) : Node.item(id);
            recipes.add(new GraphRecipe(
                    ResourceLocation.fromNamespaceAndPath(
                            "continuum2",
                            "verifier/ion_source/" + (fluid ? "fluid/" : "item/") + id.getNamespace() + "/"
                                    + id.getPath()),
                    ION_SOURCE,
                    List.of(Set.of(source), amplifiers, magnets),
                    Set.of(Node.particle(species))));
            added++;
        }
        return added;
    }

    private static boolean addSpecies(Object ingredient, List<Set<Node>> inputs) {
        if (!(call(ingredient, "species") instanceof Collection<?> ids)) {
            return false;
        }
        Set<Node> group = new LinkedHashSet<>();
        for (Object id : ids) {
            if (id instanceof ResourceLocation species) {
                group.add(Node.particle(species));
            }
        }
        if (group.isEmpty()) {
            return false;
        }
        inputs.add(Set.copyOf(group));
        return true;
    }

    private static Set<Node> nuclearItemsEndingWith(String suffix) {
        Set<Node> out = new LinkedHashSet<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (NAMESPACE.equals(id.getNamespace()) && id.getPath().endsWith(suffix)) {
                out.add(Node.item(id));
            }
        }
        return Set.copyOf(out);
    }

    @Nullable
    private static Object staticCall(Class<?> owner, String name) {
        try {
            return owner.getMethod(name).invoke(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            report(owner.getName() + "." + name, e);
            return null;
        }
    }

    @Nullable
    private static Object call(@Nullable Object target, String name) {
        if (target == null) {
            return null;
        }
        String key = target.getClass().getName() + "#" + name;
        try {
            Method method = METHODS.computeIfAbsent(key, ignored -> find(target.getClass(), name));
            return method == null ? null : method.invoke(target);
        } catch (ReflectiveOperationException | RuntimeException e) {
            report(key, e);
            return null;
        }
    }

    @Nullable
    private static Method find(Class<?> owner, String name) {
        try {
            return owner.getMethod(name);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static void report(String where, Exception e) {
        if (REPORTED.compareAndSet(false, true)) {
            LOGGER.warn("[verifier] could not read NuclearCraft particle data through {}: {}", where, e.toString());
        }
    }
}
