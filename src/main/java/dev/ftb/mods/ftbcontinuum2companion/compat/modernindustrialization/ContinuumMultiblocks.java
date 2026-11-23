package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.compat.rei.machines.ReiMachineRecipes;
import aztech.modern_industrialization.machines.blockentities.multiblocks.ElectricCraftingMultiblockBlockEntity;
import aztech.modern_industrialization.machines.blockentities.multiblocks.SteamCraftingMultiblockBlockEntity;
import aztech.modern_industrialization.machines.guicomponents.ProgressBar;
import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import aztech.modern_industrialization.machines.init.MachineRegistrationHelper;
import aztech.modern_industrialization.machines.init.MultiblockMachines;
import aztech.modern_industrialization.machines.models.MachineCasing;
import aztech.modern_industrialization.machines.models.MachineCasings;
import aztech.modern_industrialization.machines.multiblocks.HatchFlags;
import aztech.modern_industrialization.machines.multiblocks.HatchType;
import aztech.modern_industrialization.machines.multiblocks.HatchTypes;
import aztech.modern_industrialization.machines.multiblocks.ShapeTemplate;
import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import aztech.modern_industrialization.machines.recipe.MachineRecipeType;
import aztech.modern_industrialization.machines.recipe.condition.MachineProcessConditions;
import dev.ftb.mods.ftbcontinuum2companion.endgame.EndgameContent;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;

public final class ContinuumMultiblocks {
    private static final String MIEI = "miei";

    private static final char HATCH_KEY = 'X';
    private static final char UPGRADE_KEY = 'U';
    private static final String NUCLEAR_CASING = "modern_industrialization:nuclear_casing";
    public static final ResourceLocation TEMPORAL_LATTICE = ResourceLocation.parse("continuum2:temporal_lattice");
    public static final ResourceLocation PENROSE_LATTICE = ResourceLocation.parse("continuum2:penrose_lattice");
    public static final ResourceLocation EFAB_MK4_ID = MI.id("efab_mk4");
    private static final ResourceLocation REALITY_CASING = ResourceLocation.parse("continuum2:reality_casing");
    private static final ResourceLocation REALITY_CASING_MODEL = MI.id("reality_casing");
    public static final int MK4_RADIUS = 5;
    public static final int MK4_DEPTH = 15;
    public static final int[] MK4_COIL_LAYERS = {3, 7, 11};

