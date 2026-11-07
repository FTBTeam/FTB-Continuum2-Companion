package dev.ftb.mods.ftbcontinuum2companion.verifier;

import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.machines.recipe.condition.AdjacentBlockProcessCondition;
import aztech.modern_industrialization.machines.recipe.condition.BiomeProcessCondition;
import aztech.modern_industrialization.machines.recipe.condition.CustomProcessCondition;
import aztech.modern_industrialization.machines.recipe.condition.DimensionProcessCondition;
import aztech.modern_industrialization.machines.recipe.condition.MachineProcessCondition;
import aztech.modern_industrialization.machines.recipe.condition.MachineProcessConditions;
import com.mojang.datafixers.util.Either;
import dev.ftb.mods.ftbcontinuum2companion.compat.create.KineticTiers;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluids;

public final class MachineConditions {
    private static final Plan NONE =
            new Plan(List.of(), Set.of(), false, false, false, false, List.of(), Set.of(), Map.of(), List.of());

    private MachineConditions() {}

    public record Labelled(Set<Node> group, String label) {}

    public record WorldNeed(
            @Nullable ResourceKey<Level> dimension,
            @Nullable Either<ResourceKey<Biome>, TagKey<Biome>> biome,
            String label,
            Set<ResourceKey<Level>> excluded) {
        public WorldNeed(
                @Nullable ResourceKey<Level> dimension,
                @Nullable Either<ResourceKey<Biome>, TagKey<Biome>> biome,
                String label) {
            this(dimension, biome, label, Set.of());
        }
    }

    public record Plan(
            List<ResourceLocation> conditions,
            Set<ResourceLocation> hatchTypes,
            boolean multiblock,
            boolean anyHatch,
            boolean upgradeSlot,
            boolean energyFree,
            List<Labelled> inputs,
            Set<Node> outputs,
            Map<Node, WorldNeed> world,
            List<String> blocked) {
        public boolean isEmpty() {
            return conditions.isEmpty();
        }

        public String summary() {
            List<String> ids = new ArrayList<>();
            for (ResourceLocation id : conditions) {
                if (!ids.contains(id.toString())) {
                    ids.add(id.toString());
                }
            }
            return String.join(" + ", ids);
        }

        public Predicate<ResourceLocation> carries(MiMultiblocks multiblocks) {
            return machine -> {
                if (!multiblocks.isMultiblock(machine)) {
                    return false;
                }
                for (ResourceLocation type : hatchTypes) {
                    if (!multiblocks.carries(machine, type)) {
                        return false;
                    }
                }
                if (anyHatch && !multiblocks.carriesAnyHatch(machine)) {
                    return false;
                }
                return !upgradeSlot || multiblocks.hasUpgradeSlot(machine);
            };
        }
    }

    public static boolean isMachineRecipe(Recipe<?> recipe) {
        return recipe instanceof MachineRecipe;
    }

    public static boolean hasConditions(Recipe<?> recipe) {
        return recipe instanceof MachineRecipe machineRecipe
                && machineRecipe.conditions != null
                && !machineRecipe.conditions.isEmpty();
    }

    public static boolean accepts(MiMultiblocks.Workstation workstation, Recipe<?> recipe) {
        if (!(recipe instanceof MachineRecipe machineRecipe)) {
            return false;
        }
        try {
            return workstation.accepts().test(machineRecipe);
        } catch (RuntimeException e) {
            return true;
        }
    }

    public static Node noCarrier(ResourceLocation typeId) {
        return unmet("no_carrying_multiblock", typeId);
    }

