package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.machines.init.MultiblockMachines;
import aztech.modern_industrialization.machines.multiblocks.HatchFlags;
import aztech.modern_industrialization.machines.multiblocks.HatchType;
import aztech.modern_industrialization.machines.multiblocks.HatchTypes;
import java.util.HashSet;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = MultiblockMachines.class, remap = false)
public abstract class ElectricQuarryFluidHatchMixin {
    @ModifyVariable(method = "quarries", at = @At("STORE"), ordinal = 1, require = 1)
    private static HatchFlags continuum2$allowFluidInput(HatchFlags flags) {
        Set<HatchType> types = new HashSet<>(flags.values());
        types.add(HatchTypes.FLUID_INPUT);
        return new HatchFlags(types);
    }
}
