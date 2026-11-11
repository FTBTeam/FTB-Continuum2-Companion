package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.industrialforegoing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.buuz135.industrial.block.core.tile.LatexProcessingUnitTile", remap = false)
public class LatexProcessingUnitResinMixin {
    @Unique
    private static final ResourceLocation CONTINUUM2$RESIN =
            ResourceLocation.fromNamespaceAndPath("xycraft_machines", "resin");

    @Inject(method = "lambda$new$0", at = @At("HEAD"), cancellable = true, require = 1)
    private static void continuum2$acceptResin(FluidStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!stack.isEmpty() && CONTINUUM2$RESIN.equals(BuiltInRegistries.FLUID.getKey(stack.getFluid()))) {
            cir.setReturnValue(true);
        }
    }
}
