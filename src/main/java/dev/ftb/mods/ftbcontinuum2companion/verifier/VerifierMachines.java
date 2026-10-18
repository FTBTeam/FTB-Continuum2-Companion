package dev.ftb.mods.ftbcontinuum2companion.verifier;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VerifierMachines extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "verifier_machines";
    public static final ResourceLocation SYNTHETIC_TYPE = ResourceLocation.parse("continuum2:verifier_machine");

    private static final Logger LOGGER = LoggerFactory.getLogger(VerifierMachines.class);
    private static final Gson GSON = new Gson();

    private static volatile Map<ResourceLocation, Set<Node>> byType = Map.of();
    private static volatile Map<ResourceLocation, List<MachineSet.Option>> euTypes = Map.of();
    private static volatile List<MachineSet.Band> bands = List.of();
    private static volatile List<MachineSet.Capacity> hulls = List.of();
    private static volatile List<MachineSet.Capacity> hatches = List.of();
    private static volatile Map<String, List<MachineSet.Option>> generators = Map.of();
    private static volatile Map<ResourceLocation, Set<Node>> byCondition = Map.of();
    private static volatile Set<ResourceLocation> byMachine = Set.of();

    public VerifierMachines() {
        super(GSON, DIRECTORY);
    }

    private static final Set<ResourceLocation> REQUESTED = ConcurrentHashMap.newKeySet();
    private static final Map<ResourceLocation, Integer> UNGATED = new ConcurrentHashMap<>();
    private static final Set<ResourceLocation> CONDITIONS_REQUESTED = ConcurrentHashMap.newKeySet();
    private static final Map<ResourceLocation, Integer> UNGATED_CONDITIONS = new ConcurrentHashMap<>();

    public static void noteRequested(ResourceLocation typeId) {
        REQUESTED.add(typeId);
    }

    public static void noteUngated(ResourceLocation typeId) {
        UNGATED.merge(typeId, 1, Integer::sum);
    }

    public static void resetUngated() {
        UNGATED.clear();
        UNGATED_CONDITIONS.clear();
    }

    /** Recipe types the graph read that no machine set gates, most recipes first.
     *
     * <p>A type with no entry here needs no machine, which is right for a crafting grid and wrong
     * for everything else. It is the quietest failure the verifier has: the machine itself reports
     * BLOCKED exactly as intended while its recipes run anyway. It hid Better Fusion Reactor's
     * Irradiator turning dirt into soul soil in the Prehistoric, and Create New Age's Energiser
     * overcharging iron there, both on 2026-09-24. */
    public static List<Map.Entry<ResourceLocation, Integer>> ungatedTypes() {
        List<Map.Entry<ResourceLocation, Integer>> out = new ArrayList<>(UNGATED.entrySet());
        out.sort(Comparator.comparingInt((Map.Entry<ResourceLocation, Integer> e) -> -e.getValue())
                .thenComparing(e -> e.getKey().toString()));
        return out;
    }

    public static List<ResourceLocation> configuredButUnused() {
        List<ResourceLocation> unused = new ArrayList<>();
        for (ResourceLocation typeId : byType.keySet()) {
            if (!REQUESTED.contains(typeId)) {
                unused.add(typeId);
            }
        }
        for (ResourceLocation typeId : euTypes.keySet()) {
            if (!REQUESTED.contains(typeId) && !unused.contains(typeId)) {
                unused.add(typeId);
            }
        }
        unused.sort(Comparator.comparing(ResourceLocation::toString));
        return unused;
    }

    public static ResourceLocation gateFor(ResourceLocation typeId, Object recipe) {
        if (!byMachine.contains(typeId)) {
            return typeId;
        }
        try {
            Object machine = recipe.getClass().getMethod("machine").invoke(recipe);
            String name = machine instanceof StringRepresentable named
                    ? named.getSerializedName()
                    : String.valueOf(machine).toLowerCase(Locale.ROOT);
            return typeId.withSuffix("/" + name);
        } catch (ReflectiveOperationException e) {
            return typeId;
        }
    }

    public static Set<Node> machinesFor(ResourceLocation typeId) {
        return byType.getOrDefault(typeId, Set.of());
    }

    public static void noteConditionRequested(ResourceLocation conditionId) {
        CONDITIONS_REQUESTED.add(conditionId);
    }

    public static void noteUngatedCondition(ResourceLocation conditionId) {
        UNGATED_CONDITIONS.merge(conditionId, 1, Integer::sum);
    }

    /** The items that satisfy one MI process condition, any one of which is enough.
     *
     * <p>A condition the graph reads with no entry here is treated as free, which is the same
     * hole {@link #ungatedTypes()} describes one level down. It hid two recipes until 2026-09-24:
     * the EFAB Mk I Engineer's Workbench carries {@code miei:stress} and is Prehistoric, and the
     * Advanced Rocketry fuel tank carries {@code miei:pressure} and {@code miei:heat} at HV, while
     * MIEI registered every hatch at EV and above only. Both read REACHABLE and neither could be
     * built. */
    public static Set<Node> conditionNodes(ResourceLocation conditionId) {
        return byCondition.getOrDefault(conditionId, Set.of());
    }

    public static List<Map.Entry<ResourceLocation, Integer>> ungatedConditions() {
        List<Map.Entry<ResourceLocation, Integer>> out = new ArrayList<>(UNGATED_CONDITIONS.entrySet());
        out.sort(Comparator.comparingInt((Map.Entry<ResourceLocation, Integer> e) -> -e.getValue())
                .thenComparing(e -> e.getKey().toString()));
        return out;
    }

    public static boolean modelsEu(ResourceLocation typeId) {
        return euTypes.containsKey(typeId);
    }

    private static int unregistered(ResourceLocation id) {
        if (id.getNamespace().equals("continuum2") && id.getPath().startsWith("verifier/")) {
            return 0;
        }
        return BuiltInRegistries.ITEM.containsKey(id) ? 0 : 1;
    }

    public static Resolver resolver() {
        return new Resolver(euTypes, bands, hulls, hatches, generators);
    }

    public static final class Resolver {
        private final Map<ResourceLocation, List<MachineSet.Option>> types;
        private final List<MachineSet.Band> bands;
        private final List<MachineSet.Capacity> hulls;
        private final List<MachineSet.Capacity> hatches;
        private final Map<ResourceLocation, GraphRecipe> synthetic = new LinkedHashMap<>();

        private Resolver(
                Map<ResourceLocation, List<MachineSet.Option>> types,
                List<MachineSet.Band> bands,
                List<MachineSet.Capacity> hulls,
                List<MachineSet.Capacity> hatches,
                Map<String, List<MachineSet.Option>> generators) {
            this.types = types;
            this.bands = bands;
            this.hulls = hulls;
            this.hatches = hatches;
            for (Map.Entry<String, List<MachineSet.Option>> kind : generators.entrySet()) {
                Node power = Node.item(MachineSet.powerNode(kind.getKey()));
                for (int index = 0; index < kind.getValue().size(); index++) {
                    MachineSet.Option option = kind.getValue().get(index);
                    ResourceLocation id = MachineSet.powerNode(kind.getKey()).withSuffix("/" + index);
                    List<Set<Node>> inputs = new ArrayList<>();
                    inputs.add(Set.of(Node.item(option.machine())));
                    for (ResourceLocation extra : option.with()) {
                        inputs.add(Set.of(Node.item(extra)));
                    }
                    synthetic.put(id, new GraphRecipe(id, SYNTHETIC_TYPE, List.copyOf(inputs), Set.of(power)));
                }
            }
        }

        public Set<Node> machinesFor(ResourceLocation typeId, long eu) {
            List<MachineSet.Option> options = types.get(typeId);
            if (options == null) {
                return VerifierMachines.machinesFor(typeId);
            }
            Set<Node> group = new LinkedHashSet<>();
            long basic = hulls.isEmpty() ? Long.MAX_VALUE : lowestCeiling();
            for (int index = 0; index < options.size(); index++) {
                MachineSet.Option option = options.get(index);
                if (option.maxEu().isPresent() && eu > option.maxEu().get()) {
                    continue;
                }
                boolean needHull = option.hulls() && eu > basic;
                Set<Node> hullGroup = needHull ? capable(hulls, eu) : Set.of();
                if (needHull && hullGroup.isEmpty()) {
                    continue;
                }
                Set<Node> hatchGroup = option.hatches() ? capable(hatches, eu) : Set.of();
                if (option.hatches() && hatchGroup.isEmpty()) {
                    continue;
                }
                if (option.with().isEmpty() && !needHull && !option.hatches()) {
                    group.add(Node.item(option.machine()));
                    continue;
                }
                String band = option.maxEu().isPresent() || needHull || option.hatches() ? bandOf(eu) : "any";
                ResourceLocation virtual = ResourceLocation.fromNamespaceAndPath(
                        "continuum2",
                        "verifier/" + typeId.getNamespace() + "/" + typeId.getPath() + "/" + index + "/" + band);
                if (!synthetic.containsKey(virtual)) {
                    List<Set<Node>> inputs = new ArrayList<>();
                    inputs.add(Set.of(Node.item(option.machine())));
                    for (ResourceLocation extra : option.with()) {
                        inputs.add(Set.of(Node.item(extra)));
                    }
                    if (needHull) {
                        inputs.add(hullGroup);
                    }
                    if (option.hatches()) {
                        inputs.add(hatchGroup);
                    }
                    synthetic.put(
                            virtual,
                            new GraphRecipe(virtual, SYNTHETIC_TYPE, List.copyOf(inputs), Set.of(Node.item(virtual))));
                }
                group.add(Node.item(virtual));
            }
            if (group.isEmpty()) {
                group.add(Node.item(ResourceLocation.fromNamespaceAndPath(
                        "continuum2", "verifier/no_machine_runs/" + typeId.getPath() + "/at_" + eu + "_eu")));
            }
            return group;
        }

        public List<GraphRecipe> synthetic() {
            return List.copyOf(synthetic.values());
        }

        private long lowestCeiling() {
            long lowest = Long.MAX_VALUE;
            for (MachineSet.Band band : bands) {
                lowest = Math.min(lowest, band.maxEu());
            }
            return lowest == Long.MAX_VALUE ? 0 : lowest;
        }

        private String bandOf(long eu) {
            for (MachineSet.Band band : bands) {
                if (eu <= band.maxEu()) {
                    return band.name();
                }
            }
            return "over";
        }

        private static Set<Node> capable(List<MachineSet.Capacity> ladder, long eu) {
            Set<Node> nodes = new LinkedHashSet<>();
            for (MachineSet.Capacity capacity : ladder) {
                if (capacity.maxEu() >= eu) {
                    nodes.add(Node.item(capacity.id()));
                }
            }
            return nodes;
        }
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Set<Node>> parsed = new HashMap<>();
        Map<ResourceLocation, List<MachineSet.Option>> parsedEu = new HashMap<>();
        List<MachineSet.Band> parsedBands = new ArrayList<>();
        List<MachineSet.Capacity> parsedHulls = new ArrayList<>();
        List<MachineSet.Capacity> parsedHatches = new ArrayList<>();
        Map<String, List<MachineSet.Option>> parsedGenerators = new HashMap<>();
        Map<ResourceLocation, Set<Node>> parsedConditions = new HashMap<>();
        int missing = 0;

        for (Map.Entry<ResourceLocation, JsonElement> file : files.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(ResourceLocation::toString)))
                .toList()) {
            MachineSet set = MachineSet.CODEC
                    .parse(JsonOps.INSTANCE, file.getValue())
                    .resultOrPartial(error ->
                            LOGGER.error("[verifier] could not parse machine set {}: {}", file.getKey(), error))
                    .orElse(null);
            if (set == null) {
                continue;
            }
            for (Map.Entry<String, List<Either<ResourceLocation, MachineSet.Option>>> entry :
                    set.machines().entrySet()) {
                ResourceLocation typeId = ResourceLocation.tryParse(entry.getKey());
                if (typeId == null) {
                    LOGGER.error(
                            "[verifier] machine set {} has an unparseable recipe type {}",
                            file.getKey(),
                            entry.getKey());
                    continue;
                }
                boolean powered = set.power().isPresent() && !set.unpowered().contains(entry.getKey());
                boolean structured = powered
                        || entry.getValue().stream()
                                .anyMatch(either -> either.right().isPresent());
                if (structured) {
                    List<MachineSet.Option> options = parsedEu.computeIfAbsent(typeId, k -> new ArrayList<>());
                    for (Either<ResourceLocation, MachineSet.Option> either : entry.getValue()) {
                        MachineSet.Option option = either.map(MachineSet.Option::of, o -> o);
                        if (powered) {
                            option =
                                    option.plus(MachineSet.powerNode(set.power().get()));
                        }
                        missing += unregistered(option.machine());
                        for (ResourceLocation extra : option.with()) {
                            missing += unregistered(extra);
                        }
                        options.add(option);
                    }
                    continue;
                }
                Set<Node> nodes = parsed.computeIfAbsent(typeId, k -> new LinkedHashSet<>());
                for (Either<ResourceLocation, MachineSet.Option> either : entry.getValue()) {
                    ResourceLocation itemId = either.left().orElseThrow();
                    Item item = BuiltInRegistries.ITEM.getOptional(itemId).orElse(null);
                    if (item == null) {
                        missing++;
                        continue;
                    }
                    nodes.add(Node.of(item));
                }
            }
            for (Map.Entry<String, List<Either<ResourceLocation, MachineSet.Option>>> kind :
                    set.generators().entrySet()) {
                List<MachineSet.Option> options =
                        parsedGenerators.computeIfAbsent(kind.getKey(), k -> new ArrayList<>());
                for (Either<ResourceLocation, MachineSet.Option> either : kind.getValue()) {
                    MachineSet.Option option = either.map(MachineSet.Option::of, o -> o);
                    missing += unregistered(option.machine());
                    for (ResourceLocation extra : option.with()) {
                        missing += unregistered(extra);
                    }
                    options.add(option);
                }
            }
            for (Map.Entry<String, List<ResourceLocation>> entry :
                    set.conditions().entrySet()) {
                ResourceLocation conditionId = ResourceLocation.tryParse(entry.getKey());
                if (conditionId == null) {
                    LOGGER.error(
                            "[verifier] machine set {} has an unparseable process condition {}",
                            file.getKey(),
                            entry.getKey());
                    continue;
                }
                Set<Node> nodes = parsedConditions.computeIfAbsent(conditionId, k -> new LinkedHashSet<>());
                for (ResourceLocation itemId : entry.getValue()) {
                    Item item = BuiltInRegistries.ITEM.getOptional(itemId).orElse(null);
                    if (item == null) {
                        missing++;
                        continue;
                    }
                    nodes.add(Node.of(item));
                }
            }
            if (set.eu().isEmpty()) {
                continue;
            }
            MachineSet.EuModel model = set.eu().get();
            parsedBands.addAll(model.tiers());
            parsedHulls.addAll(model.hulls());
            parsedHatches.addAll(model.hatches());
            for (MachineSet.Capacity capacity : model.hulls()) {
                missing += unregistered(capacity.id());
            }
            for (MachineSet.Capacity capacity : model.hatches()) {
                missing += unregistered(capacity.id());
            }
            for (Map.Entry<String, List<MachineSet.Option>> entry :
                    model.types().entrySet()) {
                ResourceLocation typeId = ResourceLocation.tryParse(entry.getKey());
                if (typeId == null) {
                    LOGGER.error(
                            "[verifier] machine set {} has an unparseable recipe type {}",
                            file.getKey(),
                            entry.getKey());
                    continue;
                }
                for (MachineSet.Option option : entry.getValue()) {
                    missing += unregistered(option.machine());
                    for (ResourceLocation extra : option.with()) {
                        missing += unregistered(extra);
                    }
                }
                parsedEu.computeIfAbsent(typeId, k -> new ArrayList<>()).addAll(entry.getValue());
            }
        }

        parsed.values().removeIf(Set::isEmpty);
        parsedConditions.values().removeIf(Set::isEmpty);
        parsedBands.sort(Comparator.comparingLong(MachineSet.Band::maxEu));
        parsedHulls.sort(Comparator.comparingLong(MachineSet.Capacity::maxEu));
        parsedHatches.sort(Comparator.comparingLong(MachineSet.Capacity::maxEu));
        byType = Map.copyOf(parsed);
        euTypes = Map.copyOf(parsedEu);
        bands = List.copyOf(parsedBands);
        hulls = List.copyOf(parsedHulls);
        hatches = List.copyOf(parsedHatches);
        generators = Map.copyOf(parsedGenerators);
        byCondition = Map.copyOf(parsedConditions);
        Set<ResourceLocation> parsedMachines = new LinkedHashSet<>();
        for (ResourceLocation typeId : parsed.keySet()) {
            int slash = typeId.getPath().indexOf('/');
            if (slash > 0) {
                parsedMachines.add(ResourceLocation.fromNamespaceAndPath(
                        typeId.getNamespace(), typeId.getPath().substring(0, slash)));
            }
        }
        for (ResourceLocation typeId : parsedEu.keySet()) {
            int slash = typeId.getPath().indexOf('/');
            if (slash > 0) {
                parsedMachines.add(ResourceLocation.fromNamespaceAndPath(
                        typeId.getNamespace(), typeId.getPath().substring(0, slash)));
            }
        }
        byMachine = Set.copyOf(parsedMachines);
        LOGGER.info(
                "[verifier] loaded machine requirements for {} recipe types, {} with EU tiers over {} bands, {} power kinds from {} generators, {} process conditions ({} listed machines are not registered)",
                byType.size() + parsedEu.size(),
                parsedEu.size(),
                bands.size(),
                generators.size(),
                generators.values().stream().mapToInt(List::size).sum(),
                byCondition.size(),
                missing);
    }
}
