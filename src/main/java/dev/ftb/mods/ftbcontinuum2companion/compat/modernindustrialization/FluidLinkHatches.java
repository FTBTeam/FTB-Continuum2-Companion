package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.datagen.model.MachineModelProperties;
import aztech.modern_industrialization.datagen.model.MachineModelsToGenerate;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.MIInventory;
import aztech.modern_industrialization.inventory.SlotPositions;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.gui.MachineGuiParameters;
import aztech.modern_industrialization.machines.init.MachineRegistrationHelper;
import java.util.Collections;
import java.util.List;

public final class FluidLinkHatches {
    public static final long CAPACITY = 16_000L;
    public static final String INPUT = "fluid_link_input_hatch";
    public static final String OUTPUT = "fluid_link_output_hatch";

    private FluidLinkHatches() {}

    public static void register() {
        register("Fluid Link Input Hatch", INPUT, true);
        register("Fluid Link Output Hatch", OUTPUT, false);
    }

    private static void register(String englishName, String id, boolean input) {
        MachineRegistrationHelper.registerMachine(
                englishName,
                id,
                bep -> {
                    List<ConfigurableFluidStack> stacks = Collections.singletonList(
                            input
                                    ? ConfigurableFluidStack.standardInputSlot(CAPACITY)
                                    : ConfigurableFluidStack.standardOutputSlot(CAPACITY));
                    MIInventory inventory = new MIInventory(
                            Collections.emptyList(),
                            stacks,
                            SlotPositions.empty(),
                            new SlotPositions.Builder().addSlot(80, 40).build());
                    return new FluidLinkHatch(
                            bep, new MachineGuiParameters.Builder(id, true).build(), input, inventory);
                },
                MachineBlockEntity::registerFluidApi);
        MachineModelsToGenerate.register(
                id,
                new MachineModelProperties.Builder(CableTier.MV.casing)
                        .addOverlay("side", MI.id("block/machines/hatch_fluid/overlay_side"))
                        .addOverlay("output", MI.id("block/overlays/output_fluid"))
                        .addOverlay("fluid_auto", MI.id("block/overlays/fluid_auto"))
                        .build());
    }
}
