package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.excessiveutilities;

import dev.aaronhowser.mods.excessive_utilities.block_entity.WirelessFeTransmitterBlockEntity;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import net.minecraft.core.Direction;

import net.neoforged.neoforge.energy.IEnergyStorage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.aaronhowser.mods.excessive_utilities.block_entity."
    + "WirelessFeTransmitterBlockEntity$Companion", remap = false)
public abstract class WirelessFeTransmitterCapabilityMixin {
    @Inject(method = "getEnergyCapability", at = @At("HEAD"), cancellable = true)
    private void continuum2$hideEarlyEraTransmitterEnergy(WirelessFeTransmitterBlockEntity transmitter,
                                                          Direction side,
                                                          CallbackInfoReturnable<IEnergyStorage> cir) {
        if (!CompanionConfig.excessiveUtilitiesEraGate() || transmitter == null) {
            return;
        }
        if (!EraChecks.wirelessEnergyEraAllowed(transmitter.getLevel())) {
            cir.setReturnValue(null);
        }
    }
}
