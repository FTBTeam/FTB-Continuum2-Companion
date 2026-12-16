package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.mojang.datafixers.util.Either;
import dev.ftb.mods.ftbcontinuum2companion.tori.MeteorRecipe;
import dev.ftb.mods.ftbcontinuum2companion.tori.Tori;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntPredicate;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RecipeGraph {
    private static final Logger LOGGER = LoggerFactory.getLogger(RecipeGraph.class);

    private static final boolean CHEMICALS_PRESENT = ModList.get().isLoaded("mekanism");
    private static final boolean REPLICATION_PRESENT = ModList.get().isLoaded("replication");
    private static final boolean HOSTILE_NETWORKS_PRESENT = ModList.get().isLoaded("hostilenetworks");
    private static final int MAX_OBJECT_DEPTH = 8;
    private static final ResourceLocation UNKNOWN_TYPE = ResourceLocation.parse("minecraft:unknown");
    private static final ResourceLocation FLUID_CONTAINER_TYPE = ResourceLocation.parse("continuum2:fluid_container");

    private final List<GraphRecipe> recipes;
    private final Map<String, Integer> unreadableByType;
    private final int expectedUnreadable;
    private final int total;
    private final Map<ResourceLocation, List<MachineConditions.Labelled>> conditionNotes;
    private final Map<Node, Integer> worldOrders;
    private final Set<Node> strains;

    private RecipeGraph(
            List<GraphRecipe> recipes,
            Map<String, Integer> unreadableByType,
            int expectedUnreadable,
            int total,
            Map<ResourceLocation, List<MachineConditions.Labelled>> conditionNotes,
            Map<Node, Integer> worldOrders,
            Set<Node> strains) {
        this.recipes = recipes;
        this.unreadableByType = unreadableByType;
        this.expectedUnreadable = expectedUnreadable;
        this.total = total;
        this.conditionNotes = conditionNotes;
        this.worldOrders = worldOrders;
        this.strains = strains;
    }

    public Set<Node> strains() {
        return strains;
    }

    @Nullable
    public String conditionNote(ResourceLocation recipeId, Set<Node> group) {
        for (MachineConditions.Labelled labelled : conditionNotes.getOrDefault(recipeId, List.of())) {
            if (labelled.group().equals(group)) {
                return labelled.label();
            }
        }
        return null;
    }

    public Set<Node> worldNodes(String era) {
        return WorldConditions.availableIn(worldOrders, era);
    }

    public Set<Node> worldNodes(IntPredicate scope) {
        return WorldConditions.availableIn(worldOrders, scope);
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

    public int expectedUnreadable() {
        return expectedUnreadable;
    }

    public int unreadable() {
        return unreadableByType.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static final Set<String> MULTI_OUTPUT_NAMESPACES = Set.of("modern_industrialization");
    private static final String VANILLA_NAMESPACE = "minecraft";

    private static final Map<ResourceLocation, Integer> COMPONENT_COLLAPSED = new LinkedHashMap<>();

    public static RecipeGraph build(MinecraftServer server) {
        COMPONENT_COLLAPSED.clear();
        VerifierMachines.resetUngated();
        RocketryStructures.load(server.registryAccess());
        HolderLookup.Provider registries = server.registryAccess();
        List<GraphRecipe> parsed = new ArrayList<>();
        Map<String, Integer> unreadable = new TreeMap<>();
        VerifierMachines.Resolver machineResolver = VerifierMachines.resolver();
        MiMultiblocks multiblocks = MiMultiblocks.snapshot();
        Map<ResourceLocation, List<MachineConditions.Labelled>> conditionNotes = new HashMap<>();
        Map<Node, MachineConditions.WorldNeed> worldNeeds = new LinkedHashMap<>();
        int conditioned = 0;
        int machineRecipes = 0;
        int withConditions = 0;
        int expected = 0;
        int count = 0;
        NautecBacteria bacteria = NautecBacteria.snapshot(server);
        int bacteriaExtra = 0;
        int particleRecipes = 0;
        int strainerExtra = 0;
        ReplicationMatter matter = REPLICATION_PRESENT ? new ReplicationMatter() : null;
        ArchieTrades trades = new ArchieTrades(server);

        Set<ResourceLocation> seenTypes = new LinkedHashSet<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            count++;
            Recipe<?> recipe = holder.value();
            if (MachineConditions.isMachineRecipe(recipe)) {
                machineRecipes++;
                if (MachineConditions.hasConditions(recipe)) {
                    withConditions++;
                }
            }
            ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
            ResourceLocation typeId = type == null ? UNKNOWN_TYPE : type;
            seenTypes.add(typeId);

            if (matter != null && matter.collect(recipe)) {
                expected++;
                continue;
            }

            if (VerifierIgnores.ignoredRecipeType(typeId) || VerifierIgnores.ignoredRecipeId(holder.id())) {
                expected++;
                continue;
            }

            if (AnimalTrapping.isTrapping(typeId) && AnimalTrapping.addTo(parsed, holder, server, worldNeeds)) {
                continue;
            }

            if (StrainerRecipes.isStrainer(typeId)) {
                List<GraphRecipe> steps = StrainerRecipes.steps(holder);
                if (!steps.isEmpty()) {
                    for (GraphRecipe step : steps) {
                        addGated(parsed, machineResolver, step.id(), step.type(), step.inputs(), step.outputs());
                    }
                    strainerExtra += steps.size() - 1;
                    continue;
                }
            }

            if (ArchieTrades.isTrade(typeId)) {
                GraphRecipe trade = trades.step(holder.id(), recipe);
                if (trade != null) {
                    addGated(parsed, machineResolver, trade.id(), trade.type(), trade.inputs(), trade.outputs());
                    continue;
                }
            }

            if (bacteria != null && NautecBacteria.handles(typeId)) {
                List<NautecBacteria.Step> steps = bacteria.steps(holder.id(), typeId, recipe);
                if (!steps.isEmpty()) {
                    for (NautecBacteria.Step step : steps) {
                        addGated(parsed, machineResolver, step);
                    }
                    bacteriaExtra += steps.size() - 1;
                    continue;
                }
            }

            if (CHEMICALS_PRESENT && MekanismRotary.isRotary(recipe)) {
                List<MekanismRotary.Direction> directions = MekanismRotary.directions(recipe);
                if (!directions.isEmpty()) {
                    for (MekanismRotary.Direction direction : directions) {
                        parsed.add(new GraphRecipe(
                                holder.id().withSuffix("/" + direction.suffix()),
                                typeId,
                                direction.inputs(),
                                direction.outputs()));
                    }
                    continue;
                }
            }

            List<Set<Node>> inputs = new ArrayList<>();
            Set<Node> outputs = new LinkedHashSet<>();

            if (recipe instanceof MeteorRecipe meteor) {
                inputs.add(Set.of(Node.of(Tori.CHIP.get())));
                meteor.composition()
                        .forEach(part -> outputs.add(Node.of(part.block().asItem())));
                meteor.core()
                        .filter(core -> core != Tori.LODE.get())
                        .ifPresent(core -> outputs.add(Node.of(core.asItem())));
            } else if (MULTI_OUTPUT_NAMESPACES.contains(typeId.getNamespace())) {
                readReflectively(recipe, inputs, outputs);
            } else {
                readVanilla(recipe, registries, inputs, outputs);
                if (!VANILLA_NAMESPACE.equals(typeId.getNamespace())) {
                    readReflectively(recipe, null, outputs);
                }
            }

            if (NuclearParticles.handles(typeId) && NuclearParticles.addParticles(recipe, inputs, outputs)) {
                particleRecipes++;
            }

            boolean hadInputs = !inputs.isEmpty();
            boolean hadOutputs = !outputs.isEmpty();
            if (!hadInputs || !hadOutputs) {
                readReflectively(recipe, hadInputs ? null : inputs, hadOutputs ? null : outputs);
            }

            if (outputs.isEmpty() && LycheeRecipes.isLychee(recipe)) {
                outputs.addAll(LycheeRecipes.outputsOf(recipe));
            }

            if (CreateSequenced.isSequencedAssembly(recipe)) {
                CreateSequenced.addSteps(
                        recipe,
                        inputs,
                        outputs,
                        (step, in) -> readReflectively(step, in, null),
                        (whole, out) -> readReflectively(whole, null, out));
            }

            if (inputs.isEmpty() && !outputs.isEmpty()) {
                readReflectively(recipe, inputs, null, true);
                inputs.removeIf(outputs::containsAll);
            }

            if (!outputs.isEmpty()) {
                MachineConditions.Plan plan = MachineConditions.plan(recipe);
                Set<Node> machines = new LinkedHashSet<>();
                ResourceLocation gateId = VerifierMachines.gateFor(typeId, recipe);
                VerifierMachines.noteRequested(gateId);
                List<MachineConditions.Labelled> notes = new ArrayList<>();
                if (plan.multiblock()) {
                    machines.addAll(machineResolver.carryingMachinesFor(
                            gateId,
                            machineEu(recipe),
                            plan.carries(multiblocks),
                            multiblocks.workstations(typeId),
                            workstation -> MachineConditions.accepts(workstation, recipe),
                            multiblocks::takesEnergy,
                            plan.energyFree()));
                    if (machines.isEmpty()) {
                        machines.add(MachineConditions.noCarrier(typeId));
                        VerifierMachines.noteBlockedByCondition(
                                plan.summary() + " (no multiblock that runs " + typeId + " can carry it)", holder.id());
                    }
                    notes.add(new MachineConditions.Labelled(
                            Set.copyOf(machines),
                            plan.summary() + ": a multiblock that runs " + typeId + " and can carry it"));
                } else {
                    machines.addAll(machineResolver.machinesFor(gateId, machineEu(recipe), plan.energyFree()));
                }
                if (machines.isEmpty()) {
                    VerifierMachines.noteUngated(gateId);
                } else {
                    inputs.add(machines);
                }
                if (!plan.isEmpty()) {
                    conditioned++;
                    for (MachineConditions.Labelled labelled : plan.inputs()) {
                        inputs.add(labelled.group());
                        notes.add(labelled);
                    }
                    outputs.addAll(plan.outputs());
                    worldNeeds.putAll(plan.world());
                    for (String reason : plan.blocked()) {
                        VerifierMachines.noteBlockedByCondition(reason, holder.id());
                    }
                    conditionNotes.put(holder.id(), List.copyOf(notes));
                }
            }

            if (outputs.isEmpty() || inputs.isEmpty()) {
                if (VerifierIgnores.expectedUnreadableType(typeId)) {
                    expected++;
                } else {
                    String key = outputs.isEmpty() ? typeId.toString() : typeId + " (no inputs)";
                    unreadable.merge(key, 1, Integer::sum);
                }
                continue;
            }
            parsed.add(new GraphRecipe(holder.id(), typeId, List.copyOf(inputs), Set.copyOf(outputs)));
        }

        int modelled = LuckyFishing.addTo(parsed, server, worldNeeds);
        if (HOSTILE_NETWORKS_PRESENT) {
            modelled += HostileDataCenter.addTo(parsed, server);
        }
        for (GraphRecipe source : NuclearParticles.sources()) {
            addGated(parsed, machineResolver, source.id(), source.type(), source.inputs(), source.outputs());
            modelled++;
        }
        if (particleRecipes > 0) {
            LOGGER.info(
                    "[verifier] {} NuclearCraft chamber recipe(s) read with their particle inputs and outputs",
                    particleRecipes);
        }
        GraphRecipe liquifying = NutritionalLiquifier.recipe();
        if (liquifying != null) {
            addGated(
                    parsed,
                    machineResolver,
                    liquifying.id(),
                    liquifying.type(),
                    liquifying.inputs(),
                    liquifying.outputs());
            modelled++;
        }
        List<GraphRecipe> installing = MekanismTierInstallers.recipes();
        parsed.addAll(installing);
        modelled += installing.size();
        List<NautecBacteria.Step> bacteriaSteps = bacteria == null ? List.of() : bacteria.synthetic(worldNeeds);
        Map<Node, Integer> worldOrders = WorldConditions.resolve(server, worldNeeds);
        Set<Node> strains = Set.of();
        if (bacteria != null) {
            for (NautecBacteria.Step step : bacteriaSteps) {
                addGated(parsed, machineResolver, step);
            }
            bacteriaExtra += bacteriaSteps.size();
            strains = Collections.unmodifiableSet(bacteria.strainNodes());
        }
        List<GraphRecipe> machineTiers = machineResolver.synthetic();
        parsed.addAll(machineTiers);
        int synthetic = addFluidContainers(parsed);
        int loot = BlockLoot.addTo(parsed, server);
        int replication = 0;
        if (matter != null) {
            List<String> unprintable = new ArrayList<>();
            List<GraphRecipe> matterRecipes = matter.recipes(VerifierMachines.patterns(), unprintable);
            parsed.addAll(matterRecipes);
            replication = matterRecipes.size();
            LOGGER.info(
                    "[verifier] Replication: {} items carry a matter value; {} disintegration and given-pattern"
                            + " print recipes, which read matter as {}<type> nodes",
                    matter.valued(),
                    replication,
                    MatterNodes.of("").id().getNamespace() + ":verifier/matter/");
            if (!unprintable.isEmpty()) {
                LOGGER.warn(
                        "[verifier] {} given Replication pattern(s) name an item with no matter value, so the"
                                + " replicator can never print them:",
                        unprintable.size());
                for (String line : unprintable) {
                    LOGGER.warn("[verifier]   {}", line);
                }
            }
        }

        LOGGER.info(
                "[verifier] built recipe graph: {} of {} recipes readable, {} unreadable types, {} expected, "
                        + "{} synthetic fluid-container recipes, {} machine tier combinations, {} block loot tables, "
                        + "{} modelled non-recipe sources",
                parsed.size()
                        - synthetic
                        - loot
                        - machineTiers.size()
                        - bacteriaExtra
                        - strainerExtra
                        - modelled
                        - replication,
                count,
                unreadable.size(),
                expected,
                synthetic,
                machineTiers.size(),
                loot,
                modelled);
        trades.logSummary();
        if (bacteria != null) {
            LOGGER.info(
                    "[verifier] NauTec bacteria read as {}<strain> nodes: {}; {} extra graph recipes for grafting,"
                            + " per-strain feeding and bio reactor output",
                    Node.Kind.BACTERIA.prefix(),
                    bacteria.summary(),
                    bacteriaExtra);
        }
        List<Map.Entry<ResourceLocation, Integer>> ungated = VerifierMachines.ungatedTypes();
        List<String> ungatedNotes = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Integer> entry : ungated) {
            if (VerifierIgnores.ignoredRecipeType(entry.getKey())) {
                continue;
            }
            ungatedNotes.add(entry.getValue() + "\u00d7 " + entry.getKey());
        }
        if (!ungatedNotes.isEmpty()) {
            LOGGER.warn(
                    "[verifier] {} recipe type(s) run with no machine; each is either genuinely"
                            + " hand-craftable or a hole in verifier_machines/:",
                    ungatedNotes.size());
            for (String note : ungatedNotes) {
                LOGGER.warn("[verifier]   {}", note);
            }
        }
        logConditions(machineRecipes, withConditions, conditioned);
        if (!COMPONENT_COLLAPSED.isEmpty()) {
            int total = COMPONENT_COLLAPSED.values().stream()
                    .mapToInt(Integer::intValue)
                    .sum();
            LOGGER.warn(
                    "[verifier] {} ingredient(s) across {} recipe type(s) require a specific data"
                            + " component, which a node does not carry; those inputs read as satisfied once any"
                            + " variant of the item is reachable, so reachability for those chains is overstated:",
                    total,
                    COMPONENT_COLLAPSED.size());
            for (Map.Entry<ResourceLocation, Integer> entry : COMPONENT_COLLAPSED.entrySet()) {
                LOGGER.warn("[verifier]   {}× {}", entry.getValue(), entry.getKey());
            }
        }
        List<ResourceLocation> unusedGates = VerifierMachines.configuredButUnused();
        if (!unusedGates.isEmpty()) {
            List<String> notes = new ArrayList<>();
            for (ResourceLocation gate : unusedGates) {
                if (VerifierIgnores.ignoredRecipeType(gate)) {
                    continue;
                }
                String near = "";
                for (ResourceLocation seen : seenTypes) {
                    if (!seen.getNamespace().equals(gate.getNamespace())) {
                        continue;
                    }
                    if (seen.getPath().startsWith(gate.getPath())
                            || gate.getPath().startsWith(seen.getPath())) {
                        near = near.isEmpty() ? seen.toString() : near + ", " + seen;
                    }
                }
                if (seenTypes.contains(gate)) {
                    notes.add(gate + " is registered, but none of its recipes declare an item output");
                } else if (BuiltInRegistries.RECIPE_TYPE.containsKey(gate)) {
                    notes.add(gate + " is registered, but no recipe of it is loaded");
                } else if (near.isEmpty()) {
                    List<String> sameNamespace = new ArrayList<>();
                    for (ResourceLocation seen : seenTypes) {
                        if (seen.getNamespace().equals(gate.getNamespace())) {
                            sameNamespace.add(seen.getPath());
                        }
                    }
                    sameNamespace.sort(null);
                    notes.add(gate + " is not a registered recipe type; " + gate.getNamespace() + " registers "
                            + (sameNamespace.isEmpty() ? "no recipe types at all" : sameNamespace.toString()));
                } else {
                    notes.add(gate + " is not registered; did you mean " + near + "?");
                }
            }
            if (!notes.isEmpty()) {
                LOGGER.warn("[verifier] {} machine requirement(s) gate nothing:", notes.size());
                for (String note : notes) {
                    LOGGER.warn("[verifier]   {}", note);
                }
            }
        }
        return new RecipeGraph(
                List.copyOf(parsed),
                Map.copyOf(unreadable),
                expected,
                count,
                Map.copyOf(conditionNotes),
                Map.copyOf(worldOrders),
                strains);
    }

    private static void addGated(
            List<GraphRecipe> parsed, VerifierMachines.Resolver resolver, NautecBacteria.Step step) {
        addGated(parsed, resolver, step.id(), step.gate(), step.inputs(), step.outputs());
    }

    private static void addGated(
            List<GraphRecipe> parsed,
            VerifierMachines.Resolver resolver,
            ResourceLocation id,
            ResourceLocation gate,
            List<Set<Node>> stepInputs,
            Set<Node> outputs) {
        VerifierMachines.noteRequested(gate);
        List<Set<Node>> inputs = new ArrayList<>(stepInputs);
        Set<Node> machines = resolver.machinesFor(gate, 0L);
        if (machines.isEmpty()) {
            VerifierMachines.noteUngated(gate);
        } else {
            inputs.add(machines);
        }
        parsed.add(new GraphRecipe(id, gate, List.copyOf(inputs), Set.copyOf(outputs)));
    }

    private static void logConditions(int machineRecipes, int withConditions, int conditioned) {
        Map<ResourceLocation, Integer> uses = VerifierMachines.conditionUses();
        List<String> breakdown = new ArrayList<>();
        uses.forEach((id, n) -> breakdown.add(n + "x " + id));
        LOGGER.info(
                "[verifier] process conditions: {} MI machine recipe(s) read, {} with a non-empty conditions list,"
                        + " {} modelled in the graph: {}",
                machineRecipes,
                withConditions,
                conditioned,
                breakdown.isEmpty() ? "none" : String.join(", ", breakdown));
        Map<String, List<ResourceLocation>> blocked = VerifierMachines.blockedByCondition();
        Set<ResourceLocation> blockedRecipes = new LinkedHashSet<>();
        blocked.values().forEach(blockedRecipes::addAll);
        LOGGER.warn(
                "[verifier] {} recipe(s) blocked by process conditions; no era can run them, whatever is"
                        + " reachable{}",
                blockedRecipes.size(),
                blocked.isEmpty() ? "" : ":");
        for (Map.Entry<String, List<ResourceLocation>> entry : blocked.entrySet()) {
            LOGGER.warn("[verifier]   {}x {}", entry.getValue().size(), entry.getKey());
            for (ResourceLocation id : entry.getValue()) {
                LOGGER.warn("[verifier]       {}", id);
            }
        }
        List<Map.Entry<ResourceLocation, Integer>> unknown = VerifierMachines.unknownConditions();
        LOGGER.warn(
                "[verifier] {} process condition type(s) the verifier does not understand; every recipe"
                        + " carrying one is treated as unrunnable{}",
                unknown.size(),
                unknown.isEmpty() ? "" : ":");
        for (Map.Entry<ResourceLocation, Integer> entry : unknown) {
            LOGGER.warn("[verifier]   {}x {}", entry.getValue(), entry.getKey());
        }
        List<String> implicit = VerifierMachines.implicitMachines();
        if (!implicit.isEmpty()) {
            LOGGER.info(
                    "[verifier] {} multiblock(s) run a conditioned recipe type with no verifier_machines/ option,"
                            + " so they were taken from Modern Industrialization's own machine registry:",
                    implicit.size());
            for (String line : implicit) {
                LOGGER.info("[verifier]   {}", line);
            }
        }
    }

    private static int addFluidContainers(List<GraphRecipe> parsed) {
        Node emptyBucket = Node.of(Items.BUCKET);
        int added = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof BucketItem bucket)) {
                continue;
            }
            Fluid fluid = bucket.content;
            if (fluid == null || fluid == Fluids.EMPTY) {
                fluid = FluidUtil.getFluidContained(new ItemStack(item))
                        .map(FluidStack::getFluid)
                        .orElse(Fluids.EMPTY);
            }
            if (fluid == Fluids.EMPTY) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id == null) {
                continue;
            }
            parsed.add(new GraphRecipe(
                    id,
                    FLUID_CONTAINER_TYPE,
                    List.of(Set.of(emptyBucket), Set.of(Node.of(fluid))),
                    Set.of(Node.item(id))));
            parsed.add(new GraphRecipe(
                    id.withSuffix("/drain"),
                    FLUID_CONTAINER_TYPE,
                    List.of(Set.of(Node.item(id))),
                    Set.of(Node.of(fluid))));
            added += 2;
        }
        return added;
    }

    private static long machineEu(Recipe<?> recipe) {
        for (Class<?> type = recipe.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || !field.getName().equals("eu")) {
                    continue;
                }
                Object value = readField(field, recipe);
                if (value instanceof Number number) {
                    return number.longValue();
                }
            }
        }
        return 0L;
    }

    private static void readVanilla(
            Recipe<?> recipe, HolderLookup.Provider registries, List<Set<Node>> inputs, Set<Node> outputs) {
        try {
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (!ingredient.isEmpty()) {
                    if (componentStrict(ingredient)) {
                        ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType());
                        if (type != null) {
                            COMPONENT_COLLAPSED.merge(type, 1, Integer::sum);
                        }
                    }
                    inputs.add(nodesOf(ingredient));
                }
            }
        } catch (Exception | LinkageError e) {
            LOGGER.debug("[verifier] could not read ingredients of a {} recipe", recipe.getType(), e);
        }
        try {
            ItemStack result = recipe.getResultItem(registries);
            if (result != null && !result.isEmpty()) {
                outputs.add(Node.of(result));
            }
        } catch (Exception | LinkageError e) {
            LOGGER.debug("[verifier] could not read the result of a {} recipe", recipe.getType(), e);
        }
    }

    private static Set<Node> tagNodes(TagKey<?> tag) {
        Set<Node> nodes = new LinkedHashSet<>();
        if (Registries.ITEM.equals(tag.registry())) {
            BuiltInRegistries.ITEM
                    .getTag(TagKey.create(Registries.ITEM, tag.location()))
                    .ifPresent(named -> named.forEach(holder -> {
                        if (holder.value() != Items.AIR) {
                            nodes.add(Node.of(holder.value()));
                        }
                    }));
        } else if (Registries.FLUID.equals(tag.registry())) {
            BuiltInRegistries.FLUID
                    .getTag(TagKey.create(Registries.FLUID, tag.location()))
                    .ifPresent(named -> named.forEach(holder -> {
                        if (holder.value() != Fluids.EMPTY) {
                            nodes.add(Node.of(holder.value()));
                        }
                    }));
        }
        return nodes;
    }

    private static Node emptyTagNode(ResourceLocation location) {
        return Node.item(ResourceLocation.fromNamespaceAndPath(
                "continuum2", "verifier/empty_tag/" + location.getNamespace() + "/" + location.getPath()));
    }

    private static Set<Node> rawTagNodes(ResourceLocation location) {
        Set<Node> nodes = new LinkedHashSet<>();
        nodes.addAll(tagNodes(TagKey.create(Registries.ITEM, location)));
        nodes.addAll(tagNodes(TagKey.create(Registries.FLUID, location)));
        return nodes;
    }

    private static void collectRawTag(
            ResourceLocation location, @Nullable List<Set<Node>> inputs, @Nullable Set<Node> outputs) {
        Set<Node> nodes = rawTagNodes(location);
        if (inputs != null) {
            inputs.add(nodes.isEmpty() ? Set.of(emptyTagNode(location)) : nodes);
        } else if (outputs != null) {
            outputs.addAll(nodes);
        }
    }

    private static boolean componentStrict(Ingredient ingredient) {
        try {
            for (ItemStack stack : ingredient.getItems()) {
                if (!stack.isEmpty() && !stack.getComponentsPatch().isEmpty()) {
                    return true;
                }
            }
        } catch (Exception | LinkageError e) {
            return false;
        }
        return false;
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

    private static void readReflectively(
            Recipe<?> recipe, @Nullable List<Set<Node>> inputs, @Nullable Set<Node> outputs) {
        readReflectively(recipe, inputs, outputs, false);
    }

    private static void readReflectively(
            Recipe<?> recipe, @Nullable List<Set<Node>> inputs, @Nullable Set<Node> outputs, boolean greedyInputs) {
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Class<?> type = recipe.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                Bucket bucket = bucketFor(field.getName());
                if (bucket == Bucket.IGNORE && greedyInputs && inputs != null) {
                    bucket = Bucket.INPUT;
                }
                if (bucket == Bucket.IGNORE
                        || (bucket == Bucket.INPUT && inputs == null)
                        || (bucket == Bucket.OUTPUT && outputs == null)) {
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

    private enum Bucket {
        INPUT,
        OUTPUT,
        IGNORE
    }

    private static Bucket bucketFor(String fieldName) {
        String name = fieldName.toLowerCase(Locale.ROOT);
        if (name.contains("input")
                || name.contains("ingredient")
                || name.contains("catalyst")
                || (name.contains("tags") && !name.contains("output"))
                || name.equals("fluida")
                || name.equals("fluidb")
                || name.equals("bait")
                || name.equals("form")
                || name.equals("ink")
                || name.equals("paper")
                || name.equals("base")
                || name.equals("addition")
                || name.equals("template")
                || name.equals("baseblocks")) {
            return Bucket.INPUT;
        }
        if (name.contains("output") || name.contains("result") || name.equals("drops") || name.equals("loot")) {
            return Bucket.OUTPUT;
        }
        return Bucket.IGNORE;
    }

    @Nullable
    private static Object readField(Field field, Object owner) {
        try {
            field.setAccessible(true);
            return field.get(owner);
        } catch (Exception | LinkageError e) {
            return null;
        }
    }

    private static void collect(
            @Nullable Object value,
            @Nullable List<Set<Node>> inputs,
            @Nullable Set<Node> outputs,
            int depth,
            Set<Object> seen) {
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
        if (value instanceof Holder<?> holder) {
            collect(holder.isBound() ? holder.value() : null, inputs, outputs, depth, seen);
            return;
        }
        if (value instanceof TagKey<?> tag) {
            Set<Node> nodes = tagNodes(tag);
            if (nodes.isEmpty() && inputs == null && outputs != null) {
                collectRegistryTag(tag, outputs, depth, seen);
                return;
            }
            if (inputs != null) {
                inputs.add(nodes.isEmpty() ? Set.of(emptyTagNode(tag.location())) : nodes);
            } else if (outputs != null) {
                outputs.addAll(nodes);
            }
            return;
        }
        if (value instanceof BlockState state) {
            collect(state.getBlock(), inputs, outputs, depth, seen);
            return;
        }
        if (value instanceof Block blockValue) {
            Item asItem = blockValue.asItem();
            if (asItem != Items.AIR) {
                Node node = Node.of(asItem);
                if (outputs != null) {
                    outputs.add(node);
                } else if (inputs != null) {
                    inputs.add(Set.of(node));
                }
            }
            return;
        }
        if (value instanceof Either<?, ?> either) {
            collect(either.left().orElse(null), inputs, outputs, depth, seen);
            collect(either.right().orElse(null), inputs, outputs, depth, seen);
            return;
        }
        if (value instanceof Item item) {
            if (item != Items.AIR) {
                Node node = Node.of(item);
                if (outputs != null) {
                    outputs.add(node);
                } else if (inputs != null) {
                    inputs.add(Set.of(node));
                }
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
        if (value instanceof SizedFluidIngredient sized) {
            collectFluids(sized.ingredient(), inputs, outputs);
            return;
        }
        if (value instanceof FluidIngredient fluidIngredient) {
            collectFluids(fluidIngredient, inputs, outputs);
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
        if (value instanceof Fluid bare) {
            if (bare != Fluids.EMPTY) {
                Node node = Node.of(bare);
                if (outputs != null) {
                    outputs.add(node);
                } else if (inputs != null) {
                    inputs.add(Set.of(node));
                }
            }
            return;
        }
        if (CHEMICALS_PRESENT) {
            Set<Node> chemicals = ChemicalNodes.nodesOf(value);
            if (!chemicals.isEmpty()) {
                if (inputs != null) {
                    inputs.add(chemicals);
                } else if (outputs != null) {
                    outputs.addAll(chemicals);
                }
                return;
            }
        }
        if (value instanceof Optional<?> optional) {
            collect(optional.orElse(null), inputs, outputs, depth, seen);
            return;
        }
        if (value instanceof Collection<?> collection) {
            if (seen.add(collection)) {
                for (Object element : collection) {
                    collect(element, inputs, outputs, depth + 1, seen);
                }
            }
            return;
        }
        if (value instanceof Map<?, ?> map) {
            if (seen.add(map)) {
                for (Object element : map.values()) {
                    collect(element, inputs, outputs, depth + 1, seen);
                }
            }
            return;
        }
        if (value.getClass().isArray()) {
            if (seen.add(value)) {
                int length = Array.getLength(value);
                for (int i = 0; i < length; i++) {
                    collect(Array.get(value, i), inputs, outputs, depth + 1, seen);
                }
            }
            return;
        }
        if (!shouldDescend(value) || !seen.add(value)) {
            return;
        }
        for (Class<?> type = value.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                Object read = readField(field, value);
                if (read instanceof ResourceLocation location && "tag".equals(field.getName())) {
                    collectRawTag(location, inputs, outputs);
                    continue;
                }
                collect(read, inputs, outputs, depth + 1, seen);
            }
        }
    }

    private static <T> void collectRegistryTag(TagKey<T> tag, Set<Node> outputs, int depth, Set<Object> seen) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        server.registryAccess()
                .registry(tag.registry())
                .flatMap(registry -> registry.getTag(tag))
                .ifPresent(named -> named.forEach(holder -> collect(holder.value(), null, outputs, depth + 1, seen)));
    }

    private static void collectFluids(
            @Nullable FluidIngredient ingredient, @Nullable List<Set<Node>> inputs, @Nullable Set<Node> outputs) {
        if (ingredient == null || ingredient.isEmpty()) {
            return;
        }
        Set<Node> nodes = new LinkedHashSet<>();
        for (FluidStack stack : ingredient.getStacks()) {
            if (!stack.isEmpty()) {
                nodes.add(Node.of(stack.getFluid()));
            }
        }
        if (nodes.isEmpty()) {
            return;
        }
        if (outputs != null) {
            outputs.addAll(nodes);
        } else if (inputs != null) {
            inputs.add(nodes);
        }
    }

    private static boolean shouldDescend(Object value) {
        Class<?> type = value.getClass();
        if (type.isEnum()) {
            return false;
        }
        String name = type.getName();
        if (name.startsWith("java.")
                || name.startsWith("javax.")
                || name.startsWith("sun.")
                || name.startsWith("jdk.")
                || name.startsWith("it.unimi.dsi")) {
            return false;
        }

        return !name.startsWith("net.minecraft.") || name.contains("crafting");
    }
}
