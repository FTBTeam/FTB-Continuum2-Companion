package dev.ftb.mods.ftbcontinuum2companion.verifier;

import aztech.modern_industrialization.compat.rei.machines.MachineCategoryParams;
import aztech.modern_industrialization.compat.rei.machines.ReiMachineRecipes;
import aztech.modern_industrialization.machines.multiblocks.HatchFlags;
import aztech.modern_industrialization.machines.multiblocks.HatchType;
import aztech.modern_industrialization.machines.multiblocks.HatchTypes;
import aztech.modern_industrialization.machines.multiblocks.ShapeTemplate;
import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.UpgradeSlotMember;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MiMultiblocks {
    private static final Logger LOGGER = LoggerFactory.getLogger(MiMultiblocks.class);
    private static final ResourceLocation ENERGY_INPUT =
            ResourceLocation.parse("modern_industrialization:energy_input");

    public record Workstation(ResourceLocation machine, Predicate<MachineRecipe> accepts) {}

    private final Map<ResourceLocation, List<ShapeTemplate>> shapes;
    private final Map<ResourceLocation, List<Workstation>> workstations;

    private MiMultiblocks(
            Map<ResourceLocation, List<ShapeTemplate>> shapes, Map<ResourceLocation, List<Workstation>> workstations) {
        this.shapes = shapes;
        this.workstations = workstations;
    }

    public static MiMultiblocks snapshot() {
        Map<ResourceLocation, List<ShapeTemplate>> shapes = new HashMap<>();
        Map<ResourceLocation, List<Workstation>> workstations = new HashMap<>();
        try {
            for (ReiMachineRecipes.MultiblockShape shape : List.copyOf(ReiMachineRecipes.multiblockShapes)) {
                shapes.computeIfAbsent(shape.machine(), k -> new ArrayList<>()).add(shape.shapeTemplate());
            }
            for (MachineCategoryParams params : List.copyOf(ReiMachineRecipes.categories.values())) {
                if (params.recipeType == null) {
                    continue;
                }
                ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(params.recipeType);
                if (typeId == null) {
                    continue;
                }
                Predicate<MachineRecipe> accepts = params.recipePredicate == null ? r -> true : params.recipePredicate;
                for (ResourceLocation machine : List.copyOf(params.workstations)) {
                    if (shapes.containsKey(machine)) {
                        workstations
                                .computeIfAbsent(typeId, k -> new ArrayList<>())
                                .add(new Workstation(machine, accepts));
                    }
                }
            }
        } catch (RuntimeException | LinkageError e) {
            LOGGER.error("[verifier] could not read Modern Industrialization's multiblock registry", e);
        }
        return new MiMultiblocks(Map.copyOf(shapes), Map.copyOf(workstations));
    }

    public boolean isMultiblock(ResourceLocation machine) {
        return shapes.containsKey(machine);
    }

    public List<Workstation> workstations(ResourceLocation typeId) {
        return workstations.getOrDefault(typeId, List.of());
    }

    public boolean carriesAnyHatch(ResourceLocation machine) {
        for (ShapeTemplate shape : shapes.getOrDefault(machine, List.of())) {
            for (HatchFlags flags : shape.hatchFlags.values()) {
                if (flags != null && !flags.values().isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean carries(ResourceLocation machine, ResourceLocation hatchTypeId) {
        HatchType type = hatchType(hatchTypeId);
        if (type == null) {
            return false;
        }
        for (ShapeTemplate shape : shapes.getOrDefault(machine, List.of())) {
            for (HatchFlags flags : shape.hatchFlags.values()) {
                if (flags != null && flags.allows(type)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean takesEnergy(ResourceLocation machine) {
        return carries(machine, ENERGY_INPUT);
    }

    public boolean hasUpgradeSlot(ResourceLocation machine) {
        for (ShapeTemplate shape : shapes.getOrDefault(machine, List.of())) {
            for (SimpleMember member : shape.simpleMembers.values()) {
                if (member instanceof UpgradeSlotMember) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean hatchTypeRegistered(ResourceLocation hatchTypeId) {
        return hatchType(hatchTypeId) != null;
    }

    @Nullable
    private static HatchType hatchType(ResourceLocation id) {
        try {
            return HatchTypes.get(id);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