    public static Plan plan(Recipe<?> recipe) {
        if (!(recipe instanceof MachineRecipe machineRecipe)
                || machineRecipe.conditions == null
                || machineRecipe.conditions.isEmpty()) {
            return NONE;
        }
        List<ResourceLocation> ids = new ArrayList<>();
        Set<ResourceLocation> hatchTypes = new LinkedHashSet<>();
        boolean multiblock = false;
        boolean anyHatch = false;
        boolean upgradeSlot = false;
        boolean energyFree = false;
        List<Labelled> inputs = new ArrayList<>();
        Set<Node> outputs = new LinkedHashSet<>();
        Map<Node, WorldNeed> world = new LinkedHashMap<>();
        List<String> blocked = new ArrayList<>();

        for (MachineProcessCondition condition : machineRecipe.conditions) {
            if (condition == null) {
                continue;
            }
            ResourceLocation id = idOf(condition);
            ids.add(id);
            VerifierMachines.noteConditionUsed(id);

            if (condition instanceof DimensionProcessCondition dimension) {
                ResourceLocation dim = dimension.dimension().location();
                Node node = worldNode("dimension", dim);
                world.put(node, new WorldNeed(dimension.dimension(), null, "dimension " + dim));
                inputs.add(new Labelled(Set.of(node), id + ": the machine has to stand in " + dim));
                continue;
            }
            if (condition instanceof BiomeProcessCondition biome) {
                Either<ResourceKey<Biome>, TagKey<Biome>> either = biome.biome();
                Node node = either.map(
                        key -> worldNode("biome", key.location()), tag -> worldNode("biome_tag", tag.location()));
                String name = either.map(key -> "biome " + key.location(), tag -> "biome tag #" + tag.location());
                world.put(node, new WorldNeed(null, either, name));
                inputs.add(new Labelled(Set.of(node), id + ": the machine has to stand in " + name));
                continue;
            }
            if (condition instanceof AdjacentBlockProcessCondition adjacent) {
                Node node = blockNode(adjacent.block());
                if (node == null) {
                    unrunnable(id, "no_block_item", id + " (the adjacent block has no item)", inputs, blocked);
                } else {
                    inputs.add(new Labelled(Set.of(node), id + ": " + node + " next to the machine"));
                }
                continue;
            }
            if (condition instanceof CustomProcessCondition) {
                VerifierMachines.noteUnknownCondition(id);
                unrunnable(id, "opaque", id + " (a custom predicate the verifier cannot read)", inputs, blocked);
                continue;
            }

            VerifierMachines.Condition rule = VerifierMachines.condition(id);
            if (rule == null) {
                VerifierMachines.noteUnknownCondition(id);
                unrunnable(id, "unknown_condition", id + " (no rule in verifier_machines/)", inputs, blocked);
                continue;
            }
            switch (rule.kind()) {
                case MachineSet.ConditionRule.FREE -> {}
                case MachineSet.ConditionRule.NO_ENERGY -> energyFree = true;
                case MachineSet.ConditionRule.STAGE -> {
                    if (!(component(condition, "stage") instanceof String stage)) {
                        unrunnable(id, "no_stage_id", id + " (the condition names no stage)", inputs, blocked);
                        break;
                    }
                    VerifierMachines.Stage grant = VerifierMachines.stage(stage);
                    if (grant == null) {
                        unrunnable(
                                id,
                                "no_stage_grant",
                                id + " (stage " + stage + " has no grant in verifier_machines/)",
                                inputs,
                                blocked);
                        break;
                    }
                    if (grant.dimension().isPresent()) {
                        ResourceLocation dim = grant.dimension().get();
                        Node node = worldNode("dimension", dim);
                        world.put(
                                node,
                                new WorldNeed(ResourceKey.create(Registries.DIMENSION, dim), null, "dimension " + dim));
                        inputs.add(new Labelled(
                                Set.of(node), id + ": stage " + stage + ", held in any era that has " + dim));
                    }
                    for (Set<Node> group : grant.requires()) {
                        if (group.isEmpty()) {
                            unrunnable(
                                    id,
                                    "no_stage_grant_registered",
                                    id + " (none of the items that grant stage " + stage + " is registered)",
                                    inputs,
                                    blocked);
                        } else {
                            inputs.add(new Labelled(group, id + ": stage " + stage + ", granted by " + group));
                        }
                    }
                }
                case MachineSet.ConditionRule.UPGRADE_SLOT -> {
                    multiblock = true;
                    upgradeSlot = true;
                    Node node = blockNode(component(condition, "block"));
                    if (node == null) {
                        unrunnable(id, "no_block_item", id + " (the upgrade block has no item)", inputs, blocked);
                    } else {
                        inputs.add(new Labelled(Set.of(node), id + ": " + node + " built into the upgrade slot"));
                    }
                }
                case MachineSet.ConditionRule.HATCH -> {
                    multiblock = true;
                    boolean output = Boolean.TRUE.equals(component(condition, "output"));
                    Optional<ResourceLocation> hatchType = output ? rule.outputHatchType() : rule.hatchType();
                    if (hatchType.isPresent()) {
                        if (MiMultiblocks.hatchTypeRegistered(hatchType.get())) {
                            hatchTypes.add(hatchType.get());
                        } else {
                            unrunnable(
                                    id,
                                    "no_hatch_type",
                                    id + " (hatch type " + hatchType.get() + " is not registered)",
                                    inputs,
                                    blocked);
                        }
                    } else {
                        anyHatch = true;
                    }
                    Set<Node> hatches = output ? rule.outputHatches() : rule.hatches();
                    if (hatches.isEmpty()) {
                        unrunnable(
                                id,
                                "no_hatch_registered",
                                id + " (none of its " + (output ? "output " : "") + "hatches is registered)",
                                inputs,
                                blocked);
                    } else {
                        inputs.add(new Labelled(hatches, id + ": " + (output ? "an output hatch" : "a hatch")));
                    }
                    for (Set<Node> group : output ? rule.outputRequires() : rule.requires()) {
                        if (group.isEmpty()) {
                            unrunnable(
                                    id,
                                    "no_supply_registered",
                                    id + " (none of the items that supply it is registered)",
                                    inputs,
                                    blocked);
                        } else {
                            inputs.add(new Labelled(group, id + ": a supply for the hatch"));
                        }
                    }
                    if (rule.kineticTiers() && !output) {
                        kineticTiers(id, condition, inputs, blocked);
                    }
                    if (component(condition, "chemical") instanceof ResourceLocation chemical) {
                        Node node = Node.chemical(chemical);
                        if (output) {
                            outputs.add(node);
                        } else {
                            inputs.add(new Labelled(Set.of(node), id + ": the chemical itself"));
                        }
                    }
                    if (component(condition, "matter") instanceof String matter && !matter.isBlank()) {
                        Node node = MatterNodes.of(matter);
                        if (output) {
                            outputs.add(node);
                        } else {
                            inputs.add(new Labelled(
                                    Set.of(node),
                                    id + ": " + MatterNodes.name(matter)
                                            + " matter, from disintegrating an item whose value carries it"));
                        }
                    }
                }
                default -> {
                    VerifierMachines.noteUnknownCondition(id);
                    unrunnable(
                            id,
                            "unknown_kind",
                            id + " (rule kind '" + rule.kind() + "' is not one the verifier knows)",
                            inputs,
                            blocked);
                }
            }
        }
        return new Plan(
                List.copyOf(ids),
                Set.copyOf(hatchTypes),
                multiblock,
                anyHatch,
                upgradeSlot,
                energyFree,
                List.copyOf(inputs),
                Set.copyOf(outputs),
                Map.copyOf(world),
                List.copyOf(blocked));
    }

