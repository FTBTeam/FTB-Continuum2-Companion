package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.mojang.datafixers.util.Either;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NautecBacteria {
    static final ResourceLocation CHANNELING = ResourceLocation.parse("nautec:aquatic_catalyst_channeling");
    static final ResourceLocation MUTATION = ResourceLocation.parse("nautec:bacteria_mutation");
    static final ResourceLocation INCUBATION = ResourceLocation.parse("nautec:bacteria_incubation");
    static final ResourceLocation FEEDING = ResourceLocation.parse("nautec:colony_feeding");
    static final ResourceLocation GRAFTING = ResourceLocation.parse("nautec:bacteria_grafting");
    static final ResourceLocation PRODUCTION = ResourceLocation.parse("nautec:bio_reactor_production");
    static final String BEAM = "nautec_beam";

    private static final String MOD_ID = "nautec";
    private static final ResourceKey<Registry<Object>> REGISTRY =
            ResourceKey.createRegistryKey(ResourceLocation.parse("nautec:bacteria"));
    private static final String DATA_MAPS = "com.breakinblocks.nautec.data.NTDataMaps";
    private static final String OBTAINING_FIELD = "BACTERIA_OBTAINING";
    private static final String EMPTY_STRAIN = "EmptyBacteria";
    private static final Node NEVER = Node.item(ResourceLocation.parse("continuum2:verifier/nautec/zero_chance"));
    private static final Logger LOGGER = LoggerFactory.getLogger(NautecBacteria.class);
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final AtomicBoolean REPORTED = new AtomicBoolean();

    record Step(ResourceLocation id, ResourceLocation gate, List<Set<Node>> inputs, Set<Node> outputs) {}

    private final Registry<Object> registry;
    private final Map<ResourceLocation, Item> products;
    private final Set<ResourceLocation> strains;
    private int grafts;
    private int producing;

    private NautecBacteria(Registry<Object> registry, Map<ResourceLocation, Item> products) {
        this.registry = registry;
        this.products = products;
        this.strains = new TreeSet<>(products.keySet());
    }

    @Nullable
    static NautecBacteria snapshot(MinecraftServer server) {
        if (!ModList.get().isLoaded(MOD_ID)) {
            return null;
        }
        Optional<Registry<Object>> found = server.registryAccess().registry(REGISTRY);
        if (found.isEmpty()) {
            return null;
        }
        Registry<Object> registry = found.get();
        Map<ResourceLocation, Item> products = new LinkedHashMap<>();
        for (Map.Entry<ResourceKey<Object>, Object> entry : registry.entrySet()) {
            Object strain = entry.getValue();
            if (strain == null || EMPTY_STRAIN.equals(strain.getClass().getSimpleName())) {
                continue;
            }
            Item product = Items.AIR;
            Object resource = invoke(strain, "resource");
            if (resource != null && invoke(resource, "resolve") instanceof Item item) {
                product = item;
            }
            products.put(entry.getKey().location(), product);
        }
        return new NautecBacteria(registry, products);
    }

    public static List<ResourceLocation> strainIds(MinecraftServer server) {
        if (!ModList.get().isLoaded(MOD_ID)) {
            return List.of();
        }
        return server.registryAccess()
                .registry(REGISTRY)
                .map(registry -> List.copyOf(new TreeSet<>(registry.keySet())))
                .orElse(List.of());
    }

    public static boolean isProduction(ResourceLocation typeId) {
        return typeId.equals(PRODUCTION);
    }

    static boolean handles(ResourceLocation typeId) {
        return typeId.equals(CHANNELING)
                || typeId.equals(MUTATION)
                || typeId.equals(INCUBATION)
                || typeId.equals(FEEDING);
    }

    Set<Node> strainNodes() {
        Set<Node> nodes = new LinkedHashSet<>();
        for (ResourceLocation strain : strains) {
            nodes.add(Node.bacteria(strain));
        }
        return nodes;
    }

    String summary() {
        return strains.size() + " strains, " + grafts + " graft sources, " + producing
                + " strains with a bio reactor product";
    }

    List<Step> steps(ResourceLocation recipeId, ResourceLocation typeId, Object recipe) {
        try {
            if (typeId.equals(CHANNELING)) {
                return channeling(recipeId, recipe);
            }
            if (typeId.equals(MUTATION)) {
                return mutation(recipeId, recipe);
            }
            if (typeId.equals(INCUBATION)) {
                return incubation(recipeId, recipe);
            }
            if (typeId.equals(FEEDING)) {
                return feeding(recipeId, recipe);
            }
        } catch (RuntimeException | LinkageError e) {
            report(e);
        }
        return List.of();
    }

    private List<Step> channeling(ResourceLocation recipeId, Object recipe) {
        Set<Node> fuel = ingredientNodes(invoke(recipe, "ingredient"));
        if (fuel.isEmpty()) {
            return List.of();
        }
        return List.of(new Step(recipeId, CHANNELING, List.of(fuel), Set.of(Node.item(MachineSet.powerNode(BEAM)))));
    }

    private List<Step> mutation(ResourceLocation recipeId, Object recipe) {
        ResourceLocation from = strainOf(invoke(recipe, "inputBacteria"));
        ResourceLocation to = strainOf(invoke(recipe, "resultBacteria"));
        if (from == null || to == null) {
            return List.of();
        }
        List<Set<Node>> inputs = new ArrayList<>();
        inputs.add(Set.of(Node.bacteria(from)));
        inputs.add(ingredientNodes(invoke(recipe, "catalyst")));
        if (invoke(recipe, "chance") instanceof Float chance && chance <= 0) {
            inputs.add(Set.of(NEVER));
        }
        return List.of(new Step(recipeId, MUTATION, List.copyOf(inputs), Set.of(Node.bacteria(to))));
    }

    private List<Step> incubation(ResourceLocation recipeId, Object recipe) {
        ResourceLocation strain = strainOf(invoke(recipe, "bacteria"));
        if (strain == null) {
            return List.of();
        }
        Node node = Node.bacteria(strain);
        return List.of(new Step(
                recipeId,
                INCUBATION,
                List.of(Set.of(node), ingredientNodes(invoke(recipe, "nutrient"))),
                Set.of(node)));
    }

    private List<Step> feeding(ResourceLocation recipeId, Object recipe) {
        Object counted = invoke(recipe, "ingredient");
        Set<Node> nutrient = ingredientNodes(counted == null ? null : invoke(counted, "ingredient"));
        List<Step> steps = new ArrayList<>();
        for (ResourceLocation strain : selected(invoke(recipe, "bacteria"))) {
            Node node = Node.bacteria(strain);
            steps.add(new Step(
                    recipeId.withSuffix("/" + strain.getNamespace() + "/" + strain.getPath()),
                    FEEDING,
                    List.of(Set.of(node), nutrient),
                    Set.of(node)));
        }
        return steps;
    }

    private Collection<ResourceLocation> selected(@Nullable Object selector) {
        if (selector instanceof Optional<?> optional) {
            selector = optional.orElse(null);
        }
        if (selector == null) {
            return strains;
        }
        if (!(invoke(selector, "id") instanceof ResourceLocation id)) {
            return List.of();
        }
        if (!(invoke(selector, "tag") instanceof Boolean tag) || !tag) {
            return List.of(id);
        }
        Set<ResourceLocation> members = new TreeSet<>();
        Optional<HolderSet.Named<Object>> named = registry.getTag(TagKey.create(REGISTRY, id));
        named.ifPresent(set -> {
            for (Holder<Object> holder : set) {
                holder.unwrapKey().ifPresent(key -> members.add(key.location()));
            }
        });
        return members;
    }

    List<Step> synthetic(Map<Node, MachineConditions.WorldNeed> worldNeeds) {
        List<Step> steps = new ArrayList<>();
        grafts = 0;
        for (Map.Entry<ResourceKey<Block>, Object> entry : obtaining().entrySet()) {
            ResourceLocation strain = strainOf(invoke(entry.getValue(), "bacteria"));
            Block block = BuiltInRegistries.BLOCK.get(entry.getKey());
            Item item = block == null ? Items.AIR : block.asItem();
            if (strain == null || item == Items.AIR) {
                continue;
            }
            ResourceLocation blockId = entry.getKey().location();
            List<Set<Node>> inputs = new ArrayList<>();
            inputs.add(Set.of(Node.of(item)));
            if (invoke(entry.getValue(), "biome") instanceof TagKey<?> tag && tag.isFor(Registries.BIOME)) {
                @SuppressWarnings("unchecked")
                TagKey<Biome> biome = (TagKey<Biome>) tag;
                Node node = MachineConditions.worldNode("biome_tag", biome.location());
                worldNeeds.putIfAbsent(
                        node,
                        new MachineConditions.WorldNeed(
                                null, Either.right(biome), "biome tag #" + biome.location() + " (NauTec grafting)"));
                inputs.add(Set.of(node));
            }
            steps.add(new Step(
                    GRAFTING.withSuffix("/" + blockId.getNamespace() + "/" + blockId.getPath()),
                    GRAFTING,
                    List.copyOf(inputs),
                    Set.of(Node.bacteria(strain))));
            grafts++;
        }
        producing = 0;
        for (Map.Entry<ResourceLocation, Item> entry : products.entrySet()) {
            if (entry.getValue() == Items.AIR) {
                continue;
            }
            ResourceLocation strain = entry.getKey();
            steps.add(new Step(
                    PRODUCTION.withSuffix("/" + strain.getNamespace() + "/" + strain.getPath()),
                    PRODUCTION,
                    List.of(Set.of(Node.bacteria(strain))),
                    Set.of(Node.of(entry.getValue()))));
            producing++;
        }
        return steps;
    }

    @SuppressWarnings("unchecked")
    private static Map<ResourceKey<Block>, Object> obtaining() {
        try {
            Object type = Class.forName(DATA_MAPS).getField(OBTAINING_FIELD).get(null);
            if (type instanceof DataMapType<?, ?> dataMap) {
                Map<ResourceKey<Block>, ?> values =
                        BuiltInRegistries.BLOCK.getDataMap((DataMapType<Block, Object>) dataMap);
                return new LinkedHashMap<>(values);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            report(e);
        }
        return Map.of();
    }

    @Nullable
    private static ResourceLocation strainOf(@Nullable Object key) {
        return key instanceof ResourceKey<?> resourceKey ? resourceKey.location() : null;
    }

    private static Set<Node> ingredientNodes(@Nullable Object value) {
        Set<Node> nodes = new LinkedHashSet<>();
        if (value instanceof Ingredient ingredient) {
            for (ItemStack stack : ingredient.getItems()) {
                if (!stack.isEmpty()) {
                    nodes.add(Node.of(stack));
                }
            }
        }
        return nodes;
    }

    @Nullable
    private static Object invoke(Object target, String name) {
        Class<?> type = target.getClass();
        Method method = METHODS.computeIfAbsent(type.getName() + "#" + name, k -> find(type, name));
        if (method == null) {
            return null;
        }
        try {
            return method.invoke(target);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            report(e);
            return null;
        }
    }

    @Nullable
    private static Method find(Class<?> type, String name) {
        try {
            Method method = type.getMethod(name);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            report(e);
            return null;
        }
    }

    private static void report(Throwable e) {
        if (REPORTED.compareAndSet(false, true)) {
            LOGGER.warn("[verifier] could not read part of NauTec's bacteria data; those strains stay unreadable", e);
        }
    }
}
