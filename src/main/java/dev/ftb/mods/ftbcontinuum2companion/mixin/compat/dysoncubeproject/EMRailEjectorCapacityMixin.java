package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.dysoncubeproject;

import com.buuz135.dysoncubeproject.DCPAttachments;
import com.buuz135.dysoncubeproject.block.tile.EMRailEjectorBlockEntity;
import com.buuz135.dysoncubeproject.world.DysonSphereStructure;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = EMRailEjectorBlockEntity.class, remap = false)
abstract class EMRailEjectorCapacityMixin {
    @WrapOperation(
            method = "onFinishWork",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void continuum2$launchOnlyWhatFits(
            ItemStack stack,
            int amount,
            Operation<Void> original,
            @Local DysonSphereStructure structure,
            @Share("full") LocalBooleanRef full) {
        int sails = stack.getOrDefault(DCPAttachments.SOLAR_SAIL, 0);
        int beams = stack.getOrDefault(DCPAttachments.BEAM, 0);
        boolean sailsFit = sails <= 0 || structure.getSolarPanels() + sails <= structure.getMaxSolarPanels();
        boolean beamsFit = beams <= 0 || structure.getBeams() < structure.getMaxBeams();
        full.set(!(sailsFit && beamsFit));
        if (!full.get()) {
            original.call(stack, amount);
        }
    }

    @WrapOperation(
            method = "onFinishWork",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lcom/buuz135/dysoncubeproject/world/DysonSphereStructure;increaseBeams(I)V"))
    private void continuum2$skipBeamsWhenFull(
            DysonSphereStructure structure, int amount, Operation<Void> original, @Share("full") LocalBooleanRef full) {
        if (!full.get()) {
            original.call(structure, amount);
        }
    }

    @WrapOperation(
            method = "onFinishWork",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/buuz135/dysoncubeproject/world/DysonSphereStructure;increaseSolarPanels(I)V"))
    private void continuum2$skipSailsWhenFull(
            DysonSphereStructure structure, int amount, Operation<Void> original, @Share("full") LocalBooleanRef full) {
        if (!full.get()) {
            original.call(structure, amount);
        }
    }
}