    private static void kineticTiers(
            ResourceLocation id, Object condition, List<Labelled> inputs, List<String> blocked) {
        if (!KineticTiers.available()) {
            return;
        }
        double su = component(condition, "su") instanceof Number amount ? amount.doubleValue() : 0;
        int rpm = component(condition, "rpm") instanceof Number speed ? speed.intValue() : 0;
        Set<Node> parts = new LinkedHashSet<>();
        List<String> names = new ArrayList<>();
        for (KineticTiers.Rating rating : KineticTiers.ratings()) {
            if (rating.maxSU() < su || rating.maxRPM() < rpm) {
                continue;
            }
            names.add(rating.name());
            for (String part : rating.parts()) {
                ResourceLocation partId = ResourceLocation.tryParse(part);
                if (partId != null) {
                    BuiltInRegistries.ITEM.getOptional(partId).ifPresent(item -> parts.add(Node.of(item)));
                }
            }
        }
        String need =
                (su == Math.floor(su) ? String.valueOf((long) su) : String.valueOf(su)) + " SU at " + rpm + " RPM";
        if (parts.isEmpty()) {
            unrunnable(id, "no_kinetic_tier", id + " (no Create Tiers tier carries " + need + ")", inputs, blocked);
        } else {
            inputs.add(new Labelled(
                    parts, id + ": " + String.join(" or ", names) + " tier shafts or cogwheels, rated for " + need));
        }
    }

    private static void unrunnable(
            ResourceLocation id, String reason, String note, List<Labelled> inputs, List<String> blocked) {
        inputs.add(new Labelled(Set.of(unmet(reason, id)), note));
        blocked.add(note);
    }

    private static Node unmet(String reason, ResourceLocation id) {
        return Node.item(ResourceLocation.fromNamespaceAndPath(
                "continuum2", "verifier/condition/" + reason + "/" + id.getNamespace() + "/" + id.getPath()));
    }

    static Node worldNode(String kind, ResourceLocation id) {
        return Node.item(ResourceLocation.fromNamespaceAndPath(
                "continuum2", "verifier/condition/" + kind + "/" + id.getNamespace() + "/" + id.getPath()));
    }

    @Nullable
    private static Node blockNode(@Nullable Object value) {
        Block block = null;
        if (value instanceof Block direct) {
            block = direct;
        } else if (value instanceof ResourceLocation id) {
            block = BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
        }
        if (block == null) {
            return null;
        }
        Item item = block.asItem();
        if (item != Items.AIR) {
            return Node.of(item);
        }
        if (block instanceof LiquidBlock liquid && liquid.fluid != Fluids.EMPTY) {
            return Node.of(liquid.fluid);
        }
        return null;
    }

    @Nullable
    private static Object component(Object condition, String name) {
        Class<?> type = condition.getClass();
        if (!type.isRecord()) {
            return null;
        }
        for (RecordComponent component : type.getRecordComponents()) {
            if (component.getName().equals(name)) {
                try {
                    return component.getAccessor().invoke(condition);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    return null;
                }
            }
        }
        return null;
    }

    private static ResourceLocation idOf(MachineProcessCondition condition) {
        ResourceLocation id;
        try {
            id = MachineProcessConditions.getId(condition.codec());
        } catch (RuntimeException | LinkageError e) {
            id = null;
        }
        if (id != null) {
            return id;
        }
        String name = condition.getClass().getName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
        return ResourceLocation.fromNamespaceAndPath("unregistered", name);
    }
}
