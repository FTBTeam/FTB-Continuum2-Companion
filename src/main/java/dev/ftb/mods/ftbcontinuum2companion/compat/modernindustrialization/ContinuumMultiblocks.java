package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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

import net.minecraft.resources.ResourceLocation;

import net.neoforged.fml.ModList;

public final class ContinuumMultiblocks {
    public static MachineRecipeType EFAB_MK1;
    public static MachineRecipeType EFAB_MK2;
    public static MachineRecipeType EFAB_MK3;

    private static final String[][] MK1 = {
        {"XXX", "XXX", "XXX"},
        {"XXX", "X X", "X#X"},
        {"XXX", "XXX", "XXX"},
    };

    private static final String[][] MK2 = {
        {"XXX", "XXX", "XXX", "XXX", "XXX", "XXX", "XXX"},
        {"XXX", "X X", "X X", "X X", "X X", "X X", "X#X"},
        {"XXX", "XXX", "XXX", "XXX", "XXX", "XXX", "XXX"},
    };

    private static final String[][] MK3 = {
        {"XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX"},
        {"XXXXX", "X   X", "X   X", "X   X", "X   X", "X   X", "X   X", "X   X", "XX#XX"},
        {"XXXXX", "X   X", "X   X", "X   X", "X   X", "X   X", "X   X", "X   X", "XXXXX"},
        {"XXXXX", "X   X", "X   X", "X   X", "X   X", "X   X", "X   X", "X   X", "XXXXX"},
        {"XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX", "XXXXX"},
    };

    private ContinuumMultiblocks() {
    }

    public static void registerRecipeTypes() {
        EFAB_MK1 = MIMachineRecipeTypes.create("efab_mk1").withItemInputs().withItemOutputs().withFluidInputs().withFluidOutputs();
        EFAB_MK2 = MIMachineRecipeTypes.create("efab_mk2").withItemInputs().withItemOutputs().withFluidInputs().withFluidOutputs();
        EFAB_MK3 = MIMachineRecipeTypes.create("efab_mk3").withItemInputs().withItemOutputs().withFluidInputs().withFluidOutputs();
    }

    public static void registerMachines() {
        Set<HatchType> steamHatches = new LinkedHashSet<>(List.of(HatchTypes.ITEM_INPUT, HatchTypes.ITEM_OUTPUT, HatchTypes.FLUID_INPUT, HatchTypes.FLUID_OUTPUT));
        Set<HatchType> electricHatches = new LinkedHashSet<>(steamHatches);
        electricHatches.add(HatchTypes.ENERGY_INPUT);
        Set<HatchType> matterHatches = new LinkedHashSet<>(electricHatches);
        if (ModList.get().isLoaded("miei")) {
            matterHatches.add(HatchTypes.get(ResourceLocation.fromNamespaceAndPath("miei", "matter_input")));
            matterHatches.add(HatchTypes.get(ResourceLocation.fromNamespaceAndPath("miei", "matter_output")));
        }

        ShapeTemplate mk1 = shape("bronze_machine_casing", "bronze", MK1, steamHatches);
        ShapeTemplate mk2 = shape("steel_machine_casing", "steel", MK2, electricHatches);
        ShapeTemplate mk3 = shape("tungsten_steel_machine_casing", "iv", MK3, matterHatches);

        MachineRegistrationHelper.registerMachine("Entangled Fabricator Mk I", "efab_mk1",
            bep -> new SteamCraftingMultiblockBlockEntity(bep, "efab_mk1", mk1, EFAB_MK1, List.of()));
        MachineRegistrationHelper.registerMachine("Entangled Fabricator Mk II", "efab_mk2",
            bep -> new ElectricCraftingMultiblockBlockEntity(bep, "efab_mk2", mk2, EFAB_MK2));
        MachineRegistrationHelper.registerMachine("Entangled Fabricator Mk III", "efab_mk3",
            bep -> new ElectricCraftingMultiblockBlockEntity(bep, "efab_mk3", mk3, EFAB_MK3));

        MachineRegistrationHelper.addMachineModel("efab_mk1", "efab", MachineCasings.get("bronze"), true, false, false);
        MachineRegistrationHelper.addMachineModel("efab_mk2", "efab", MachineCasings.get("steel"), true, false, false);
        MachineRegistrationHelper.addMachineModel("efab_mk3", "efab", MachineCasings.get("iv"), true, false, false);

        ReiMachineRecipes.registerMultiblockShape("efab_mk1", mk1);
        ReiMachineRecipes.registerMultiblockShape("efab_mk2", mk2);
        ReiMachineRecipes.registerMultiblockShape("efab_mk3", mk3);

        rei("Entangled Fabricator Mk I", "efab_mk1", EFAB_MK1, 4, true);
        rei("Entangled Fabricator Mk II", "efab_mk2", EFAB_MK2, 6, false);
        rei("Entangled Fabricator Mk III", "efab_mk3", EFAB_MK3, 9, false);
    }

    private static void rei(String english, String id, MachineRecipeType type, int slots, boolean steam) {
        int rows = slots > 6 ? 3 : 2;
        int cols = (slots + rows - 1) / rows;
        new MultiblockMachines.Rei(english, id, type, new ProgressBar.Params(88, 35, "arrow"))
            .items(inputs -> inputs.addSlots(20, 17, cols, rows), outputs -> outputs.addSlots(116, 17, cols, rows))
            .fluids(inputs -> inputs.addSlots(20, 17 + rows * 18 + 4, 2, 1), outputs -> outputs.addSlots(116, 17 + rows * 18 + 4, 2, 1))
            .steam(steam)
            .register();
    }

    private static ShapeTemplate shape(String casingBlock, String casingModel, String[][] layers, Set<HatchType> hatches) {
        MachineCasing casing = MachineCasings.get(casingModel);
        SimpleMember member = SimpleMember.forBlockId(ResourceLocation.fromNamespaceAndPath("modern_industrialization", casingBlock));
        HatchFlags flags = new HatchFlags(hatches);
        List<String[]> rows = new ArrayList<>();
        for (String[] layer : layers) {
            rows.add(layer);
        }
        return new ShapeTemplate.LayeredBuilder(casing, rows.toArray(new String[0][]))
            .key('X', member, flags)
            .build();
    }
}
