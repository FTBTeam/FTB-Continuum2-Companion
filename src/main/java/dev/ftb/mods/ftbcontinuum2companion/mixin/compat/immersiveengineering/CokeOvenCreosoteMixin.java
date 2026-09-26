package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.immersiveengineering;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.blocks.multiblocks.logic.CokeOvenLogic", remap = false)
public class CokeOvenCreosoteMixin {
    @ModifyArg(
            method = "tickServer",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/neoforged/neoforge/fluids/capability/templates/FluidTank;fill(Lnet/neoforged/neoforge/fluids/FluidStack;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I"),
            index = 0,
            require = 1)
    private FluidStack continuum2$unifyCreosote(FluidStack original) {
        if (original.isEmpty()) {
            return original;
        }
        Fluid creosote = BuiltInRegistries.FLUID
                .getOptional(ResourceLocation.fromNamespaceAndPath("modern_industrialization", "creosote"))
                .orElse(null);
        return creosote == null ? original : new FluidStack(creosote, original.getAmount());
    }
}
