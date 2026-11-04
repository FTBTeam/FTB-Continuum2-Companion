package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.createtiers;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.RotationPropagator", remap = false)
public abstract class TieredGearboxDirectionMixin {
    private static final String TIERED_GEARBOX = "com.createtiers.content.kinetics.TieredGearboxBlockEntity";

    @WrapOperation(
            method = "getAxisModifier",
            at =
                    @At(
                            value = "CONSTANT",
                            args = "classValue=com/simibubi/create/content/kinetics/gearbox/GearboxBlockEntity"))
    private static boolean continuum2$reverseLikeGearbox(Object blockEntity, Operation<Boolean> original) {
        return original.call(blockEntity)
                || (blockEntity != null
                        && TIERED_GEARBOX.equals(blockEntity.getClass().getName()));
    }
}
