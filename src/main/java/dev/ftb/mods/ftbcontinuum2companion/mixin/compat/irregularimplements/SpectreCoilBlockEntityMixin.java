package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.irregularimplements;

import dev.aaronhowser.mods.irregular_implements.block_entity.SpectreCoilBlockEntity;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.neoforged.neoforge.energy.IEnergyStorage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SpectreCoilBlockEntity.class, remap = false)
public abstract class SpectreCoilBlockEntityMixin {
    @Inject(method = "getEnergyHandler", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockEarlyEraCoil(Direction side, CallbackInfoReturnable<IEnergyStorage> cir) {
        if (!CompanionConfig.irregularImplementsEraGate()) {
            return;
        }
        if (!EraChecks.wirelessEnergyEraAllowed(((BlockEntity) (Object) this).getLevel())) {
            cir.setReturnValue(null);
        }
    }
}