    public static MachineRecipeType EFAB_MK1;
    public static MachineRecipeType EFAB_MK2;
    public static MachineRecipeType EFAB_MK3;
    public static MachineRecipeType EFAB_MK4;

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
        EFAB_MK4 = createType("efab_mk4", id -> new EfabMk4RecipeType(id, () -> List.of(EFAB_MK1, EFAB_MK2, EFAB_MK3)))
                .withItemInputs()
                .withItemOutputs()
                .withFluidInputs()
                .withFluidOutputs();
    }

    private static MachineRecipeType createType(String name, Function<ResourceLocation, MachineRecipeType> factory) {
        try {
            Method create = MIMachineRecipeTypes.class.getDeclaredMethod("create", String.class, Function.class);
            create.setAccessible(true);
            return (MachineRecipeType) create.invoke(null, name, factory);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not register the " + name + " recipe type", e);
        }
    }

    private static String[][] mk4Layers() {
        String[][] layers = new String[MK4_DEPTH][];
        int size = MK4_RADIUS * 2 + 1;
        for (int z = 0; z < MK4_DEPTH; z++) {
            final int layer = z;
            boolean face = z == 0 || z == MK4_DEPTH - 1;
            boolean coil = Arrays.stream(MK4_COIL_LAYERS).anyMatch(index -> index == layer);
            boolean window = !face && !coil && z % 2 == 0;
            String[] rows = new String[size];
            for (int y = 0; y < size; y++) {
                StringBuilder row = new StringBuilder();
                for (int x = 0; x < size; x++) {
                    int dx = x - MK4_RADIUS;
                    int dy = y - MK4_RADIUS;
                    int distance = dx * dx + dy * dy;
                    char c = ' ';
                    if (distance <= 30) {
                        if (face) {
                            c = dx == 0 && dy == 0 && z == MK4_DEPTH - 1 ? '#' : HATCH_KEY;
                        } else if (distance > 20) {
                            c = window ? 'G' : 'R';
                        } else if (dx == 0 && dy == 0) {
                            c = 'P';
                        } else if (coil && distance > 6 && distance <= 12) {
                            c = 'K';
                        }
                    }
                    row.append(c);
                }
                rows[y] = row.toString();
            }
            layers[z] = rows;
        }
        return layers;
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

        MachineCasing realityCasing =
                MachineCasings.createBlockImitation(REALITY_CASING_MODEL, EndgameContent.REALITY_CASING);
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
        ShapeTemplate mk4 = shape(
                realityCasing,
                mk4Layers(),
                hatches,
                Map.of(
                        'X', REALITY_CASING.toString(),
                        'R', REALITY_CASING.toString(),
                        'G', "continuum2:reality_glass",
                        'K', "continuum2:chronon_coil",
                        'P', "continuum2:penrose_conduit"));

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
        MachineRegistrationHelper.registerMachine(
                "Reality Fabricator",
                "efab_mk4",
                bep -> new ElectricCraftingMultiblockBlockEntity(bep, "efab_mk4", mk4, EFAB_MK4));

        MachineRegistrationHelper.addMachineModel("efab_mk1", "efab", MachineCasings.get("bronze"), true, false, false);
        MachineRegistrationHelper.addMachineModel(
                "efab_mk2", "efab", MachineCasings.get("heatproof_machine_casing"), true, false, false);
        MachineRegistrationHelper.addMachineModel(
                "efab_mk3", "efab", MachineCasings.get("nuclear_casing"), true, false, false);
        MachineRegistrationHelper.addMachineModel("efab_mk4", "efab", realityCasing, true, false, false);

        ReiMachineRecipes.registerMultiblockShape("efab_mk1", mk1);
        ReiMachineRecipes.registerMultiblockShape("efab_mk2", mk2);
        ReiMachineRecipes.registerMultiblockShape("efab_mk3", mk3);
        ReiMachineRecipes.registerMultiblockShape("efab_mk4", mk4);

        rei("Entangled Fabricator Mk I", "efab_mk1", EFAB_MK1, 6, true);
        rei("Entangled Fabricator Mk II", "efab_mk2", EFAB_MK2, 6, false);
        rei("Entangled Fabricator Mk III", "efab_mk3", EFAB_MK3, 9, false);
        new MultiblockMachines.Rei("Reality Fabricator", "efab_mk4", EFAB_MK4, new ProgressBar.Params(88, 35, "arrow"))
                .items(inputs -> inputs.addSlots(20, 17, 3, 3), outputs -> outputs.addSlots(116, 17, 3, 3))
                .fluids(inputs -> inputs.addSlots(20, 75, 2, 1), outputs -> outputs.addSlots(116, 75, 2, 1))
                .extraTest(recipe -> !EfabMk4RecipeType.isProxy(recipe))
                .register();
        for (String mark : List.of("efab_mk1", "efab_mk2", "efab_mk3")) {
            ReiMachineRecipes.registerWorkstation(MI.id(mark), EFAB_MK4_ID);
        }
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
        return shape(MachineCasings.get(casingModel), layers, hatches, keys);
    }

    private static ShapeTemplate shape(
            MachineCasing casing, String[][] layers, Set<HatchType> hatches, Map<Character, String> keys) {
        ShapeTemplate.LayeredBuilder builder = new ShapeTemplate.LayeredBuilder(casing, layers);
        HatchFlags flags = new HatchFlags(hatches);
        for (Map.Entry<Character, String> key : keys.entrySet()) {
            SimpleMember member = SimpleMember.forBlockId(ResourceLocation.parse(key.getValue()));
            builder.key(key.getKey(), member, key.getKey() == HATCH_KEY ? flags : HatchFlags.NO_HATCH);
        }
        if (Arrays.stream(layers).flatMap(Arrays::stream).anyMatch(row -> row.indexOf(UPGRADE_KEY) >= 0)) {
            builder.key(
                    UPGRADE_KEY,
                    new UpgradeSlotMember(
                            ResourceLocation.parse(NUCLEAR_CASING), List.of(TEMPORAL_LATTICE, PENROSE_LATTICE)),
                    HatchFlags.NO_HATCH);
        }
        return builder.build();
    }
}
