package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.compat.rei.machines.ReiMachineRecipes;
import aztech.modern_industrialization.machines.blockentities.multiblocks.ElectricCraftingMultiblockBlockEntity;
import aztech.modern_industrialization.machines.blockentities.multiblocks.SteamCraftingMultiblockBlockEntity;
import aztech.modern_industrialization.machines.guicomponents.ProgressBar;
import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import aztech.modern_industrialization.machines.init.MachineRegistrationHelper;
import aztech.modern_industrialization.machines.init.MultiblockMachines;
import aztech.modern_industrialization.machines.models.MachineCasings;
import aztech.modern_industrialization.machines.multiblocks.HatchFlags;
import aztech.modern_industrialization.machines.multiblocks.HatchType;
import aztech.modern_industrialization.machines.multiblocks.HatchTypes;
import aztech.modern_industrialization.machines.multiblocks.ShapeTemplate;
import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import aztech.modern_industrialization.machines.recipe.MachineRecipeType;
import aztech.modern_industrialization.machines.recipe.condition.MachineProcessConditions;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

public final class ContinuumMultiblocks {
    private static final String MIEI = "miei";

    private static final char HATCH_KEY = 'X';
    private static final char UPGRADE_KEY = 'U';
    private static final String NUCLEAR_CASING = "modern_industrialization:nuclear_casing";
    public static final ResourceLocation TEMPORAL_LATTICE = ResourceLocation.parse("continuum2:temporal_lattice");

    public static MachineRecipeType EFAB_MK1;
    public static MachineRecipeType EFAB_MK2;
    public static MachineRecipeType EFAB_MK3;

    private static final String[][] MK1 = {
        {"XXX", "XXX", "XXX"},
        {"XXX", "XPX", "XXX"},
        {"XXX", "X#X", "XXX"},
    };

    private static final String[][] MK2 = {
        {"XXX", "XXX", "XXX"},
        {"XXX", "XPX", "XXX"},
        {"XXX", "XPX", "XXX"},
        {"XXX", "XPX", "XXX"},
        {"XXX", "XPX", "XXX"},
        {"XXX", "XPX", "XXX"},
        {"XXX", "X#X", "XXX"},
    };

    private static final String[][] MK3 = {
        {"XXXXX", "XXXXX", "XXUXX", "XXXXX", "XXXXX"},
        {"XXXXX", "XCCCX", "XCPCX", "XCCCX", "XXXXX"},
        {"XXXXX", "XCCCX", "XCPCX", "XCCCX", "XXXXX"},
        {"XXXXX", "XCCCX", "XCPCX", "XCCCX", "XXXXX"},
        {"XXXXX", "XCCCX", "XCPCX", "XCCCX", "XXXXX"},
        {"XXXXX", "XCCCX", "XCPCX", "XCCCX", "XXXXX"},
        {"XXXXX", "XCCCX", "XCPCX", "XCCCX", "XXXXX"},
        {"XXXXX", "XCCCX", "XCPCX", "XCCCX", "XXXXX"},
        {"XXXXX", "XXXXX", "XX#XX", "XXXXX", "XXXXX"},
    };

    private ContinuumMultiblocks() {}

    public static void registerRecipeTypes() {
        MachineProcessConditions.register(
                ResourceLocation.parse("continuum2:efab_upgrade"),
                EfabUpgradeCondition.CODEC,
                EfabUpgradeCondition.STREAM_CODEC);
        EFAB_MK1 = MIMachineRecipeTypes.create("efab_mk1")
                .withItemInputs()
                .withItemOutputs()
                .withFluidInputs()
                .withFluidOutputs();
        EFAB_MK2 = MIMachineRecipeTypes.create("efab_mk2")
                .withItemInputs()
                .withItemOutputs()
                .withFluidInputs()
                .withFluidOutputs();
        EFAB_MK3 = MIMachineRecipeTypes.create("efab_mk3")
                .withItemInputs()
                .withItemOutputs()
                .withFluidInputs()
                .withFluidOutputs();
    }

    public static void registerMachines() {
        Set<HatchType> hatches = new LinkedHashSet<>(List.of(
                HatchTypes.ITEM_INPUT,
                HatchTypes.ITEM_OUTPUT,
                HatchTypes.FLUID_INPUT,
                HatchTypes.FLUID_OUTPUT,
                HatchTypes.ENERGY_INPUT));
        HatchTypes.values().stream()
                .filter(type -> MIEI.equals(type.id().getNamespace()))
                .sorted(Comparator.comparing(type -> type.id().toString()))
                .forEach(hatches::add);

        ShapeTemplate mk1 = shape(
                "bronze",
                MK1,
                hatches,
                Map.of(
                        'X', "modern_industrialization:bronze_machine_casing",
                        'P', "modern_industrialization:bronze_machine_casing_pipe"));
        ShapeTemplate mk2 = shape(
                "heatproof_machine_casing",
                MK2,
                hatches,
                Map.of(
                        'X', "modern_industrialization:heatproof_machine_casing",
                        'P', "modern_industrialization:steel_machine_casing_pipe"));
        ShapeTemplate mk3 = shape(
                "nuclear_casing",
                MK3,
                hatches,
                Map.of(
                        'X', NUCLEAR_CASING,
                        'P', "modern_industrialization:nuclear_alloy_machine_casing_pipe",
                        'C', "chisel:factory/circuit"));

        MachineRegistrationHelper.registerMachine(
                "Entangled Fabricator Mk I",
                "efab_mk1",
                bep -> new SteamCraftingMultiblockBlockEntity(bep, "efab_mk1", mk1, EFAB_MK1, List.of()));
        MachineRegistrationHelper.registerMachine(
                "Entangled Fabricator Mk II",
                "efab_mk2",
                bep -> new ElectricCraftingMultiblockBlockEntity(bep, "efab_mk2", mk2, EFAB_MK2));
        MachineRegistrationHelper.registerMachine(
                "Entangled Fabricator Mk III",
                "efab_mk3",
                bep -> new ElectricCraftingMultiblockBlockEntity(bep, "efab_mk3", mk3, EFAB_MK3));

        MachineRegistrationHelper.addMachineModel("efab_mk1", "efab", MachineCasings.get("bronze"), true, false, false);
        MachineRegistrationHelper.addMachineModel(
                "efab_mk2", "efab", MachineCasings.get("heatproof_machine_casing"), true, false, false);
        MachineRegistrationHelper.addMachineModel(
                "efab_mk3", "efab", MachineCasings.get("nuclear_casing"), true, false, false);

        ReiMachineRecipes.registerMultiblockShape("efab_mk1", mk1);
        ReiMachineRecipes.registerMultiblockShape("efab_mk2", mk2);
        ReiMachineRecipes.registerMultiblockShape("efab_mk3", mk3);

        rei("Entangled Fabricator Mk I", "efab_mk1", EFAB_MK1, 6, true);
        rei("Entangled Fabricator Mk II", "efab_mk2", EFAB_MK2, 6, false);
        rei("Entangled Fabricator Mk III", "efab_mk3", EFAB_MK3, 9, false);
        MultiblockOnlyRecipes.register();
    }

    private static void rei(String english, String id, MachineRecipeType type, int slots, boolean steam) {
        int rows = slots > 6 ? 3 : 2;
        int cols = (slots + rows - 1) / rows;
        MultiblockMachines.Rei rei = new MultiblockMachines.Rei(
                        english, id, type, new ProgressBar.Params(88, 35, "arrow"))
                .items(inputs -> inputs.addSlots(20, 17, cols, rows), outputs -> outputs.addSlots(116, 17, cols, rows))
                .fluids(
                        inputs -> inputs.addSlots(20, 17 + rows * 18 + 4, 2, 1),
                        outputs -> outputs.addSlots(116, 17 + rows * 18 + 4, 2, 1));
        if (steam) {
            rei.steam(true);
        }
        rei.register();
    }

    private static ShapeTemplate shape(
            String casingModel, String[][] layers, Set<HatchType> hatches, Map<Character, String> keys) {
        ShapeTemplate.LayeredBuilder builder =
                new ShapeTemplate.LayeredBuilder(MachineCasings.get(casingModel), layers);
        HatchFlags flags = new HatchFlags(hatches);
        for (Map.Entry<Character, String> key : keys.entrySet()) {
            SimpleMember member = SimpleMember.forBlockId(ResourceLocation.parse(key.getValue()));
            builder.key(key.getKey(), member, key.getKey() == HATCH_KEY ? flags : HatchFlags.NO_HATCH);
        }
        if (Arrays.stream(layers).flatMap(Arrays::stream).anyMatch(row -> row.indexOf(UPGRADE_KEY) >= 0)) {
            builder.key(
                    UPGRADE_KEY,
                    new UpgradeSlotMember(ResourceLocation.parse(NUCLEAR_CASING), TEMPORAL_LATTICE),
                    HatchFlags.NO_HATCH);
        }
        return builder.build();
    }
}
